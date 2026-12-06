package com.asyncapi.kmp.modelina.generators.typescript

import com.asyncapi.kmp.modelina.metamodel.ConstrainedArrayModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedDictionaryModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectPropertyModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedReferenceModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedTupleModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedUnionModel
import com.asyncapi.kmp.modelina.render.getDictionary
import com.asyncapi.kmp.modelina.render.getNormalProperties
import com.asyncapi.kmp.modelina.render.getOriginalPropertyList

// Upstream: src/generators/typescript/presets/utils/MarshalFunction.ts. Generated TS template literals: `$D{` = "${".

private const val D = "$"

/** A model the generated code marshals with its own `marshal()` (references to non-enum models). */
internal fun isMarshallableReference(model: ConstrainedMetaModel): Boolean =
    model is ConstrainedReferenceModel && model.ref !is ConstrainedEnumModel

private fun realizePropertyFactory(prop: String): String =
    "$D{typeof $prop === 'number' || typeof $prop === 'boolean' ? $prop : JSON.stringify($prop)}"

private fun renderMarshalProperty(modelInstanceVariable: String, model: ConstrainedMetaModel): String =
    if (isMarshallableReference(model)) "$D{$modelInstanceVariable.marshal()}" else realizePropertyFactory(modelInstanceVariable)

/** Render marshalling logic for tuples. */
private fun renderTupleSerialization(modelInstanceVariable: String, unconstrainedProperty: String, tuple: ConstrainedTupleModel): String {
    val t = tuple.tuple.map { tupleEntry ->
        val temp = renderMarshalProperty("$modelInstanceVariable[${tupleEntry.index}]", tupleEntry.value)
        "if($modelInstanceVariable[${tupleEntry.index}]) {\n" +
            "  serializedTuple[${tupleEntry.index}] = `$temp`\n" +
            "} else {\n" +
            "  serializedTuple[${tupleEntry.index}] = null;\n" +
            "}"
    }
    return "const serializedTuple: any[] = [];\n" +
        "${t.joinToString("\n")}\n" +
        "json += `\"$unconstrainedProperty\": [$D{serializedTuple.join(',')}],`;"
}

/** `<variable> instanceof <type>` for every marshallable union member. */
private fun unionReferenceChecks(variable: String, unionModel: ConstrainedUnionModel): List<String> =
    unionModel.union.filter(::isMarshallableReference).map { "$variable instanceof ${it.type}" }

/** Render marshalling logic for arrays of unions. */
private fun renderUnionSerializationArray(
    modelInstanceVariable: String,
    prop: String,
    unconstrainedProperty: String,
    unionModel: ConstrainedUnionModel,
): String {
    val propName = "${prop}JsonValues"
    val allUnionReferences = unionReferenceChecks("unionItem", unionModel)
    val pushValue = "$propName.push(typeof unionItem === 'number' || typeof unionItem === 'boolean' ? unionItem : JSON.stringify(unionItem))"
    val unionSerialization = if (allUnionReferences.isNotEmpty()) {
        "if(${allUnionReferences.joinToString(" || ")}) {\n" +
            "      $propName.push(unionItem.marshal());\n" +
            "    } else {\n" +
            "      $pushValue\n" +
            "    }"
    } else {
        pushValue
    }
    return "const $propName: any[] = [];\n" +
        "  for (const unionItem of $modelInstanceVariable) {\n" +
        "    $unionSerialization\n" +
        "  }\n" +
        "  json += `\"$unconstrainedProperty\": [$D{$propName.join(',')}],`;"
}

/** Render marshalling logic for arrays. */
private fun renderArraySerialization(
    modelInstanceVariable: String,
    prop: String,
    unconstrainedProperty: String,
    arrayModel: ConstrainedArrayModel,
): String {
    val propName = "${prop}JsonValues"
    return "let $propName: any[] = [];\n" +
        "  for (const unionItem of $modelInstanceVariable) {\n" +
        "    $propName.push(`${renderMarshalProperty("unionItem", arrayModel.valueModel)}`);\n" +
        "  }\n" +
        "  json += `\"$unconstrainedProperty\": [$D{$propName.join(',')}],`;"
}

/** Render marshalling logic for unions. */
private fun renderUnionSerialization(
    modelInstanceVariable: String,
    unconstrainedProperty: String,
    unionModel: ConstrainedUnionModel,
): String {
    val allUnionReferences = unionReferenceChecks(modelInstanceVariable, unionModel)
    val realized = "json += `\"$unconstrainedProperty\": ${realizePropertyFactory(modelInstanceVariable)},`;"
    if (allUnionReferences.isEmpty()) return realized
    return "if(${allUnionReferences.joinToString(" || ")}) {\n" +
        "      json += `\"$unconstrainedProperty\": $D{$modelInstanceVariable.marshal()},`;\n" +
        "    } else {\n" +
        "      $realized\n" +
        "    }"
}

/** Render marshalling logic for dictionary types. */
private fun renderDictionarySerialization(properties: Map<String, ConstrainedObjectPropertyModel>): List<String> {
    val originalPropertyNames = getOriginalPropertyList(properties).joinToString(",") { "\"$it\"" }
    return getDictionary(properties).map { (prop, propModel) ->
        val dictionaryValue = (propModel.property as ConstrainedDictionaryModel).value
        val dictionaryValueType = if (dictionaryValue is ConstrainedUnionModel) {
            renderUnionSerialization("value", "$D{key}", dictionaryValue)
        } else {
            // upstream passes the dictionary model itself, not its value model
            "json += `\"$D{key}\": ${renderMarshalProperty("value", propModel.property)},`;"
        }
        "if(this.$prop !== undefined) { \n" +
            "  for (const [key, value] of this.$prop.entries()) {\n" +
            "    //Only unwrap those that are not already a property in the JSON object\n" +
            "    if([$originalPropertyNames].includes(String(key))) continue;\n" +
            "    $dictionaryValueType\n" +
            "  }\n" +
            "}"
    }
}

/** Render marshalling code for all the normal properties (not dictionaries with unwrap). */
private fun renderNormalProperties(properties: Map<String, ConstrainedObjectPropertyModel>): List<String> =
    getNormalProperties(properties).map { (prop, propModel) ->
        val modelInstanceVariable = "this.$prop"
        val property = propModel.property
        val unconstrainedProperty = propModel.unconstrainedPropertyName
        val marshalCode = when {
            property is ConstrainedArrayModel && property.valueModel is ConstrainedUnionModel ->
                renderUnionSerializationArray(modelInstanceVariable, prop, unconstrainedProperty, property.valueModel as ConstrainedUnionModel)
            property is ConstrainedUnionModel -> renderUnionSerialization(modelInstanceVariable, unconstrainedProperty, property)
            property is ConstrainedArrayModel -> renderArraySerialization(modelInstanceVariable, prop, unconstrainedProperty, property)
            property is ConstrainedTupleModel -> renderTupleSerialization(modelInstanceVariable, unconstrainedProperty, property)
            else -> "json += `\"$unconstrainedProperty\": ${renderMarshalProperty(modelInstanceVariable, property)},`;"
        }
        "if($modelInstanceVariable !== undefined) {\n  $marshalCode\n}"
    }

/** Render `marshal` function based on model. */
internal fun renderMarshal(renderer: TsClassRenderer, model: ConstrainedObjectModel): String {
    val marshalNormalProperties = renderNormalProperties(model.properties)
    val marshalUnwrapDictionaryProperties = renderDictionarySerialization(model.properties)
    return "public marshal() : string {\n" +
        "  let json = '{'\n" +
        "${renderer.indent(marshalNormalProperties.joinToString("\n"))}\n" +
        "${renderer.indent(marshalUnwrapDictionaryProperties.joinToString("\n"))}\n" +
        "  //Remove potential last comma \n" +
        "  return `$D{json.charAt(json.length-1) === ',' ? json.slice(0, json.length-1) : json}}`;\n" +
        "}"
}
