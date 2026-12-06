package com.asyncapi.kmp.modelina.input

import com.asyncapi.kmp.modelina.interpreter.SchemaDialect
import com.asyncapi.kmp.modelina.jscompat.jsObjectEntries
import com.asyncapi.kmp.modelina.metamodel.InputMetaModel
import com.asyncapi.kmp.modelina.metamodel.ProcessorOptions

// Upstream: src/processors/OpenAPIInputProcessor.ts, src/processors/SwaggerInputProcessor.ts (shared parts).

/** JSON object value of [key], or null. */
@Suppress("UNCHECKED_CAST")
internal fun Map<*, *>.objectAt(key: String): Map<String, Any?>? = this[key] as? Map<String, Any?>

/** Entries of the JSON object [value] in JS `Object.entries` order; empty if it is not an object. */
@Suppress("UNCHECKED_CAST")
internal fun entriesOf(value: Any?): List<Map.Entry<String, Any?>> =
    (value as? Map<String, Any?>)?.let { jsObjectEntries(it) } ?: emptyList()

/**
 * Path name for model names: remove all special chars (upstream `path.replace(/[^\w\s*]+/g, '')`), so no `/` is
 * left (upstream's following `/` replacements are no-ops).
 */
internal fun formatPathName(path: String): String = path.filter { it.isWordChar() || it == '*' || it.isJsWhitespace() }

private fun Char.isWordChar(): Boolean = this in 'a'..'z' || this in 'A'..'Z' || this in '0'..'9' || this == '_'

/** JS RegExp `\s`. */
private fun Char.isJsWhitespace(): Boolean = this in '\t'..'\r' || this == ' ' || this == ' ' || this == ' ' ||
    this in ' '..' ' || this == ' ' || this == ' ' || this == ' ' || this == ' ' ||
    this == '　' || this == '﻿'

/**
 * Names [schema] (`reflectSchemaNames` with [name] as root name, on copies) and adds its meta model to [inputModel];
 * a model with the same name is overwritten (warning).
 */
internal fun InputMetaModel.includeSchema(schema: Any?, name: String, options: ProcessorOptions, dialect: SchemaDialect) {
    val internalSchema = JsonSchemaInputProcessor.reflectSchemaNames(schema, name)
    val newMetaModel = JsonSchemaInputProcessor.convertSchemaToMetaModel(internalSchema, options, dialect)
    if (models.containsKey(newMetaModel.name)) {
        options.logger.warn(
            "Overwriting existing model with name ${newMetaModel.name}, are there two models with the same name present? Overwriting the old model.",
            newMetaModel.name,
        )
    }
    models[newMetaModel.name] = newMetaModel
}
