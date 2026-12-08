package com.asyncapi.kmp.parser.bundle

import com.asyncapi.kmp.parser.AsyncApiDiagnostic
import com.asyncapi.kmp.parser.AsyncApiDiagnosticSeverity
import com.asyncapi.kmp.parser.IdentitySet
import com.asyncapi.kmp.parser.JsonGraphCopier
import com.asyncapi.kmp.parser.asMutableStringMap
import com.asyncapi.kmp.parser.asStringMap
import com.asyncapi.kmp.parser.escapePointerToken
import io.zenwave360.jsonrefparser.JsonPointer
import io.zenwave360.jsonrefparser.RefParser
import kotlin.coroutines.cancellation.CancellationException

/**
 * Inlines external `$ref`s (and 2.x local `$ref`s / 3.x local `$ref`s that are not required Reference Objects)
 * into one document. Circular `$ref`s stay as `$ref`.
 *
 * Upstream: packages/bundler/src/index.ts, parser.ts, util.ts
 */
internal class Bundler(
    private val options: BundleOptions,
    private val newParser: (String) -> RefParser,
    private val diagnostics: MutableList<AsyncApiDiagnostic>,
) {
    private val bundledDocs = linkedMapOf<String, Any?>()
    private val inProgress = mutableSetOf<String>()

    suspend fun bundle(
        root: Any?,
        documentUri: String,
        extraFiles: List<String>,
    ): Any? {
        val major = specMajorVersion(root)
        var bundled: Any? = bundleDocument(copyOf(root), documentUri, major)

        for (file in extraFiles) {
            val uri = resolveBundlePath(file, options.baseDir)
            val loaded = loadRaw(uri) ?: continue
            val fileMajor = specMajorVersion(loaded)
            if (!acceptVersion(major, fileMajor, "Unable to bundle specification files of different major versions")) {
                continue
            }
            bundled = mergeInto(bundled, bundleDocument(copyOf(loaded), uri, fileMajor))
        }

        val base = options.base
        if (base != null) {
            val baseUri = resolveBundlePath(base, options.baseDir)
            val loaded = loadRaw(baseUri)
            if (loaded != null) {
                val baseMajor = specMajorVersion(loaded)
                if (acceptVersion(major, baseMajor, "Base file has different major version than other specification files")) {
                    bundled = mergeInto(bundled, bundleDocument(copyOf(loaded), baseUri, baseMajor))
                }
            }
        }

        val map = bundled.asStringMap() ?: return bundled
        return JsonGraphCopier().copy(orderPropsAccToAsyncAPISpec(map))
    }

    private suspend fun bundleDocument(root: Any?, documentUri: String, major: Int): Any? {
        bundledDocs[documentUri] = root
        val ctx = BundleContext(root, documentUri, major)
        return rewrite(root, ctx, "", IdentitySet())
    }

    private suspend fun rewrite(value: Any?, ctx: BundleContext, pointer: String, ancestors: IdentitySet): Any? {
        when (value) {
            is MutableMap<*, *> -> {
                @Suppress("UNCHECKED_CAST")
                val map = value as MutableMap<String, Any?>
                if (!ancestors.add(map)) return map
                val ref = map["\$ref"]
                if (ref is String && shouldInline(ref, pointer, ctx.major)) {
                    val inlined = resolveRef(ref, ctx, pointer, ancestors)
                    if (inlined !== map) {
                        ancestors.remove(map)
                        return inlined
                    }
                }
                for (key in map.keys.toList()) {
                    map[key] = rewrite(map[key], ctx, "$pointer/${escapePointerToken(key)}", ancestors)
                }
                ancestors.remove(map)
                return map
            }
            is MutableList<*> -> {
                @Suppress("UNCHECKED_CAST")
                val list = value as MutableList<Any?>
                if (!ancestors.add(list)) return list
                for (i in list.indices) {
                    list[i] = rewrite(list[i], ctx, "$pointer/$i", ancestors)
                }
                ancestors.remove(list)
                return list
            }
            else -> return value
        }
    }

    private fun shouldInline(ref: String, pointer: String, major: Int): Boolean {
        val path = if (pointer.startsWith("#")) pointer else "#$pointer"
        return !isExcludedRefPath(path, major)
    }

    private suspend fun resolveRef(
        ref: String,
        ctx: BundleContext,
        pointer: String,
        ancestors: IdentitySet,
    ): Any? {
        val (pathPart, fragment) = splitRef(ref)
        val targetUri = if (pathPart.isEmpty()) ctx.uri else resolveUri(ctx.uri, pathPart)
        val jsonPointer = if (pointer.startsWith("#")) pointer else "#$pointer"

        if (pathPart.isEmpty()) {
            val target = pointerValue(ctx.root, fragment)
            if (target == null) {
                missingRef(ref, jsonPointer)
                return refMap(ref)
            }
            if (target is Any && ancestors.contains(target)) {
                return refMap(ref)
            }
            val rewritten = rewrite(target, ctx, fragmentPointer(fragment), ancestors)
            return withOrigin(rewritten, ref)
        }

        val external = loadAndBundle(targetUri, ctx.major) ?: run {
            missingRef(ref, jsonPointer)
            return refMap(ref)
        }
        val target = pointerValue(external, fragment)
        if (target == null) {
            missingRef(ref, jsonPointer)
            return refMap(ref)
        }
        return withOrigin(copyOf(target), ref)
    }

    private suspend fun loadAndBundle(uri: String, major: Int): Any? {
        bundledDocs[uri]?.let { return it }
        if (!inProgress.add(uri)) return null
        return try {
            val loaded = loadRaw(uri) ?: return null
            val copy = copyOf(loaded)
            bundledDocs[uri] = copy
            val fileMajor = specMajorVersion(copy).let { if (it < 0) major else it }
            bundleDocument(copy, uri, fileMajor)
        } finally {
            inProgress.remove(uri)
        }
    }

    private suspend fun loadRaw(uri: String): Any? {
        val parser = newParser(uri)
        return try {
            parser.parse()
            parser.getParsedDocument().root
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            diagnostics += AsyncApiDiagnostic(
                code = BundlerErrorCode.DOCUMENT_PARSE_FAILED.takeIf { e.message?.contains("parse", ignoreCase = true) == true }
                    ?: BundlerErrorCode.REFERENCE_RESOLUTION_FAILED,
                severity = AsyncApiDiagnosticSeverity.ERROR,
                message = e.message ?: "Failed to load $uri",
            )
            null
        }
    }

    private fun acceptVersion(expected: Int, actual: Int, message: String): Boolean {
        if (expected < 0 || actual < 0 || expected == actual) return true
        diagnostics += AsyncApiDiagnostic(
            code = BundlerErrorCode.VERSION_MISMATCH,
            severity = AsyncApiDiagnosticSeverity.ERROR,
            message = message,
        )
        return false
    }

    private fun missingRef(ref: String, pointer: String) {
        diagnostics += AsyncApiDiagnostic(
            code = BundlerErrorCode.REFERENCE_RESOLUTION_FAILED,
            severity = AsyncApiDiagnosticSeverity.ERROR,
            message = "Unable to resolve \$ref '$ref'",
            pointer = pointer,
        )
    }

    private fun withOrigin(value: Any?, ref: String): Any? {
        if (!options.xOrigin) return value
        val map = value.asMutableStringMap() ?: return value
        map["x-origin"] = ref
        return map
    }

    private fun pointerValue(root: Any?, fragment: String): Any? {
        if (fragment.isEmpty() || fragment == "#") return root
        val pointer = if (fragment.startsWith("#")) fragment.substring(1) else fragment
        val normalized = if (pointer.startsWith("/")) pointer else "/$pointer"
        return try {
            JsonPointer.parseFragment(normalized).resolve(root)
        } catch (_: Exception) {
            null
        }
    }

    private fun fragmentPointer(fragment: String): String =
        when {
            fragment.isEmpty() || fragment == "#" -> ""
            fragment.startsWith("#") -> fragment.substring(1)
            else -> fragment
        }

    private fun refMap(ref: String): MutableMap<String, Any?> = linkedMapOf("\$ref" to ref)

    private fun copyOf(value: Any?): Any? = JsonGraphCopier().copy(value)

    private class BundleContext(val root: Any?, val uri: String, val major: Int)
}
