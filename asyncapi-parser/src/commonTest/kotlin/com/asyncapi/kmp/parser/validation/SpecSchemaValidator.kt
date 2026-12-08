@file:OptIn(ExperimentalApi::class)

package com.asyncapi.kmp.parser.validation

import com.asyncapi.kmp.parser.testing.TestPaths
import com.asyncapi.kmp.parser.testing.readTextFile
import io.github.optimumcode.json.schema.ErrorCollector
import io.github.optimumcode.json.schema.ExperimentalApi
import io.github.optimumcode.json.schema.JsonSchema
import io.github.optimumcode.json.schema.JsonSchemaLoader
import io.github.optimumcode.json.schema.OutputCollector
import io.github.optimumcode.json.schema.ValidationOutput.OutputUnit
import io.github.optimumcode.json.schema.model.AbstractElement
import io.github.optimumcode.json.schema.model.ArrayElement
import io.github.optimumcode.json.schema.model.ObjectElement
import io.github.optimumcode.json.schema.model.PrimitiveElement
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.jsonObject

/**
 * C.009 spike (OQ19, D28): `@asyncapi/specs` 6.11.1 schemas on `io.github.optimumcode:json-schema-validator`,
 * errors mapped to parser-js `asyncapi-document-resolved`/`-unresolved` pointers.
 * Upstream: parser-js `src/ruleset/functions/documentStructure.ts`, spectral-functions `schema`, better-ajv-errors.
 * Test-only; C.010 moves the useful parts to commonMain.
 */
internal object SpecSchemaValidator {
    /** Versions with a schema in @asyncapi/specs 6.11.1 (= parser-js 3.6.0 `specVersions`). */
    val VERSIONS = listOf("2.0.0", "2.1.0", "2.2.0", "2.3.0", "2.4.0", "2.5.0", "2.6.0", "3.0.0", "3.1.0")

    private val cache = HashMap<String, JsonSchema>()

    /** parser-js `getSchema`: `major.minor.0` of a `major.minor.patch` version, if bundled. */
    fun schemaVersion(asyncapi: Any?): String? {
        val m = (asyncapi as? String)?.let { Regex("""(\d+)\.(\d+)\.(0|[1-9][0-9]*)""").matchEntire(it) } ?: return null
        return "${m.groupValues[1]}.${m.groupValues[2]}.0".takeIf { it in VERSIONS }
    }

    fun schema(version: String, resolved: Boolean): JsonSchema = cache.getOrPut("$version-$resolved") {
        val text = readTextFile("${TestPaths.UPSTREAM_TEST}/spec-json-schemas/schemas/$version.json")
        val root = Json.parseToJsonElement(text).jsonObject
        val prepared = if (resolved && version.startsWith("3.")) prepareV3Resolved(root, version) else root
        JsonSchemaLoader.create().fromJsonElement(prepared)
    }

    /** parser-js `prepareV3ResolvedSchema`: `$ref`-only v3 fields accept the resolved object. */
    private fun prepareV3Resolved(root: JsonObject, version: String): JsonObject {
        val base = "http://asyncapi.com/definitions/$version"
        val patches = listOf(
            Triple("channel.json", listOf("properties", "servers", "items"), "server.json"),
            Triple("operation.json", listOf("properties", "channel"), "channel.json"),
            Triple("operation.json", listOf("properties", "messages", "items"), "messageObject.json"),
            Triple("operationReply.json", listOf("properties", "channel"), "channel.json"),
            Triple("operationReply.json", listOf("properties", "messages", "items"), "messageObject.json"),
        )
        var result: JsonElement = root
        for ((def, path, target) in patches) {
            result = setRef(result, listOf("definitions", "$base/$def") + path, "$base/$target")
        }
        return result as JsonObject
    }

    private fun setRef(node: JsonElement, path: List<String>, ref: String): JsonElement {
        val obj = node as? JsonObject ?: return node
        if (path.isEmpty()) return JsonObject(obj + ("\$ref" to JsonPrimitive(ref)))
        val child = obj[path.first()] ?: return node
        return JsonObject(obj + (path.first() to setRef(child, path.drop(1), ref)))
    }

    /** One library error: instance pointer + keyword location. */
    class RawError(val instance: String, val keywordLocation: String, val message: String?) {
        val keyword: String get() = keywordLocation.substringAfterLast('/')
        override fun toString() = "$instance [$keywordLocation] $message"
    }

    /**
     * All errors in ≈ Ajv order. [detailed] = library `detailed()` output tree (slow); default = flat
     * [ErrorCollector] leaves, with the failing `then`/`else`/`oneOf`/`anyOf` nodes (Ajv reports an `if`/`oneOf`/`anyOf`
     * error for them, the library does not) rebuilt from the leaves' keyword locations, each after its last leaf.
     */
    fun validate(schema: JsonSchema, document: Any?, detailed: Boolean = false): List<RawError> {
        val out = mutableListOf<RawError>()
        if (detailed) {
            val root = schema.validate(wrap(document), OutputCollector.detailed())
            fun walk(unit: OutputUnit) {
                if (unit.valid) return
                unit.errors.forEach(::walk)
                val kw = unit.keywordLocation.toString()
                if (unit.error != null || kw.substringAfterLast('/') in SYNTHESIZED) {
                    out += RawError(unit.instanceLocation.toString(), kw, unit.error)
                }
            }
            walk(root)
            return out
        }
        val leaves = mutableListOf<RawError>()
        schema.validate(wrap(document), ErrorCollector { leaves += RawError(it.objectPath.toString(), it.schemaPath.toString(), it.message) })
        val lastLeaf = LinkedHashMap<String, Pair<Int, RawError>>()
        val nodesOf = leaves.map { leaf -> syntheticNodes(leaf) }
        nodesOf.forEachIndexed { i, nodes -> nodes.forEach { lastLeaf["${it.keywordLocation}|${it.instance}"] = i to it } }
        leaves.forEachIndexed { i, leaf ->
            out += leaf
            nodesOf[i].asReversed().forEach { n ->
                val key = "${n.keywordLocation}|${n.instance}"
                if (lastLeaf[key]?.first == i && out.none { it.keywordLocation == n.keywordLocation && it.instance == n.instance }) out += n
            }
        }
        return out
    }

    /** `oneOf`/`anyOf`/`then`/`else` nodes on a leaf's keyword location, outer first, with their instance pointer. */
    private fun syntheticNodes(leaf: RawError): List<RawError> {
        val tokens = leaf.keywordLocation.split('/').drop(1)
        val instance = if (leaf.instance.isEmpty()) emptyList() else leaf.instance.split('/').drop(1)
        val nodes = mutableListOf<RawError>()
        var depth = 0
        var i = 0
        fun prefix(end: Int) = "/" + tokens.subList(0, end).joinToString("/")
        fun at(d: Int) = instance.take(d).joinToString("") { "/$it" }
        while (i < tokens.size - 1) {
            when (tokens[i]) {
                "properties", "patternProperties" -> { depth++; i += 2 }
                "additionalProperties", "additionalItems", "contains" -> { depth++; i++ }
                "items" -> { depth++; i += if (tokens[i + 1].toIntOrNull() != null) 2 else 1 }
                "definitions", "dependencies", "allOf" -> i += 2
                "anyOf", "oneOf" -> { nodes += RawError(at(depth), prefix(i + 1), null); i += 2 }
                "then", "else" -> { nodes += RawError(at(depth), prefix(i + 1), null); i++ }
                "propertyNames" -> return nodes
                else -> i++ // \$ref, if, not
            }
        }
        return nodes
    }

    fun isValid(schema: JsonSchema, document: Any?): Boolean = schema.validate(wrap(document), OutputCollector.flag()).valid

    private val SYNTHESIZED = setOf("then", "else", "oneOf", "anyOf")

    /** Ajv-shaped error: instancePath as Ajv reports it, Ajv keyword. */
    private class AjvError(val instancePath: String, val keyword: String, val refError: Boolean)

    private fun toAjv(e: RawError): AjvError {
        val segments = e.keywordLocation.split('/')
        // errors inside `propertyNames` are reported by Ajv on the object, not on the property
        val inPropertyNames = segments.dropLast(1).contains("propertyNames")
        val instance = if (inPropertyNames) e.instance.substringBeforeLast('/', "") else e.instance
        val keyword = when (e.keyword) {
            "then", "else" -> "if"
            else -> e.keyword
        }
        val refError = e.keyword == "additionalProperties" && e.instance.substringAfterLast('/') == "\$ref"
        return AjvError(instance, keyword, refError)
    }

    /**
     * parser-js pointers of the resolved rule, before `$ref` mapping: Spectral `schema` with parser-js
     * `prepareResults`, then better-ajv-errors `makeTree` + `filterRedundantErrors`, then `filterRefErrors(resolved)`.
     */
    fun resolvedPointers(errors: List<RawError>): Set<String> {
        val ajv = errors.filterNot { e -> e.keyword == "required" && missingOnlyRef(e.message) }.map(::toAjv).toMutableList()
        // prepareResults: drop consecutive duplicates of a path and oneOf errors preceded by an error below them
        var i = 0
        while (i < ajv.size) {
            val e = ajv[i]
            if (i + 1 < ajv.size && ajv[i + 1].instancePath == e.instancePath) {
                ajv.removeAt(i + 1)
            } else if (i > 0 && e.keyword == "oneOf" && ajv[i - 1].instancePath.startsWith(e.instancePath)) {
                ajv.removeAt(i)
                i--
            } else {
                i++
            }
        }
        // better-ajv-errors
        val tree = TreeNode()
        for (e in ajv) {
            val parts = if (e.instancePath.isEmpty()) listOf("") else POINTER_PARTS.findAll(e.instancePath).map { it.value }.toList()
            if (parts.isEmpty()) continue
            var node = tree
            for (p in parts) node = node.children.getOrPut(p) { TreeNode() }
            node.errors += e
        }
        filterRedundant(tree, null, null)
        val out = LinkedHashSet<String>()
        fun collect(node: TreeNode) {
            // filterRefErrors(resolved): "$ref is not expected" errors belong to the unresolved rule
            node.errors.forEach { if (!it.refError) out += it.instancePath }
            node.children.values.forEach(::collect)
        }
        collect(tree)
        return out
    }

    private val POINTER_PARTS = Regex("""/[\w${'$'}_-]+(/\d+)?""")

    private class TreeNode {
        val children = LinkedHashMap<String, TreeNode>()
        var errors = mutableListOf<AjvError>()
    }

    private fun filterRedundant(node: TreeNode, parent: TreeNode?, key: String?) {
        if (node.errors.any { it.keyword == "anyOf" } && node.children.isNotEmpty()) node.errors = mutableListOf()
        if (node.errors.isNotEmpty() && node.errors.all { it.keyword == "enum" } && parent != null) {
            if (parent.children.keys.any { it != key }) parent.children.remove(key)
        }
        node.children.toList().forEach { (k, child) -> filterRedundant(child, node, k) }
    }

    /** parser-js pointers of the unresolved rule: objects holding a `$ref` where none is allowed. */
    fun unresolvedPointers(errors: List<RawError>): Set<String> =
        errors.filter { it.keyword == "additionalProperties" && it.instance.substringAfterLast('/') == "\$ref" }
            .mapTo(LinkedHashSet()) { it.instance.substringBeforeLast('/') }

    private fun missingOnlyRef(message: String?): Boolean {
        val list = message?.substringAfter('[', "")?.substringBefore(']') ?: return false
        return list.split(',').map { it.trim() }.all { it == "\$ref" }
    }

    // ---- map contract → library elements (lazy, cycle-breaking) --------------------------------------------

    fun wrap(value: Any?): AbstractElement = wrap(value, null, "")

    private fun wrap(value: Any?, parent: Node?, key: String): AbstractElement = when (value) {
        is Map<*, *> -> cycleRef(value, parent, key) ?: MapNode(value, parent, key)
        is List<*> -> cycleRef(value, parent, key) ?: ListNode(value, parent, key)
        null -> Primitive.NULL
        else -> Primitive(value)
    }

    /** A value already on the ancestor chain becomes `{"$ref": "#<ancestor pointer>"}` (Spectral keeps circular `$ref`s). */
    private fun cycleRef(value: Any, parent: Node?, key: String): AbstractElement? {
        var n = parent
        while (n != null) {
            if (n.value === value) return MapNode(mapOf("\$ref" to "#${n.pointer()}"), parent, key)
            n = n.parent
        }
        return null
    }

    private abstract class Node(val value: Any, val parent: Node?, val key: String) {
        fun pointer(): String = if (parent == null) "" else parent.pointer() + "/" + key.replace("~", "~0").replace("/", "~1")
    }

    private class MapNode(val map: Map<*, *>, parent: Node?, key: String) : Node(map, parent, key), ObjectElement {
        private val children = HashMap<String, AbstractElement>()
        override val keys: Set<String> get() = map.keys.mapTo(LinkedHashSet()) { it as String }
        override fun get(key: String): AbstractElement? =
            if (!map.containsKey(key)) null else children.getOrPut(key) { wrap(map[key], this, key) }
        override fun contains(key: String): Boolean = map.containsKey(key)
        override val size: Int get() = map.size
        override fun iterator(): Iterator<Pair<String, AbstractElement>> =
            map.keys.asSequence().map { k -> (k as String) to get(k)!! }.iterator()
        override fun toString(): String = "{...}"
    }

    private class ListNode(val list: List<*>, parent: Node?, key: String) : Node(list, parent, key), ArrayElement {
        private val children = arrayOfNulls<AbstractElement>(list.size)
        override fun get(index: Int): AbstractElement = children[index] ?: wrap(list[index], this, index.toString()).also { children[index] = it }
        override val size: Int get() = list.size
        override fun iterator(): Iterator<AbstractElement> = (0 until size).asSequence().map { get(it) }.iterator()
        override fun toString(): String = "[...]"
    }

    private class Primitive(val value: Any?) : PrimitiveElement {
        override val isNull: Boolean get() = value == null
        override val isString: Boolean get() = value is String
        override val isBoolean: Boolean get() = value is Boolean
        override val isNumber: Boolean get() = value is Number
        override val longOrNull: Long?
            get() = when (value) {
                is Long -> value
                is Int -> value.toLong()
                is Short -> value.toLong()
                is Byte -> value.toLong()
                else -> null
            }
        override val doubleOrNull: Double? get() = (value as? Double) ?: (value as? Float)?.toDouble()
        override val content: String get() = value?.toString() ?: "null"
        override fun toString(): String = content

        companion object {
            val NULL = Primitive(null)
        }
    }
}
