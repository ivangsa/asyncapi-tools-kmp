package com.asyncapi.kmp.modelina.testing

import com.asyncapi.kmp.modelina.jscompat.jsNumberToString
import com.asyncapi.kmp.modelina.util.IdentitySet

/** JS `undefined` for [JsPrettyObject] properties (pretty-format prints keys whose value is undefined). */
internal object JsUndefined

/**
 * A Kotlin object that pretty-formats like a JS class instance: `<jsConstructorName> {` + sorted keys.
 * Ported model classes (CommonModel, InputMetaModel...) implement this in tests to match upstream snapshots.
 */
internal interface JsPrettyObject {
    val jsConstructorName: String

    /** Own enumerable properties as JS would have them (use [JsUndefined] for `undefined`). */
    fun jsProperties(): Map<String, Any?>
}

/**
 * Port of pretty-format 27 as used by jest-snapshot 27: indent 2, escapeString true,
 * printBasicPrototype true (`Array [`, `Object {`), printFunctionName false, object keys sorted.
 * Kotlin Map = JS plain object; List/Array = JS Array; Set = JS Set.
 */
internal fun prettyFormat(value: Any?): String = Printer().print(value, "")

private class Printer {
    private val refs = IdentitySet<Any>()

    fun print(v: Any?, indent: String): String = when (v) {
        null -> "null"
        JsUndefined -> "undefined"
        is Boolean -> v.toString()
        is Number -> if (v is Double && v == 0.0 && 1.0 / v < 0) "-0" else jsNumberToString(v)
        is String -> "\"" + v.replace("\\", "\\\\").replace("\"", "\\\"") + "\""
        is Function<*> -> "[Function]"
        else -> printComplex(v, indent)
    }

    private fun printComplex(v: Any, indent: String): String {
        if (v in refs) return "[Circular]"
        refs.add(v)
        val inner = "$indent  "
        val s = when (v) {
            is List<*> -> list("Array [", "]", v.map { print(it, inner) }, indent)
            is Array<*> -> list("Array [", "]", v.map { print(it, inner) }, indent)
            is Set<*> -> list("Set {", "}", v.map { print(it, inner) }, indent)
            is Map<*, *> -> obj("Object", v.entries.associate { it.key.toString() to it.value }, indent)
            is JsPrettyObject -> obj(v.jsConstructorName, v.jsProperties(), indent)
            else -> error("prettyFormat: unsupported type ${v::class}; implement JsPrettyObject")
        }
        refs.remove(v)
        return s
    }

    private fun list(open: String, close: String, items: List<String>, indent: String): String =
        if (items.isEmpty()) {
            "${open}${close}"
        } else {
            items.joinToString("", "$open\n", "$indent$close") { "$indent  $it,\n" }
        }

    private fun obj(name: String, props: Map<String, Any?>, indent: String): String {
        val keys = props.keys.sortedWith(::jsCompareStrings)
        if (keys.isEmpty()) return "$name {}"
        val inner = "$indent  "
        return keys.joinToString("", "$name {\n", "$indent}") { k ->
            "$inner${print(k, inner)}: ${print(props[k], inner)},\n"
        }
    }
}

/** JS default `Array.prototype.sort()` comparison for strings: UTF-16 code unit order. */
private fun jsCompareStrings(a: String, b: String): Int = a.compareTo(b)
