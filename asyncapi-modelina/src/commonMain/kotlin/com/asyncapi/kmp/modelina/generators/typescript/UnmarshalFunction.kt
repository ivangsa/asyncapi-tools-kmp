package com.asyncapi.kmp.modelina.generators.typescript

import com.asyncapi.kmp.modelina.metamodel.ConstrainedArrayModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedDictionaryModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectPropertyModel
import com.asyncapi.kmp.modelina.render.getDictionary
import com.asyncapi.kmp.modelina.render.getNormalProperties

// Upstream: src/generators/typescript/presets/utils/UnmarshalFunction.ts

/** Render the unmarshalled value. */
private fun renderUnmarshalProperty(modelInstanceVariable: String, model: ConstrainedMetaModel): String {
    if (isMarshallableReference(model)) {
        return "${model.type}.unmarshal($modelInstanceVariable)"
    }
    if (model is ConstrainedArrayModel && isMarshallableReference(model.valueModel)) {
        return "$modelInstanceVariable == null\n" +
            "    ? null\n" +
            "    : $modelInstanceVariable.map((item: any) => ${model.valueModel.type}.unmarshal(item))"
    }
    return modelInstanceVariable
}

/** Render the code for unmarshalling of regular properties; `""` (upstream `undefined` joined) for constants. */
private fun unmarshalRegularProperty(propModel: ConstrainedObjectPropertyModel): String {
    // QUIRK Q181 (fixed): upstream skips every const; consts without a rendered value are unmarshalled like regular properties
    if (constValueOf(propModel.property) != null) return ""
    val modelInstanceVariable = "obj[\"${propModel.unconstrainedPropertyName}\"]"
    val unmarshalCode = renderUnmarshalProperty(modelInstanceVariable, propModel.property)
    return "if ($modelInstanceVariable !== undefined) {\n" +
        "  instance.${propModel.propertyName} = $unmarshalCode;\n" +
        "}"
}

/** Render the code for unmarshalling unwrappable dictionary models. */
private fun unmarshalDictionary(model: ConstrainedObjectModel): String {
    val setDictionaryProperties = mutableListOf<String>()
    val unmarshalDictionaryProperties = mutableListOf<String>()
    for ((prop, propModel) in getDictionary(model.properties)) {
        val unmarshalCode = renderUnmarshalProperty("value as any", (propModel.property as ConstrainedDictionaryModel).value)
        setDictionaryProperties.add("instance.$prop = new Map();")
        unmarshalDictionaryProperties.add("instance.$prop.set(key, $unmarshalCode);")
    }
    if (setDictionaryProperties.isEmpty()) return ""
    val corePropertyKeys = model.properties.values.joinToString(",") { "\"${it.unconstrainedPropertyName}\"" }
    return "${setDictionaryProperties.joinToString("\n")}\n" +
        "const propsToCheck = Object.entries(obj).filter((([key,]) => {return ![$corePropertyKeys].includes(key);}));\n" +
        "for (const [key, value] of propsToCheck) {\n" +
        "  ${unmarshalDictionaryProperties.joinToString("\n")}\n" +
        "}"
}

/** Render `unmarshal` function based on model. */
internal fun renderUnmarshal(renderer: TsClassRenderer, model: ConstrainedObjectModel): String {
    val unmarshalNormalProperties = getNormalProperties(model.properties).map { (_, propModel) -> unmarshalRegularProperty(propModel) }
    val unwrappedDictionaryCode = unmarshalDictionary(model)
    return "public static unmarshal(json: string | object): ${model.type} {\n" +
        "  const obj = typeof json === \"object\" ? json : JSON.parse(json);\n" +
        "  const instance = new ${model.type}({} as any);\n" +
        "\n" +
        "${renderer.indent(unmarshalNormalProperties.joinToString("\n"))}\n" +
        "  \n" +
        "${renderer.indent(unwrappedDictionaryCode)}\n" +
        "  return instance;\n" +
        "}"
}
