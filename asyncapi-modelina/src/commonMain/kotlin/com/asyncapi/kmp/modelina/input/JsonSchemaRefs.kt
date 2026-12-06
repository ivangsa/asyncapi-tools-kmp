package com.asyncapi.kmp.modelina.input

import com.asyncapi.kmp.modelina.jscompat.jsonStringify
import com.asyncapi.kmp.modelina.util.IdentitySet
import com.asyncapi.kmp.modelina.util.ModelLogger
import io.zenwave360.jsonrefparser.RefParser
import io.zenwave360.jsonrefparser.model.OnCircular
import io.zenwave360.jsonrefparser.model.RefParserOptions
import kotlin.coroutines.cancellation.CancellationException

// Upstream: src/processors/JsonSchemaInputProcessor.ts `dereferenceInputs` (@apidevtools/json-schema-ref-parser,
// `circular: true`, `excludedPathMatcher`), src/processors/OpenAPIInputProcessor.ts / SwaggerInputProcessor.ts
// (`SwaggerParser.dereference`, no exclusion). Here: json-schema-ref-parser-kmp (D5).

/**
 * Input given to a synchronous [AbstractInputProcessor.process] still contains a `$ref` (D8).
 * Use the suspend [AbstractInputProcessor.processResolvingRefs] for such input.
 *
 * @property ref the `$ref` value
 * @property pointer JSON pointer of the schema holding it
 */
public class UnresolvedRefException(public val ref: String, public val pointer: String) : IllegalArgumentException(
    "Unresolved \$ref '$ref' at '$pointer': input with \$ref must be processed with the suspend processResolvingRefs",
)

/** References inside examples should not be de-referenced, unless they are a property. */
private fun isExcludedPath(path: String): Boolean = "/examples/" in path && "/properties/examples/" !in path

private fun childPath(path: String, key: Any): String =
    "$path/" + key.toString().replace("~", "~0").replace("/", "~1")

/** Throws [UnresolvedRefException] for the first `$ref` (string) outside excluded paths. */
internal fun requireNoRefs(schema: Any?) {
    val visited = IdentitySet<Any>()
    fun walk(value: Any?, path: String) {
        if (isExcludedPath(path)) return
        when (value) {
            is Map<*, *> -> {
                if (!visited.add(value)) return
                (value["\$ref"] as? String)?.let { throw UnresolvedRefException(it, path) }
                value.forEach { (k, v) -> walk(v, childPath(path, k!!)) }
            }
            is List<*> -> {
                if (!visited.add(value)) return
                value.forEachIndexed { i, v -> walk(v, childPath(path, i)) }
            }
        }
    }
    walk(schema, "#")
}

private const val DEREF_OPTIONS_JSON = "{\"continueOnError\":true,\"dereference\":{\"circular\":true}}"

/**
 * Dereference all `$ref` instances of [input] (already named). Excluded values (examples) are kept as they are.
 * Circular references become cyclic references (same instance).
 */
internal suspend fun dereferenceInputs(input: Any?, logger: ModelLogger, baseUri: String): Any? {
    val rooted = JsonSchemaInputProcessor.handleRootReference(input, logger)
    logger.debug("Dereferencing all \$ref instances")
    logger.debug("Trying to dereference all \$ref instances from input, using option $DEREF_OPTIONS_JSON.")
    val resolved = try {
        dereferenceDocument(rooted, baseUri, excludeExamples = true)
    } catch (e: IllegalArgumentException) {
        logger.error(e.message ?: "", e.cause)
        throw e
    }
    logger.debug("Successfully dereferenced all \$ref instances from input.", resolved)
    return resolved
}

/**
 * Dereference all `$ref` instances of [input]; circular references become cyclic references (same instance).
 * With [excludeExamples], values at excluded paths (examples) are kept as they are.
 * Throws [IllegalArgumentException] if a reference cannot be resolved.
 */
internal suspend fun dereferenceDocument(input: Any?, baseUri: String, excludeExamples: Boolean = false): Any? {
    val excluded = ExcludedValues(excludeExamples)
    val resolved = try {
        val parser = RefParser.fromText(jsonStringify(excluded.mask(input, "#")), baseUri, RefParserOptions(onCircular = OnCircular.RESOLVE))
        parser.parse()
        parser.dereference()
        val root = parser.getParsedDocument().root
        CircularRefs(root).link()
        root
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        throw IllegalArgumentException("Could not dereference \$ref in input, is all the references correct? ${e.message}", e)
    }
    excluded.restore(resolved)
    return resolved
}

/** Values at excluded paths (if [enabled]), swapped for placeholder strings while dereferencing. */
private class ExcludedValues(private val enabled: Boolean) {
    private val values = mutableListOf<Any?>()
    private val placeholders = HashMap<String, Int>()

    fun mask(value: Any?, path: String): Any? {
        if (enabled && path != "#" && isExcludedPath(path)) {
            val placeholder = "\u0000modelina-excluded-${values.size}"
            placeholders[placeholder] = values.size
            values.add(value)
            return placeholder
        }
        return when (value) {
            is Map<*, *> -> value.entries.associateTo(LinkedHashMap()) { (k, v) -> k as String to mask(v, childPath(path, k)) }
            is List<*> -> value.mapIndexed { i, v -> mask(v, childPath(path, i)) }
            else -> value
        }
    }

    fun restore(root: Any?) {
        if (values.isEmpty()) return
        val visited = IdentitySet<Any>()
        // a masked JSON null restores to null (not to its placeholder)
        fun original(v: Any?): Any? = (v as? String)?.let { placeholders[it] }.let { if (it == null) v else values[it] }
        fun walk(value: Any?) {
            when (value) {
                is MutableMap<*, *> -> {
                    if (!visited.add(value)) return
                    @Suppress("UNCHECKED_CAST")
                    val map = value as MutableMap<String, Any?>
                    for (k in map.keys.toList()) {
                        val v = map[k]
                        val o = original(v)
                        if (o !== v) map[k] = o else walk(o)
                    }
                }
                is MutableList<*> -> {
                    if (!visited.add(value)) return
                    @Suppress("UNCHECKED_CAST")
                    val list = value as MutableList<Any?>
                    for (i in list.indices) {
                        val o = original(list[i])
                        if (o !== list[i]) list[i] = o else walk(o)
                    }
                }
            }
        }
        walk(root)
    }
}

/**
 * json-schema-ref-parser-kmp 0.9.24 leaves a `$ref` to a schema still being resolved (a cycle) in place, even with
 * `OnCircular.RESOLVE`. Replace those local refs by their (resolved) target, so cycles become references to the same
 * instance like upstream `circular: true`. Siblings are merged like the ref parser does (siblings first, target wins).
 */
private class CircularRefs(private val root: Any?) {
    private val visited = IdentitySet<Any>()

    fun link() = walk(root)

    private fun walk(value: Any?) {
        when (value) {
            is MutableMap<*, *> -> {
                if (!visited.add(value)) return
                @Suppress("UNCHECKED_CAST")
                val map = value as MutableMap<String, Any?>
                for (k in map.keys.toList()) map[k] = linked(map[k])
            }
            is MutableList<*> -> {
                if (!visited.add(value)) return
                @Suppress("UNCHECKED_CAST")
                val list = value as MutableList<Any?>
                for (i in list.indices) list[i] = linked(list[i])
            }
        }
    }

    private fun linked(value: Any?): Any? {
        val target = resolve(value, 0)
        walk(target)
        return target
    }

    /** [value] itself, or the target of a leftover `$ref` map. */
    private fun resolve(value: Any?, depth: Int): Any? {
        val map = value as? Map<*, *> ?: return value
        val ref = map["\$ref"] as? String ?: return value
        check(depth < MAX_DEPTH) { "Circular \$ref chain at $ref" }
        require(ref.startsWith("#")) { "Cannot resolve circular \$ref $ref" }
        var node: Any? = root
        for (token in ref.substring(1).split('/').drop(1)) {
            val key = decodeToken(token)
            node = when (val current = resolve(node, depth + 1)) {
                is Map<*, *> -> if (current.containsKey(key)) current[key] else null
                is List<*> -> key.toIntOrNull()?.let { current.getOrNull(it) }
                else -> null
            } ?: throw IllegalArgumentException("Pointer $ref not found")
        }
        val target = resolve(node, depth + 1)
        val siblings = map.filterKeys { it != "\$ref" }
        if (siblings.isEmpty()) return target
        val merged = LinkedHashMap<String, Any?>()
        siblings.forEach { (k, v) -> merged[k as String] = v }
        (target as? Map<*, *>)?.forEach { (k, v) -> merged[k as String] = v }
        return merged
    }

    private companion object {
        const val MAX_DEPTH = 64

        fun decodeToken(token: String): String = percentDecode(token).replace("~1", "/").replace("~0", "~")

        fun percentDecode(s: String): String {
            if ('%' !in s) return s
            val bytes = ArrayList<Byte>()
            val out = StringBuilder()
            var i = 0
            fun flush() {
                if (bytes.isNotEmpty()) out.append(bytes.toByteArray().decodeToString()).also { bytes.clear() }
            }
            while (i < s.length) {
                val hex = if (s[i] == '%' && i + 2 < s.length) s.substring(i + 1, i + 3).toIntOrNull(16) else null
                if (hex != null) {
                    bytes.add(hex.toByte())
                    i += 3
                } else {
                    flush()
                    out.append(s[i])
                    i++
                }
            }
            flush()
            return out.toString()
        }
    }
}
