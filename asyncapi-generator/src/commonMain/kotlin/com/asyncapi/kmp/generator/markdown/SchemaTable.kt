package com.asyncapi.kmp.generator.markdown

import com.asyncapi.kmp.generator.sampler.Undefined

/**
 * The markdown set's schema table (`Schema` component): one row per (nested) schema with name, type, description,
 * values, constraints and notes.
 *
 * Upstream: markdown-template 2.0.0 `components/Schema.js`, `helpers/schema.js` (`SchemaHelpers`).
 */
internal object SchemaTable {
    private val HEADERS = listOf("Name", "Type", "Description", "Value", "Constraints", "Notes")

    const val EXT_RENDER_TYPE = "x-schema-private-render-type"
    const val EXT_RENDER_ADDITIONAL_INFO = "x-schema-private-render-additional-info"
    const val EXT_RAW_VALUE = "x-schema-private-raw-value"
    const val EXT_PARAMETER_LOCATION = "x-schema-private-parameter-location"

    private val JSON_SCHEMA_TYPES = listOf("string", "number", "integer", "boolean", "array", "object", "null")
    private val JSON_SCHEMA_KEYWORDS = listOf(
        "maxLength", "minLength", "pattern", "contentMediaType", "contentEncoding",
        "multipleOf", "maximum", "exclusiveMaximum", "minimum", "exclusiveMinimum",
        "items", "maxItems", "minItems", "uniqueItems", "contains", "additionalItems",
        "maxProperties", "minProperties", "required", "properties", "patternProperties", "propertyNames", "dependencies",
        "additionalProperties",
    )

    /** `<Schema schema schemaName hideTitle/>`. */
    fun render(schema: MdSchema, schemaName: String?, hideTitle: Boolean): String {
        val sb = StringBuilder()
        if (!schemaName.isNullOrEmpty() && !hideTitle) sb.append(Md.header(4, schemaName))
        sb.append(Md.tableHead(HEADERS))
        propRow(sb, schema, schemaName = null, path = "", nameNote = "root")
        content(sb, schema, schemaName = "", path = "")
        sb.append('\n')
        return sb.toString()
    }

    // QUIRK Q374 (fixed): upstream paths can be the number 0 (first oneOf/anyOf/allOf/tuple index), which is falsy, so
    // that item's nested rows lose their `0.` prefix. Paths are text here.
    private fun buildPath(path: String, field: String): String = if (path.isEmpty()) field else "$path.$field"

    private fun content(sb: StringBuilder, schema: MdSchema, schemaName: String?, path: String) {
        val dependentSchemas = dependentSchemas(schema)
        val extensionsSchema = jsonToSchema(customExtensions(schema.extensions()))
        val base = path.ifEmpty { schemaName.orEmpty() }

        properties(sb, schema, schemaName, path)
        items(sb, schema, schemaName, path)
        schema.oneOf()?.forEachIndexed { i, s -> propRow(sb, s, schemaName = "$i", path = buildPath(base, "$i"), nameNote = "oneOf item") }
        schema.anyOf()?.forEachIndexed { i, s -> propRow(sb, s, schemaName = "$i", path = buildPath(base, "$i"), nameNote = "anyOf item") }
        schema.allOf()?.forEachIndexed { i, s -> propRow(sb, s, schemaName = "$i", path = buildPath(base, "$i"), nameNote = "allOf item") }
        schema.not()?.let { propRow(sb, it, path = path, nameNote = "not", tryRenderAdditionalNotes = false) }
        schema.propertyNames()?.let { propRow(sb, it, path = path, nameNote = "property names", tryRenderAdditionalNotes = false) }
        schema.contains()?.let { propRow(sb, it, path = path, nameNote = "contains", tryRenderAdditionalNotes = false) }
        schema.ifSchema()?.let { propRow(sb, it, path = path, nameNote = "if", tryRenderAdditionalNotes = false) }
        schema.thenSchema()?.let { propRow(sb, it, path = path, nameNote = "then", tryRenderAdditionalNotes = false) }
        schema.elseSchema()?.let { propRow(sb, it, path = path, nameNote = "else", tryRenderAdditionalNotes = false) }
        dependentSchemas?.let { propRow(sb, it, path = path, nameNote = "dependant schemas") }
        properties(sb, extensionsSchema, null, path)
        additionalProperties(sb, schema, path)
        additionalItems(sb, schema, path)
    }

    private fun properties(sb: StringBuilder, schema: MdSchema, schemaName: String?, path: String) {
        val required = schema.required().orEmpty()
        val base = path.ifEmpty { schemaName.orEmpty() }
        for ((name, property) in schema.properties().orEmpty()) {
            propRow(
                sb, property, schemaName = name, path = buildPath(base, name),
                required = required.any { it == name },
                dependentRequired = dependentRequired(name, schema),
            )
        }
        for ((name, property) in schema.patternProperties().orEmpty()) {
            propRow(sb, property, schemaName = name, path = buildPath(base, name), nameNote = "pattern property")
        }
    }

    private fun typesOf(schema: MdSchema): List<Any?>? = when (val t = schema.type()) {
        Undefined -> null
        is List<*> -> t
        else -> listOf(t)
    }

    private fun renderAdditionalInfo(schema: MdSchema): Boolean = schema.extension(EXT_RENDER_ADDITIONAL_INFO) != false

    private fun additionalProperties(sb: StringBuilder, schema: MdSchema, path: String) {
        if (!renderAdditionalInfo(schema)) return
        val types = typesOf(schema)
        if (types != null && "object" !in types) return
        val additional = schema.additionalProperties() as? MdSchema ?: return
        propRow(sb, additional, path = path, nameNote = "additional properties", tryRenderAdditionalNotes = false)
    }

    private fun items(sb: StringBuilder, schema: MdSchema, schemaName: String?, path: String) {
        val types = typesOf(schema)
        if (types != null && "array" !in types) return
        when (val items = schema.items()) {
            is MdSchema -> if (items.properties().orEmpty().isNotEmpty()) {
                properties(sb, items, null, path)
            } else {
                propRow(sb, items, path = path, nameNote = "single item")
            }
            is List<*> -> {
                val base = path.ifEmpty { schemaName.orEmpty() }
                items.forEachIndexed { i, item -> propRow(sb, item as MdSchema, path = buildPath(base, "$i"), nameNote = "index") }
            }
            else -> {}
        }
    }

    private fun additionalItems(sb: StringBuilder, schema: MdSchema, path: String) {
        if (!renderAdditionalInfo(schema)) return
        val types = typesOf(schema)
        if (types != null && "array" !in types) return
        if (schema.items() !is List<*>) return
        val additional = schema.additionalItems() as? MdSchema ?: return
        propRow(sb, additional, path = path, nameNote = "additional items", tryRenderAdditionalNotes = false)
    }

    private fun propRow(
        sb: StringBuilder,
        schema: MdSchema,
        schemaName: String? = null,
        required: Boolean = false,
        dependentRequired: List<String> = emptyList(),
        path: String = "",
        nameNote: String = "",
        tryRenderAdditionalNotes: Boolean = true,
    ) {
        if (schemaName != null && (schemaName.startsWith("x-parser-") || schemaName.startsWith("x-schema-private-"))) return
        val isCircular = schema.isCircular()
        val renderType = schema.extension(EXT_RENDER_TYPE) != false
        val rawValue = schema.extension(EXT_RAW_VALUE) == true

        val name = tree(path).ifEmpty { schemaName.orEmpty() }
        val schemaType = if (renderType) toSchemaType(schema) else ""

        // QUIRK Q373 (fixed): upstream `new RegExp('\S*\r?\n', 'g')` is `/S*\r?\n/g` (the `\S` escape is lost in the
        // string literal): it also deletes capital `S` letters before a line break. Each line break becomes a space.
        var description = (schema.description() as? String).orEmpty().replace(LINE_BREAK, " ")
        schema.externalDocs()?.let { docs ->
            val text = if (!description.endsWith(".")) "$description." else description
            val label = (docs["description"] as? String)?.takeIf { it.isNotEmpty() } ?: "Documentation"
            description = "$text [$label](${JsText.string(docs["url"] ?: Undefined)})"
        }
        description = description.trim()

        val values = if (rawValue) "`${prettifyValue(schema.const())}`" else schemaValues(schema)
        val constraints = schemaConstraints(schema)
        val notes = schemaNotes(schema, required, dependentRequired, isCircular, tryRenderAdditionalNotes)

        val renderedName = when {
            nameNote.isEmpty() -> name
            name.isNotEmpty() -> "$name ($nameNote)"
            else -> "($nameNote)"
        }
        if (nameNote == "root" && (schemaType.isEmpty() || schemaType == "object" || schemaType == "array") &&
            description.isEmpty() && values.isEmpty() && constraints.isEmpty() && notes.isEmpty()
        ) {
            return
        }
        sb.append(
            Md.tableRow(
                listOf(
                    renderedName.ifEmpty { "-" },
                    schemaType.ifEmpty { "-" },
                    description.ifEmpty { "-" },
                    values.ifEmpty { "-" },
                    constraints.ifEmpty { "-" },
                    notes.ifEmpty { "-" },
                ),
            ),
        )
        if (!isCircular && nameNote != "root") content(sb, schema, schemaName, path)
    }

    private val LINE_BREAK = Regex("\\r?\\n")

    private fun tree(path: String): String = path.split('.').filter { it.isNotEmpty() }.joinToString(".")

    private fun schemaValues(schema: MdSchema): String {
        val values = mutableListOf<String>()
        // QUIRK Q375 (fixed): upstream tests `default`/`const` for truthiness, so `false`, `0` and `""` were not shown.
        schema.default().takeIf { it !== Undefined }?.let { values += "default (`${prettifyValue(it)}`)" }
        schema.const().takeIf { it !== Undefined }?.let { values += "const (`${prettifyValue(it)}`)" }
        (schema.enum() as? List<*>)?.let { list -> values += "allowed (${list.joinToString(", ") { "`${prettifyValue(it)}`" }})" }
        (schema.examples() as? List<*>)?.let { list -> values += "examples (${list.joinToString(", ") { "`${prettifyValue(it)}`" }})" }
        return values.joinToString(", ")
    }

    private fun schemaConstraints(schema: MdSchema): String {
        val constraints = mutableListOf<String>()
        fun text(key: String, label: String) {
            val v = schema.kw(key)
            if (JsText.truthy(v)) constraints += "$label (`${JsText.string(v)}`)"
        }
        text("format", "format")
        text("pattern", "pattern")
        text("contentMediaType", "media type")
        text("contentEncoding", "encoding")
        constraints += humanizeConstraints(schema)
        return constraints.joinToString(", ")
    }

    private fun schemaNotes(
        schema: MdSchema,
        required: Boolean,
        dependentRequired: List<String>,
        isCircular: Boolean,
        tryRenderAdditionalNotes: Boolean,
    ): String {
        val notes = mutableListOf<String>()
        if (schema.deprecated()) notes += "**deprecated**"
        if (required) notes += "**required**"
        if (dependentRequired.isNotEmpty()) notes += "**required when defined (${dependentRequired.joinToString(", ") { "`$it`" }})**"
        val location = schema.extension(EXT_PARAMETER_LOCATION)
        if (JsText.truthy(location)) notes += "**parameter location (${JsText.string(location)})**"
        if (isCircular) notes += "**circular**"
        if (schema.writeOnly()) notes += "**write-only**"
        if (schema.readOnly()) notes += "**read-only**"
        if (renderAdditionalInfo(schema)) {
            val types = typesOf(schema)
            val untyped = types == null && tryRenderAdditionalNotes
            if (untyped || (types != null && "object" in types)) {
                when (schema.additionalProperties()) {
                    true -> notes += "**additional properties are allowed**"
                    false -> notes += "**additional properties are NOT allowed**"
                }
            }
            if ((untyped || (types != null && "array" in types)) && schema.items() is List<*>) {
                when (schema.additionalItems()) {
                    true -> notes += "**additional items are allowed**"
                    false -> notes += "**additional items are NOT allowed**"
                }
            }
        }
        return notes.joinToString(", ")
    }

    // ---- SchemaHelpers ----

    /** `SchemaHelpers.toSchemaType`. */
    fun toSchemaType(schema: MdSchema?): String {
        if (schema == null) return "unknown"
        if (schema.isBooleanSchema) return if (schema.obj == true) "any" else "never"
        if ((schema.json as? Map<*, *>)?.isEmpty() == true) return "any"
        val not = schema.not()
        if (not != null && inferType(not) == "any") return "never"
        val inferred = inferType(schema)
        if (inferred is List<*>) return inferred.joinToString(" | ") { toType(it, schema) }
        val type = toType(inferred, schema)
        val combined = toCombinedType(schema)
        return when {
            type.isNotEmpty() && combined != null -> "$type $combined"
            combined != null -> combined
            else -> type
        }
    }

    private fun toType(type: Any?, schema: MdSchema): String {
        if (type == "array") {
            when (val items = schema.items()) {
                is List<*> -> {
                    val types = items.joinToString(", ") { toSchemaType(it as MdSchema) }
                    return when (val additional = schema.additionalItems()) {
                        true -> "tuple&lt;${types.ifEmpty { "unknown" }}, ...optional&lt;any&gt;&gt;"
                        false -> "tuple&lt;$types&gt;"
                        else -> "tuple&lt;${types.ifEmpty { "unknown" }}, ...optional&lt;${toSchemaType(additional as MdSchema)}&gt;&gt;"
                    }
                }
                null -> return "array&lt;any&gt;"
                else -> return "array&lt;${toSchemaType(items as MdSchema).ifEmpty { "unknown" }}&gt;"
            }
        }
        return when (type) {
            null, Undefined -> ""
            else -> JsText.string(type)
        }
    }

    private fun toCombinedType(schema: MdSchema): String? {
        val t = listOfNotNull(
            "oneOf".takeIf { schema.oneOf() != null },
            "anyOf".takeIf { schema.anyOf() != null },
            "allOf".takeIf { schema.allOf() != null },
        )
        return t.singleOrNull()
    }

    /** `SchemaHelpers.inferType`: a type name, a list of names, or `""`/`any`. */
    private fun inferType(schema: MdSchema): Any? {
        val types = schema.type()
        if (types !== Undefined) {
            if (types is List<*>) {
                val filtered = if ("integer" in types && "number" in types) types.filter { it != "integer" } else types
                return if (filtered.size == 1) filtered[0] else filtered
            }
            return types
        }
        val constValue = schema.const()
        if (constValue !== Undefined) return typeOfValue(constValue)
        val enumValue = schema.enum()
        if (enumValue is List<*> && enumValue.isNotEmpty()) {
            val inferred = enumValue.map { typeOfValue(it) }.distinct()
            return if (inferred.size == 1) inferred[0] else inferred
        }
        val keys = (schema.json as? Map<*, *>)?.keys.orEmpty()
        if (JSON_SCHEMA_KEYWORDS.any { it in keys }) return ""
        if (toCombinedType(schema) != null) return ""
        return "any"
    }

    private fun typeOfValue(value: Any?): String {
        val t = JsText.typeOf(value)
        if (t == "number" && isInteger(value as Number)) return "integer"
        return t
    }

    /** `Number.isInteger` (by value: on Kotlin/JS every number passes `is Int`). */
    private fun isInteger(n: Number): Boolean = n is Long || n.toDouble().let { it.isFinite() && it == kotlin.math.floor(it) }

    /** `SchemaHelpers.prettifyValue`. */
    fun prettifyValue(value: Any?): String = when (value) {
        is String -> "\"$value\""
        is Number, is Boolean -> JsText.string(value)
        is List<*> -> "[${JsText.arrayToString(value)}]"
        else -> JsText.json(value)
    }

    private fun humanizeConstraints(schema: MdSchema): List<String> {
        val constraints = mutableListOf<String>()
        numberRange(schema.kw("minimum"), schema.kw("exclusiveMinimum"), schema.kw("maximum"), schema.kw("exclusiveMaximum"))
            ?.let { constraints += it }
        multipleOf(schema.kw("multipleOf"))?.let { constraints += it }
        range("characters", schema.kw("minLength"), schema.kw("maxLength"))?.let { constraints += it }
        range(if (schema.uniqueItems()) "unique items" else "items", schema.kw("minItems"), schema.kw("maxItems"))?.let { constraints += it }
        range("properties", schema.kw("minProperties"), schema.kw("maxProperties"))?.let { constraints += it }
        return constraints
    }

    private fun numberRange(min: Any?, exclusiveMin: Any?, max: Any?, exclusiveMax: Any?): String? {
        val hasExclusiveMin = exclusiveMin !== Undefined
        val hasMin = min !== Undefined || hasExclusiveMin
        val hasExclusiveMax = exclusiveMax !== Undefined
        val hasMax = max !== Undefined || hasExclusiveMax
        val lo = JsText.string(if (hasExclusiveMin) exclusiveMin else min)
        val hi = JsText.string(if (hasExclusiveMax) exclusiveMax else max)
        return when {
            hasMin && hasMax -> (if (hasExclusiveMin) "( " else "[ ") + lo + " .. " + hi + (if (hasExclusiveMax) " )" else " ]")
            hasMin -> (if (hasExclusiveMin) "> " else ">= ") + lo
            hasMax -> (if (hasExclusiveMax) "< " else "<= ") + hi
            else -> null
        }
    }

    private val DECIMAL_STEP = Regex("^0\\.0*1$")

    private fun multipleOf(value: Any?): String? {
        if (value === Undefined) return null
        val text = JsText.string(value)
        if (!DECIMAL_STEP.containsMatchIn(text)) return "multiple of $text"
        return "decimal places <= ${text.substringAfter('.').length}"
    }

    private fun range(description: String, min: Any?, max: Any?): String? = when {
        min !== Undefined && max !== Undefined ->
            if (jsStrictEquals(min, max)) "${JsText.string(min)} $description" else "[ ${JsText.string(min)} .. ${JsText.string(max)} ] $description"
        max !== Undefined -> "<= ${JsText.string(max)} $description"
        min !== Undefined -> if (min is Number && min.toDouble() == 1.0) "non-empty" else ">= ${JsText.string(min)} $description"
        else -> null
    }

    private fun jsStrictEquals(a: Any?, b: Any?): Boolean =
        if (a is Number && b is Number) a.toDouble() == b.toDouble() else a == b

    private fun dependentRequired(propertyName: String, schema: MdSchema): List<String> =
        schema.dependencies().orEmpty().filter { (_, v) -> v is List<*> && propertyName in v }.map { it.first }

    /** `SchemaHelpers.getDependentSchemas`: the schema-valued `dependencies` as one synthetic object schema. */
    private fun dependentSchemas(schema: MdSchema): MdSchema? {
        val records = schema.dependencies().orEmpty().filter { it.second is MdSchema }
        if (records.isEmpty()) return null
        val properties = LinkedHashMap<String, Any?>()
        for ((name, s) in records) properties[name] = shallowCopy((s as MdSchema).json)
        val json = linkedMapOf<String, Any?>(
            "type" to "object",
            "properties" to properties,
            EXT_RENDER_TYPE to false,
            EXT_RENDER_ADDITIONAL_INFO to false,
        )
        return MdSchema(json, null, multiFormat = false)
    }

    /** `Object.assign({}, json)`. */
    fun shallowCopy(json: Any?): Map<String, Any?> {
        val out = LinkedHashMap<String, Any?>()
        (json as? Map<*, *>)?.forEach { (k, v) -> out[k.toString()] = v }
        return out
    }

    /** `SchemaHelpers.getCustomExtensions`: extensions without `x-parser-*` / `x-schema-private-*`. */
    fun customExtensions(extensions: List<Pair<String, Any?>>): Map<String, Any?> {
        val out = LinkedHashMap<String, Any?>()
        for ((name, value) in extensions) {
            if (!name.startsWith("x-parser-") && !name.startsWith("x-schema-private-")) out[name] = value
        }
        return out
    }

    /** `SchemaHelpers.jsonToSchema`: any JSON value as a (synthetic) schema. */
    fun jsonToSchema(value: Any?): MdSchema = MdSchema(jsonFieldToSchema(value), null, multiFormat = false)

    private fun jsonFieldToSchema(value: Any?): Any? {
        if (value == null || value === Undefined) {
            return linkedMapOf("type" to "string", "const" to if (value === Undefined) "" else "NULL", EXT_RAW_VALUE to true, EXT_RENDER_TYPE to false)
        }
        if (value !is Map<*, *> && value !is List<*>) {
            return linkedMapOf("type" to "string", "const" to JsText.string(value), EXT_RAW_VALUE to true, EXT_RENDER_TYPE to false)
        }
        if (isJsonSchema(value)) return value
        if (value is List<*>) {
            return linkedMapOf(
                "type" to "array",
                "items" to value.map { jsonFieldToSchema(it) },
                EXT_RENDER_TYPE to false,
                EXT_RENDER_ADDITIONAL_INFO to false,
            )
        }
        val properties = LinkedHashMap<String, Any?>()
        (value as Map<*, *>).forEach { (k, v) -> properties[k.toString()] = jsonFieldToSchema(v) }
        return linkedMapOf("type" to "object", "properties" to properties, EXT_RENDER_TYPE to false, EXT_RENDER_ADDITIONAL_INFO to false)
    }

    private fun isJsonSchema(value: Any?): Boolean {
        val map = value as? Map<*, *> ?: return false
        val type = map["type"]
        return type in JSON_SCHEMA_TYPES || (type is List<*> && type.any { it !in JSON_SCHEMA_TYPES })
    }
}
