package com.asyncapi.kmp.generator.markdown

import com.asyncapi.kmp.generator.sampler.Undefined

/**
 * Read view of a JSON Schema for the markdown set: parser-js `Schema` accessors over a map-contract node, with the
 * parent link `isCircular` walks. [multiFormat] = parser-js v3 `Schema` (a `{schemaFormat, schema}` wrapper reads
 * from `schema`); synthesized schemas (bindings, extensions, parameters) are v2 `Schema`s ([multiFormat] false).
 *
 * Absent keywords are [Undefined]; JSON `null` is `null`.
 *
 * Upstream: parser-js `models/v3/schema.ts`, `models/v2/schema.ts`.
 */
internal class MdSchema(val json: Any?, val parent: MdSchema?, private val multiFormat: Boolean) {
    /** `_schemaObject`: the schema itself (a map or a boolean). */
    val obj: Any? = if (multiFormat && json is Map<*, *> && json["schema"] is Map<*, *>) json["schema"] else json

    val isBooleanSchema: Boolean get() = obj is Boolean

    private val map: Map<*, *>? get() = obj as? Map<*, *>

    /** Keyword value, [Undefined] when absent (or a boolean schema). */
    fun kw(key: String): Any? {
        val m = map ?: return Undefined
        return if (m.containsKey(key)) m[key] else Undefined
    }

    private fun child(value: Any?): MdSchema = MdSchema(value, this, multiFormat)

    private fun childIfObject(key: String): MdSchema? = (kw(key) as? Map<*, *>)?.let { child(it) }

    fun type(): Any? = kw("type")

    fun description(): Any? = kw("description")

    fun const(): Any? = kw("const")

    fun default(): Any? = kw("default")

    fun enum(): Any? = kw("enum")

    fun examples(): Any? = kw("examples")

    /** `additionalProperties()`: `true` when absent, the boolean, or a schema. */
    fun additionalProperties(): Any = additional("additionalProperties")

    /** `additionalItems()`: `true` when absent, the boolean, or a schema. */
    fun additionalItems(): Any = additional("additionalItems")

    private fun additional(key: String): Any {
        val o = obj
        if (o is Boolean) return o
        return when (val v = kw(key)) {
            Undefined -> true
            is Boolean -> v
            is Map<*, *> -> child(v)
            else -> false
        }
    }

    fun oneOf(): List<MdSchema>? = (kw("oneOf") as? List<*>)?.map { child(it) }

    fun anyOf(): List<MdSchema>? = (kw("anyOf") as? List<*>)?.map { child(it) }

    fun allOf(): List<MdSchema>? = (kw("allOf") as? List<*>)?.map { child(it) }

    fun not(): MdSchema? = childIfObject("not")

    fun propertyNames(): MdSchema? = childIfObject("propertyNames")

    fun contains(): MdSchema? = childIfObject("contains")

    fun ifSchema(): MdSchema? = childIfObject("if")

    fun thenSchema(): MdSchema? = childIfObject("then")

    fun elseSchema(): MdSchema? = childIfObject("else")

    /** `items()`: a schema, a list of schemas (tuple), or `null`. */
    fun items(): Any? = when (val v = kw("items")) {
        is List<*> -> v.map { child(it) }
        is Map<*, *> -> child(v)
        else -> null
    }

    fun properties(): List<Pair<String, MdSchema>>? =
        (kw("properties") as? Map<*, *>)?.entries?.map { it.key.toString() to child(it.value) }

    fun patternProperties(): List<Pair<String, MdSchema>>? =
        (kw("patternProperties") as? Map<*, *>)?.entries?.map { it.key.toString() to child(it.value) }

    fun required(): List<*>? = kw("required") as? List<*>

    /** `dependencies()`: property → list of names, or schema. */
    fun dependencies(): List<Pair<String, Any>>? =
        (kw("dependencies") as? Map<*, *>)?.entries?.map { (k, v) -> k.toString() to (if (v is List<*>) v else child(v)) }

    fun deprecated(): Boolean = JsText.truthy(kw("deprecated"))

    fun readOnly(): Boolean = JsText.truthy(kw("readOnly"))

    fun writeOnly(): Boolean = JsText.truthy(kw("writeOnly"))

    fun uniqueItems(): Boolean = JsText.truthy(kw("uniqueItems"))

    /** parser-js `isCircular`: an ancestor model wraps this very schema object. */
    fun isCircular(): Boolean {
        var p = parent
        while (p != null) {
            if (p.json === obj) return true
            p = p.parent
        }
        return false
    }

    /** `extensions()`: `x-` keys of the json (the wrapper for multi-format schemas). */
    fun extensions(): List<Pair<String, Any?>> = extensionsOf(json)

    fun extension(name: String): Any? = extensions().firstOrNull { it.first == name }?.second ?: Undefined

    /** `externalDocs()`: the object when it has keys. */
    fun externalDocs(): Map<*, *>? = externalDocsOf(json)
}

private val EXTENSION = Regex("^x-[\\w\\d.\\-_]+$")

/** parser-js `extensions()` mixin: `x-` keys of a node, in key order. */
internal fun extensionsOf(node: Any?): List<Pair<String, Any?>> {
    val map = node as? Map<*, *> ?: return emptyList()
    return map.entries.filter { (k, _) -> k is String && EXTENSION.matches(k) }.map { it.key as String to it.value }
}

/** parser-js `externalDocs()` mixin: the `externalDocs` object when it has keys. */
internal fun externalDocsOf(node: Any?): Map<*, *>? =
    ((node as? Map<*, *>)?.get("externalDocs") as? Map<*, *>)?.takeIf { it.isNotEmpty() }
