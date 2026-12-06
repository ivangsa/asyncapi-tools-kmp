package com.asyncapi.kmp.modelina.input

import com.asyncapi.kmp.modelina.interpreter.Interpreter
import com.asyncapi.kmp.modelina.interpreter.SchemaDialect
import com.asyncapi.kmp.modelina.interpreter.toInterpretContext
import com.asyncapi.kmp.modelina.metamodel.CommonModel
import com.asyncapi.kmp.modelina.metamodel.InputMetaModel
import com.asyncapi.kmp.modelina.metamodel.MetaModel
import com.asyncapi.kmp.modelina.metamodel.ProcessorOptions
import com.asyncapi.kmp.modelina.util.IdentitySet
import com.asyncapi.kmp.modelina.util.ModelLogger

/**
 * Processes a standalone JSON Schema (draft 4, 6 or 7) into one [MetaModel].
 *
 * Input with `$ref` (D5, D8): use the suspend [processResolvingRefs], which dereferences after naming. The sync
 * [process] accepts only input without `$ref` (a root `$ref` into `definitions` is handled) and throws
 * [UnresolvedRefException] otherwise.
 *
 * Upstream: src/processors/JsonSchemaInputProcessor.ts
 */
public class JsonSchemaInputProcessor : AbstractInputProcessor() {
    /** Process [input] without `$ref`; throws [UnresolvedRefException] if one is left after root `$ref` handling. */
    override fun process(input: Any?, options: ProcessorOptions?): InputMetaModel {
        val opts = options ?: ProcessorOptions()
        val dialect = requireProcessable(input)
        opts.logger.debug(dialect.processingMessage())
        val named = handleRootReference(reflectSchemaNames(input), opts.logger)
        requireNoRefs(named)
        return toInputMetaModel(input, named, dialect, opts)
    }

    /**
     * Process [input], dereferencing every `$ref` first (json-schema-ref-parser-kmp).
     *
     * @param baseUri base URI of [input], used to resolve relative external references (e.g. a `file:` URI)
     */
    public suspend fun processResolvingRefs(
        input: Any?,
        options: ProcessorOptions? = null,
        baseUri: String = DEFAULT_BASE_URI,
    ): InputMetaModel {
        val opts = options ?: ProcessorOptions()
        val dialect = requireProcessable(input)
        opts.logger.debug(dialect.processingMessage())
        val resolved = dereferenceInputs(reflectSchemaNames(input), opts.logger, baseUri)
        return toInputMetaModel(input, resolved, dialect, opts)
    }

    /** Unless the schema states one that is not supported we assume its of type JSON Schema. */
    override fun shouldProcess(input: Any?): Boolean {
        if (input is Boolean) return true
        val schema = input as? Map<*, *> ?: return false
        if (!schema.containsKey("\$schema")) return true
        return schema["\$schema"] in SUPPORTED_SCHEMAS
    }

    private fun requireProcessable(input: Any?): SchemaDialect {
        require(shouldProcess(input)) { "Input is not a JSON Schema, so it cannot be processed." }
        return SchemaDialect.ofJsonSchema(input)
    }

    private fun toInputMetaModel(input: Any?, schema: Any?, dialect: SchemaDialect, options: ProcessorOptions): InputMetaModel {
        val inputModel = InputMetaModel()
        inputModel.originalInput = input
        val metaModel = convertSchemaToMetaModel(schema, options, dialect)
        inputModel.models[metaModel.name] = metaModel
        options.logger.debug(dialect.completedMessage())
        return inputModel
    }

    public companion object {
        /** Base URI of in-memory input (json-schema-ref-parser-kmp default): only local and absolute refs resolve. */
        public const val DEFAULT_BASE_URI: String = "memory://anonymous"

        private val SUPPORTED_SCHEMAS = setOf(
            "http://json-schema.org/draft-04/schema#",
            "http://json-schema.org/draft-04/schema",
            "http://json-schema.org/draft-06/schema#",
            "http://json-schema.org/draft-06/schema",
            "http://json-schema.org/draft-07/schema#",
            "http://json-schema.org/draft-07/schema",
        )

        private fun SchemaDialect.processingMessage(): String = when (this) {
            SchemaDialect.DRAFT4 -> "Processing input as JSON Schema Draft 4 document"
            SchemaDialect.DRAFT6 -> "Processing input as a JSON Schema Draft 6 document"
            else -> "Processing input as a JSON Schema Draft 7 document"
        }

        private fun SchemaDialect.completedMessage(): String = when (this) {
            SchemaDialect.DRAFT4 -> "Completed processing input as JSON Schema draft 4 document"
            SchemaDialect.DRAFT6 -> "Completed processing input as JSON Schema draft 6 document"
            else -> "Completed processing input as JSON Schema draft 7 document"
        }

        /**
         * Each schema must have a name, so when later interpreted, the model have the most accurate model name.
         *
         * Reflect name from given schema and save it to `x-modelgen-inferred-name` extension, on copies: the input
         * is never mutated (each schema object is copied shallowly, like upstream `{ ...schema }`).
         *
         * This reflects all the common keywords that are shared between draft-4, draft-7 and Swagger 2.0 Schema.
         * Upstream runs it on raw input (before `toSchema`), so its `instanceof Draft4/6Schema` checks never match:
         * draft 6/7 keywords are always walked.
         */
        internal fun reflectSchemaNames(schema: Any?): Any? = SchemaNamer().reflect(schema, "root", isRoot = true)

        /** Simplifies a JSON Schema into a common model. */
        internal fun convertSchemaToCommonModel(
            schema: Any?,
            options: ProcessorOptions = ProcessorOptions(),
            dialect: SchemaDialect = SchemaDialect.DRAFT7,
        ): CommonModel {
            val interpreter = Interpreter(dialect, options.logger)
            return interpreter.interpret(schema, options.jsonSchema.toInterpretContext())
                ?: throw IllegalArgumentException("Could not interpret schema to internal model")
        }

        /** Simplifies a JSON Schema into a meta model (also used by the AsyncAPI/OpenAPI/Swagger processors). */
        internal fun convertSchemaToMetaModel(
            schema: Any?,
            options: ProcessorOptions = ProcessorOptions(),
            dialect: SchemaDialect = SchemaDialect.DRAFT7,
        ): MetaModel = convertToMetaModel(convertSchemaToCommonModel(schema, options, dialect), options.jsonSchema, options.logger)

        /**
         * This is a hotfix and really only a partial solution as it does not cover all cases.
         * Root `$ref` into `#/definitions/<name>` is replaced by the definition merged with the root keywords
         * (root keywords win); any other root `$ref` throws. json-schema-ref-parser-kmp leaves a root `$ref` untouched.
         */
        internal fun handleRootReference(input: Any?, logger: ModelLogger = ModelLogger.NONE): Any? {
            val schema = input as? Map<*, *> ?: return input
            if (!schema.containsKey("\$ref")) return input
            logger.warn("Found a root \$ref, which is not fully supported in Modelina, trying to do what I can with it...")
            //When we encounter it, manually try to resolve the reference in the definitions section
            val definitions = schema["definitions"] as? Map<*, *>
            val ref = schema["\$ref"] as? String
            val definitionLink = "#/definitions/"
            if (definitions != null && ref != null && ref.startsWith(definitionLink)) {
                val definitionName = ref.substring(definitionLink.length)
                if (definitions.containsKey(definitionName)) {
                    val merged = LinkedHashMap<String, Any?>()
                    (definitions[definitionName] as? Map<*, *>)?.forEach { (k, v) -> merged[k as String] = v }
                    schema.forEach { (k, v) -> if (k != "\$ref") merged[k as String] = v }
                    return merged
                }
            }
            //All other unhandled cases, means we cannot handle this input
            throw IllegalArgumentException(
                "Cannot handle input, because it has a root `\$ref`, please manually resolve the first reference.",
            )
        }
    }
}

/**
 * Upstream `reflectSchemaNames` state: names already used (with their occurrence count) and schemas already seen.
 * Non-schema values (not a JSON object) are returned as they are.
 */
private class SchemaNamer {
    private val namesStack = HashMap<String, Int>()
    private val seenSchemas = IdentitySet<Any>()

    fun reflect(value: Any?, name: String, isRoot: Boolean = false): Any? {
        @Suppress("UNCHECKED_CAST")
        val original = value as? Map<String, Any?> ?: return value
        // short-circuit circular references
        if (!seenSchemas.add(original)) return original

        val schema = LinkedHashMap(original)
        var prefix = name
        if (isRoot) {
            namesStack[name] = 0
            schema[INFERRED_NAME] = name
            prefix = ""
        } else if (name.isNotEmpty() && (schema[INFERRED_NAME] as? String).isNullOrEmpty() && !schema.containsKey("\$ref")) {
            // QUIRK Q1 (fixed): upstream never writes the incremented occurrence back, so every duplicate gets `_1`.
            val occurrence = namesStack[name]?.plus(1)
            namesStack[name] = occurrence ?: 0
            schema[INFERRED_NAME] = if (occurrence == null) name else "${name}_$occurrence"
        }

        fun childName(vararg parts: Any): String {
            val pattern = parts.joinToString("_")
            return if (prefix.isEmpty()) pattern else "${prefix}_$pattern"
        }

        fun list(key: String, part: String) {
            val items = schema[key] as? List<*> ?: return
            schema[key] = items.mapIndexed { idx, item -> reflect(item, childName(part, idx)) }
        }

        fun single(key: String, part: String) {
            if (schema.containsKey(key)) schema[key] = reflect(schema[key], childName(part))
        }

        fun named(key: String, nameOf: (index: Int, key: String) -> String) {
            val entries = schema[key] as? Map<*, *> ?: return
            val result = LinkedHashMap<String, Any?>()
            entries.entries.forEachIndexed { idx, (k, v) -> result[k as String] = reflect(v, nameOf(idx, k)) }
            schema[key] = result
        }

        list("allOf", "allOf")
        list("oneOf", "oneOf")
        list("anyOf", "anyOf")
        single("not", "not")
        single("additionalItems", "additionalItem")
        single("additionalProperties", "additionalProperty")
        if (schema["items"] is List<*>) list("items", "item") else single("items", "item")
        named("properties") { _, k -> childName(k) }
        // dependencies: schema values are named; property-list values (arrays) are not schemas and stay as they are
        named("dependencies") { _, k -> childName(k) }
        named("patternProperties") { idx, _ -> childName("pattern_property", idx) }
        named("definitions") { _, k -> childName(k) }
        //Keywords introduced in draft 6
        single("contains", "contain")
        single("propertyNames", "propertyName")
        //Keywords introduced in Draft 7
        single("if", "if")
        single("then", "then")
        single("else", "else")
        return schema
    }

    private companion object {
        const val INFERRED_NAME = AbstractInputProcessor.MODELGEN_INFFERED_NAME
    }
}
