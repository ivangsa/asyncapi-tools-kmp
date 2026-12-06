package com.asyncapi.kmp.modelina.generators.typescript

import com.asyncapi.kmp.modelina.jscompat.jsToString
import com.asyncapi.kmp.modelina.metamodel.ConstrainedAnyModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedArrayModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedBooleanModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedDictionaryModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedFloatModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedIntegerModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedReferenceModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedStringModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedTupleModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedUnionModel

// Upstream: src/generators/typescript/presets/utils/ExampleFunction.ts

/**
 * Inferring first acceptable value from the model; `null` (upstream `undefined`) if none.
 * Nested unknowns render like JS: `undefined` in a template (`[undefined]`), empty in `Array.join`.
 */
internal fun renderValueFromModel(model: ConstrainedMetaModel): String? = when (model) {
    //Greedy example
    is ConstrainedEnumModel -> if (model.values.isNotEmpty()) jsToString(model.values[0].value) else null
    is ConstrainedReferenceModel -> "${model.name}.example()"
    //Greedy example
    is ConstrainedUnionModel -> if (model.union.isNotEmpty()) renderValueFromModel(model.union[0]) else null
    is ConstrainedArrayModel -> "[${renderValueFromModel(model.valueModel) ?: "undefined"}]"
    is ConstrainedTupleModel -> if (model.tuple.isNotEmpty()) {
        "[${model.tuple.joinToString(",") { renderValueFromModel(it.value) ?: "" }}]"
    } else {
        null
    }
    is ConstrainedStringModel -> "\"string\""
    is ConstrainedIntegerModel -> "0"
    is ConstrainedFloatModel -> "0.0"
    is ConstrainedBooleanModel -> "true"
    is ConstrainedAnyModel, is ConstrainedObjectModel, is ConstrainedDictionaryModel -> null
}

/** Render `example` function based on model properties. */
internal fun renderExampleFunction(model: ConstrainedObjectModel): String {
    val setProperties = model.properties.mapNotNull { (propertyName, property) ->
        //Unable to determine example value, skip property.
        renderValueFromModel(property.property)?.let { "  instance.$propertyName = $it;" }
    }
    return "public static example(): ${model.type} {\n" +
        "  const instance = new ${model.type}({} as any);\n" +
        "${setProperties.joinToString("\n")}\n" +
        "  return instance;\n" +
        "}"
}
