package com.asyncapi.kmp.tools.optimizer

import com.asyncapi.kmp.parser.AsyncApiDiagnosticSeverity
import com.asyncapi.kmp.parser.AsyncApiParser
import kotlin.coroutines.cancellation.CancellationException
import com.asyncapi.kmp.tools.optimizer.internal.InternalReport
import com.asyncapi.kmp.tools.optimizer.internal.InternalReportElement
import com.asyncapi.kmp.tools.optimizer.internal.JsonText
import com.asyncapi.kmp.tools.optimizer.internal.YamlEmitter
import com.asyncapi.kmp.tools.optimizer.internal.PathSeg
import com.asyncapi.kmp.tools.optimizer.internal.cloneMap
import com.asyncapi.kmp.tools.optimizer.internal.filterReportElements
import com.asyncapi.kmp.tools.optimizer.internal.getOptimizableComponents
import com.asyncapi.kmp.tools.optimizer.internal.hasParent
import com.asyncapi.kmp.tools.optimizer.internal.isEmptyContainer
import com.asyncapi.kmp.tools.optimizer.internal.moveAllToComponents
import com.asyncapi.kmp.tools.optimizer.internal.moveDuplicatesToComponents
import com.asyncapi.kmp.tools.optimizer.internal.pathGet
import com.asyncapi.kmp.tools.optimizer.internal.pathSet
import com.asyncapi.kmp.tools.optimizer.internal.pathUnset
import com.asyncapi.kmp.tools.optimizer.internal.removeComponents
import com.asyncapi.kmp.tools.optimizer.internal.reuseComponents
import com.asyncapi.kmp.tools.optimizer.internal.sortReportElements
import com.asyncapi.kmp.tools.optimizer.internal.toJsonPointerRef
import com.asyncapi.kmp.tools.optimizer.internal.toLodashPath
import kotlin.jvm.JvmOverloads

/**
 * Entry point: parse an AsyncAPI document, report reusable/duplicate/unused components, apply the
 * selected reporters, return the optimized map (and YAML/JSON text).
 *
 * Upstream: packages/optimizer/src/Optimizer.ts
 */
public class Optimizer public constructor(input: Any?) {
    private val rawInput: Any? = input
    private var outputObject: MutableMap<String, Any?>? = null
    private var reports: List<InternalReport>? = null

    init {
        when (input) {
            is String, is Map<*, *> -> {}
            else -> throw OptimizerInputError(
                OptimizerErrorCode.INPUT_INVALID,
                "Unknown input: Please make sure that your input is an Object/String of a valid AsyncAPI specification document.",
            )
        }
    }

    /**
     * Parse the document, collect components, run all reporters, filter and sort.
     * Must be called before [getOptimizedDocument] / [getOptimizedDocumentMap].
     */
    public suspend fun getReport(): List<Report> {
        val text = when (val input = rawInput) {
            is String -> input
            is Map<*, *> -> JsonText.stringify(input)
            else -> throw OptimizerInputError(
                OptimizerErrorCode.INPUT_INVALID,
                "Unknown input: Please make sure that your input is an Object/String of a valid AsyncAPI specification document.",
            )
        }
        val parser = try {
            AsyncApiParser.fromText(text).parse()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw OptimizerParseError(
                OptimizerErrorCode.DOCUMENT_PARSE_FAILED,
                "Parsing failed.",
                details = e.message,
                cause = e,
            )
        }
        val parsed = parser.getDocument()
        if (!parsed.version.isSupported) {
            throw OptimizerParseError(
                OptimizerErrorCode.DOCUMENT_PARSE_FAILED,
                "Parsing failed.",
                details = parsed.parserDiagnostics,
            )
        }
        // Upstream `parser.parse()` validates and rejects documents with ERROR diagnostics.
        val validated = try {
            parser.validate().getDocument().parserDiagnostics
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw OptimizerParseError(
                OptimizerErrorCode.DOCUMENT_PARSE_FAILED,
                "Parsing failed.",
                details = e.message,
                cause = e,
            )
        }
        val errors = validated.filter { it.severity == AsyncApiDiagnosticSeverity.ERROR }
        if (errors.isNotEmpty()) {
            throw OptimizerParseError(OptimizerErrorCode.DOCUMENT_PARSE_FAILED, "Parsing failed.", details = errors)
        }
        // parse() without dereference: effectiveRoot still has `$ref`s. `source.root` is a
        // ParsedDocument field and that type is not on this module's classpath (parser uses
        // implementation() for json-schema-ref-parser).
        val unresolved = cloneMap(parsed.effectiveRoot)
        parser.dereference()
        val resolved = parser.getDocument().effectiveRoot
        outputObject = unresolved
        val components = getOptimizableComponents(resolved)
        val rawReports = listOf(
            removeComponents(components),
            reuseComponents(components),
            moveAllToComponents(components),
            moveDuplicatesToComponents(components),
        )
        val withParents = rawReports.map { report ->
            InternalReport(
                report.type,
                report.elements.filter { hasParent(it, unresolved) },
            )
        }
        val filtered = filterReportElements(withParents)
        val sorted = filtered.map { sortReportElements(it) }
        reports = sorted
        return sorted.map { it.toPublic() }
    }

    /**
     * Apply the selected reporters to a clone of the unresolved document and serialize it.
     *
     * Upstream returns YAML (`js-yaml.dump`) or compact JSON (`JSON.stringify`). YAML style here is
     * the copied [YamlEmitter] (block style); compare as values including key order.
     */
    @JvmOverloads
    public fun getOptimizedDocument(options: OptimizerOptions = OptimizerOptions()): String {
        val map = getOptimizedDocumentMap(options)
        return try {
            when (options.output) {
                Output.JSON -> JsonText.stringify(map)
                Output.YAML -> YamlEmitter.emit(map)
            }
        } catch (e: Exception) {
            throw OptimizerSerializationError(
                OptimizerErrorCode.SERIALIZATION_FAILED,
                "Failed to serialize the optimized AsyncAPI document.",
                cause = e,
            )
        }
    }

    /**
     * Apply the selected reporters; return the optimized document as a map (key order preserved).
     *
     * // QUIRK Q404 (fixed): upstream mutates stored report elements when filtering schemas and
     * mutates the working document in place, so a second call with other options is wrong.
     */
    @JvmOverloads
    public fun getOptimizedDocumentMap(options: OptimizerOptions = OptimizerOptions()): Map<String, Any?> {
        val stored = reports ?: throw OptimizerStateError(
            OptimizerErrorCode.REPORT_NOT_GENERATED,
            "No report has been generated. please first generate a report by calling getReport method.",
        )
        val source = outputObject ?: throw OptimizerStateError(
            OptimizerErrorCode.REPORT_NOT_GENERATED,
            "No report has been generated. please first generate a report by calling getReport method.",
        )
        val doc = cloneMap(source)
        for (report in stored) {
            val elements = if (options.disableOptimizationFor.schema) {
                report.elements.filter { element ->
                    val target = element.target ?: return@filter true
                    !toLodashPath(target).contains(".schemas.")
                }
            } else {
                report.elements
            }
            if (options.rules.isEnabled(report.type)) {
                applyReport(doc, elements)
            }
        }
        return doc
    }

    private fun applyReport(doc: MutableMap<String, Any?>, changes: List<InternalReportElement>) {
        for (change in changes) {
            when (change.action) {
                Action.Move -> {
                    // QUIRK Q405 (fixed): an element whose path was already moved to `components` (an ancestor is now
                    // a `$ref`) is stale. Upstream overwrites the target with `undefined` and writes beside the `$ref`.
                    val value = pathGet(doc, change.path) ?: continue
                    val target = change.target ?: continue
                    pathSet(doc, target, value)
                    pathSet(doc, change.path, refObject(target))
                }
                Action.Reuse -> {
                    val target = change.target ?: continue
                    // QUIRK Q405 (fixed): stale element, see Move.
                    if (pathGet(doc, target) != null && pathGet(doc, change.path) != null) {
                        pathSet(doc, change.path, refObject(target))
                    }
                }
                Action.Remove -> {
                    pathUnset(doc, change.path)
                    removeEmptyParent(doc, change.path)
                }
            }
        }
    }

    private fun refObject(target: List<PathSeg>): Map<String, Any?> =
        linkedMapOf("\$ref" to toJsonPointerRef(target))

    private fun removeEmptyParent(doc: MutableMap<String, Any?>, childPath: List<PathSeg>) {
        if (childPath.size < 2) return
        val parentPath = childPath.dropLast(1)
        val parent = pathGet(doc, parentPath)
        if (isEmptyContainer(parent)) {
            pathUnset(doc, parentPath)
        }
    }
}
