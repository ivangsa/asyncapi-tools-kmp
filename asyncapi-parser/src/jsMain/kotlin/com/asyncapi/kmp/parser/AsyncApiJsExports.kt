@file:OptIn(ExperimentalJsExport::class, DelicateCoroutinesApi::class)

package com.asyncapi.kmp.parser

import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.promise
import kotlin.js.Promise

/*
 * Boundary of the `@asyncapi/parser-kmp` npm package: plain JavaScript values only. The public API (models, collections,
 * types) is `asyncapi-parser/npm/index.mjs`.
 */

private const val IN_MEMORY = "memory://anonymous"

/** `{ document, diagnostics }`: the resolved document, null when a diagnostic is an error. */
@JsExport
fun parseDocument(input: String, source: String? = null): Promise<Any?> = GlobalScope.promise {
    val parser = parser(input, source).validate()
    if (!parser.hasErrors()) {
        parser.dereference().applyTraits().convertSchemaFormats().assignParserIds()
    }
    val result: dynamic = js("({})")
    result.document = if (parser.hasErrors()) null else PlainConverter().convert(parser.getDocument().effectiveRoot)
    result.diagnostics = parser.plainDiagnostics()
    result
}

/** Diagnostics of the structural validation. */
@JsExport
fun validateDocument(input: String, source: String? = null): Promise<Any?> = GlobalScope.promise {
    parser(input, source).validate().plainDiagnostics()
}

private fun parser(input: String, source: String?): AsyncApiParser = AsyncApiParser.fromText(
    input,
    source ?: IN_MEMORY,
    AsyncApiParserOptions(invalidTraitHandling = InvalidTraitHandling.COLLECT_AND_SKIP),
)

private fun AsyncApiParser.hasErrors(): Boolean =
    getDocument().parserDiagnostics.any { it.severity == AsyncApiDiagnosticSeverity.ERROR }

private fun AsyncApiParser.plainDiagnostics(): Any? = PlainConverter().convert(
    getDocument().parserDiagnostics.map { diagnostic ->
        mapOf(
            "code" to diagnostic.code,
            "severity" to diagnostic.severity.name,
            "message" to diagnostic.message,
            "pointer" to diagnostic.pointer,
            "source" to diagnostic.source,
            "line" to diagnostic.sourceLocation?.line,
            "column" to diagnostic.sourceLocation?.column,
        )
    },
)

/** Kotlin maps and lists → JavaScript objects and arrays. Shared and circular references stay shared and circular. */
private class PlainConverter {
    private val converted: dynamic = js("new Map()")

    fun convert(value: Any?): Any? = when (value) {
        is Map<*, *> -> converted.get(value) ?: newObject(value)
        is Collection<*> -> converted.get(value) ?: newArray(value)
        is Long -> value.toDouble()
        else -> value
    }

    private fun newObject(source: Map<*, *>): dynamic {
        val target: dynamic = js("({})")
        converted.set(source, target)
        source.forEach { (key, child) -> define(target, key.toString(), convert(child)) }
        return target
    }

    private fun newArray(source: Collection<*>): dynamic {
        val target: dynamic = js("[]")
        converted.set(source, target)
        source.forEach { target.push(convert(it)) }
        return target
    }

    /** Plain assignment of `__proto__` would change the prototype instead of adding the key. */
    private fun define(target: dynamic, key: String, value: Any?) {
        if (key != "__proto__") {
            target[key] = value
            return
        }
        val descriptor: dynamic = js("({ enumerable: true, configurable: true, writable: true })")
        descriptor.value = value
        js("Object").defineProperty(target, key, descriptor)
    }
}
