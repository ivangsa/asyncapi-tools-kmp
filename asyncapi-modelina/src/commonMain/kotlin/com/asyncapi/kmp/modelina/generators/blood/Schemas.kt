package com.asyncapi.kmp.modelina.generators.blood

import com.asyncapi.kmp.modelina.jscompat.jsNumberToString
import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectPropertyModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedReferenceModel
import com.asyncapi.kmp.modelina.util.IdentitySet

// What the Blood generator needs from the original schemas because the meta models do not carry it. Schemas are
// dereferenced and can be cyclic: walked with identity sets (rule 7).

internal typealias RawSchema = Map<*, *>

/** [schema] and the schemas of its `allOf`, at any depth. */
internal fun mergedSchemas(schema: Any?): List<RawSchema> {
    val seen = IdentitySet<Any>()
    val result = mutableListOf<RawSchema>()
    fun walk(value: Any?) {
        if (value !is Map<*, *> || !seen.add(value)) return
        result.add(value)
        (value["allOf"] as? List<*>)?.forEach(::walk)
    }
    walk(schema)
    return result
}

/** Whether the object [schema] asks to keep other keys: an open `additionalProperties`, or `patternProperties`. */
internal fun declaresAdditionalProperties(schema: Any?): Boolean {
    val seen = IdentitySet<Any>()
    // Everything that the interpreter merges into the object.
    fun walk(value: Any?): Boolean {
        if (value !is Map<*, *> || !seen.add(value)) return false
        val additional = value["additionalProperties"]
        if (additional == true || additional is Map<*, *>) return true
        if ((value["patternProperties"] as? Map<*, *>)?.isNotEmpty() == true) return true
        val nested = listOf("allOf", "oneOf").flatMap { value[it] as? List<*> ?: emptyList<Any?>() } +
            listOf(value["then"], value["else"]) + (value["dependencies"] as? Map<*, *>)?.values.orEmpty()
        return nested.any(::walk)
    }
    return walk(schema)
}

/** The schemas of the property [key] in the object schema [owner], or those of the [property] model if there are none. */
internal fun propertySchemas(owner: Any?, key: String, property: Any?): List<RawSchema> =
    mergedSchemas(owner).flatMap { mergedSchemas((it["properties"] as? Map<*, *>)?.get(key)) }
        .ifEmpty { mergedSchemas(property) }

internal fun ConstrainedObjectModel.schemasOf(property: ConstrainedObjectPropertyModel): List<RawSchema> =
    propertySchemas(originalInput, property.unconstrainedPropertyName, property.property.originalInput)

/** The strings that `const` and `enum` leave for a value; `null` if they do not limit it to some strings. */
internal fun allowedStrings(schemas: List<RawSchema>): List<String>? {
    var allowed: List<String>? = null
    for (schema in schemas) {
        val values = if (schema.containsKey("const")) listOf(schema["const"]) else schema["enum"] as? List<*> ?: continue
        val strings = values.filterNotNull().map { it as? String ?: return null }.distinct()
        allowed = allowed?.filter { it in strings } ?: strings
    }
    return allowed?.takeIf { it.isNotEmpty() }
}

/** The names that a discriminator can use for a schema, the surest first; none if the schema is anonymous. */
internal fun schemaNames(schema: Any?): List<String> {
    val map = schema as? Map<*, *> ?: return emptyList()
    return listOf("\$id", "x-parser-schema-id", "title")
        .mapNotNull { map[it] as? String }
        .filter { it.isNotEmpty() && !it.startsWith("<anonymous-") }
        .distinct()
}

/** The model behind a reference. */
internal fun ConstrainedMetaModel.resolved(): ConstrainedMetaModel {
    var model = this
    while (model is ConstrainedReferenceModel) model = model.ref
    return model
}

/** Whether [value] is a whole number that an `i64` holds. */
internal fun isI64(value: Any?): Boolean = when (value) {
    is Long, is Int, is Short, is Byte -> true
    is Number -> value.toDouble().let { it == kotlin.math.floor(it) && it >= -9.2e18 && it <= 9.2e18 }
    else -> false
}

/** A JSON number as a Blood literal, without a type: `5`, `0.5`, `1e21`. */
internal fun numberText(value: Number): String = if (value is Long) value.toString() else jsNumberToString(value)
