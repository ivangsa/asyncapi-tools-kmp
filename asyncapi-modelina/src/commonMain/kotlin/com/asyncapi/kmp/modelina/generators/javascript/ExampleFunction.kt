package com.asyncapi.kmp.modelina.generators.javascript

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

// Upstream: src/generators/javascript/presets/utils/ExampleFunction.ts

/**
 * Render specific example values; `null` (upstream `undefined`) if none.
 * Nested unknowns render like JS: `undefined` in a template (`[undefined]`), empty in `Array.join`.
 */
internal fun renderValueFromModel(model: ConstrainedMetaModel): String? = when (model) {
    // QUIRK Q140 (fixed): upstream `${model.ref.type}.example()`; JS types are "" => `.example()`.
    is ConstrainedReferenceModel -> "${model.ref.name}.example()"
    //Greedy example, where we just use the first type of the union models
    is ConstrainedUnionModel -> model.union.firstOrNull()?.let(::renderValueFromModel)
    is ConstrainedStringModel -> "\"string\""
    is ConstrainedFloatModel, is ConstrainedIntegerModel -> "0"
    is ConstrainedBooleanModel -> "true"
    is ConstrainedArrayModel -> "[${renderValueFromModel(model.valueModel) ?: "undefined"}]"
    is ConstrainedTupleModel -> "[${model.tuple.joinToString(", ") { renderValueFromModel(it.value) ?: "" }}]"
    is ConstrainedAnyModel, is ConstrainedObjectModel, is ConstrainedDictionaryModel, is ConstrainedEnumModel -> null
}

/** Render the `example` function: a new instance with an example value per property (unknown ones skipped). */
internal fun renderExampleFunction(model: ConstrainedObjectModel): String {
    val setProperties = model.properties.mapNotNull { (propertyName, property) ->
        renderValueFromModel(property.property)?.let { "  instance.$propertyName = $it;" }
    }
    // QUIRK Q140 (fixed): upstream renders an instance method, so the nested `Model.example()` calls fail.
    return "static example(){\n" +
        "  const instance = new ${model.name}({});\n" +
        "${setProperties.joinToString("\n")}\n" +
        "  return instance;\n" +
        "}"
}
