package com.asyncapi.kmp.generator

import com.asyncapi.kmp.modelina.config.ModelinaConfig
import com.asyncapi.kmp.modelina.config.ModelinaRunner
import com.asyncapi.kmp.modelina.constrain.noEmptyValue
import com.asyncapi.kmp.modelina.constrain.noNumberStartChar
import com.asyncapi.kmp.modelina.util.FormatHelpers
import com.asyncapi.kmp.modelina.util.ReplaceSpecialCharactersOptions
import kotlin.coroutines.cancellation.CancellationException

/**
 * Modelina's name for a schema (D35).
 *
 * [modelName] is the input model name: first non-empty of `title`, `$id`, `x-parser-schema-id`
 * (`<anonymous-schema-N>` → `anonymous_schema_N`, as `AsyncApiInputProcessor`).
 * [typeName] is the name the set's `models` generator emits ([com.asyncapi.kmp.modelina.metamodel.OutputModel.modelName]).
 * Without `models`, or when Modelina does not emit that schema, [typeName] is the language-neutral constraint every
 * generator starts from: special characters (keeping space, `_`, `$`), no leading digit, no empty name, then
 * [FormatHelpers.toPascalCase]. Reserved words are renamed only when `models` runs that language's generator.
 *
 * Avro payloads are not Modelina's unless the `models` config opts in (`processor.avro`, D22): both names are the simple
 * name of the Avro record, enum or fixed, the class the Avro tooling generates.
 *
 * Schemas are matched by `$id` / `x-parser-schema-id` (Modelina copies the schema, so identity does not match).
 */
internal class ModelTypeNames(
    private val document: Map<String, Any?>,
    private val config: ModelinaConfig?,
) {
    private var loaded = false
    private val byId = LinkedHashMap<String, ModelTypeName>()

    fun resolve(schema: Any?): ModelTypeName? {
        val map = asNode(schema) ?: return null
        if (config?.processor?.get("avro") != true) avroTypeName(map)?.let { return ModelTypeName(it, it) }
        lookup(map)?.let { return it }
        asNode(map["schema"])?.let { lookup(it) }?.let { return it }
        val raw = inputModelName(map) ?: asNode(map["schema"])?.let { inputModelName(it) } ?: return null
        return ModelTypeName(raw, neutralTypeName(raw))
    }

    private fun lookup(map: Map<String, Any?>): ModelTypeName? {
        load()
        for (id in schemaIds(map)) {
            byId[id]?.let { return it }
            byId[modelinaSchemaKey(id)]?.let { return it }
        }
        return null
    }

    private fun load() {
        if (loaded) return
        loaded = true
        val config = config ?: return
        val models = try {
            ModelinaRunner.generate(config, document)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            return
        }
        for (out in models) {
            val input = asNode(out.model.originalInput) ?: continue
            val named = ModelTypeName(inputModelName(input) ?: out.modelName, out.modelName)
            for (id in schemaIds(input)) {
                byId[id] = named
                byId[modelinaSchemaKey(id)] = named
            }
        }
    }
}

/**
 * Simple name of the named Avro type of a 3.x multi-format schema; null for other schemas. The parser keeps the Avro
 * source in `x-parser-original-payload`; without it (failed conversion) `schema` is the source.
 */
private fun avroTypeName(holder: Map<String, Any?>): String? {
    if (nonEmptyString(holder["schemaFormat"])?.startsWith("application/vnd.apache.avro") != true) return null
    val source = asNode(holder["x-parser-original-payload"]) ?: asNode(holder["schema"]) ?: return null
    return nonEmptyString(source["name"])?.substringAfterLast('.')
}

internal class ModelTypeName(val modelName: String, val typeName: String)

/** First non-empty of `title`, `$id`, `x-parser-schema-id`, `x-modelgen-inferred-name`, with the anonymous-id rewrite. */
internal fun inputModelName(schema: Map<String, Any?>): String? {
    nonEmptyString(schema["title"])?.let { return it }
    val id = nonEmptyString(schema["\$id"])
        ?: nonEmptyString(schema["x-parser-schema-id"])
        ?: nonEmptyString(schema["x-modelgen-inferred-name"])
        ?: return null
    return modelinaSchemaKey(id)
}

/** `<anonymous-schema-N>` → `anonymous_schema_N`. Other ids are unchanged. */
internal fun modelinaSchemaKey(id: String): String =
    if ("<anonymous-schema" in id) id.replaceFirst("<", "").replace("-", "_").replaceFirst(">", "") else id

internal fun neutralTypeName(raw: String): String {
    var name = FormatHelpers.replaceSpecialCharacters(
        raw,
        ReplaceSpecialCharactersOptions(exclude = listOf(" ", "_", "$"), separator = "_"),
    )
    name = noNumberStartChar(name)
    name = noEmptyValue(name)
    return FormatHelpers.toPascalCase(name)
}

private fun schemaIds(schema: Map<String, Any?>): List<String> = listOfNotNull(
    nonEmptyString(schema["\$id"]),
    nonEmptyString(schema["x-parser-schema-id"]),
    nonEmptyString(schema["x-modelgen-inferred-name"]),
)

internal fun nonEmptyString(value: Any?): String? = (value as? String)?.ifEmpty { null }
