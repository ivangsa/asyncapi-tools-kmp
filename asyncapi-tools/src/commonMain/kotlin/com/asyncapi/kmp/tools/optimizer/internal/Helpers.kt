package com.asyncapi.kmp.tools.optimizer.internal

import com.asyncapi.kmp.parser.AsyncApiParser
import com.asyncapi.kmp.tools.optimizer.OptimizerErrorCode
import com.asyncapi.kmp.tools.optimizer.OptimizerInputError

/**
 * Helpers shared by reporters and [com.asyncapi.kmp.tools.optimizer.Optimizer].
 *
 * Upstream: packages/optimizer/src/utils/Helpers.ts
 */

/**
 * Parent of [element] must exist on [asyncapiFile] and must not itself be a `$ref`.
 *
 * // QUIRK Q401 (fixed): upstream `_.get` of a missing parent is `undefined`, and `_.has(undefined, '$ref')`
 * is false, so nested paths under a `$ref` (e.g. `...myMessage.payload.properties.displayName`) were kept
 * and `_.set` created extra keys beside the `$ref`.
 */
internal fun hasParent(element: InternalReportElement, asyncapiFile: Any?): Boolean {
    if (element.path.isEmpty()) return false
    val parentPath = element.path.dropLast(1)
    if (parentPath.isEmpty()) return true
    val parent = pathGet(asyncapiFile, parentPath) ?: return false
    val map = parent.asStringMap() ?: return true
    return !map.containsKey("\$ref")
}

internal fun createReport(
    reportFn: (OptimizableComponentGroup) -> List<InternalReportElement>,
    optimizeableComponents: List<OptimizableComponentGroup>,
    reporterType: String,
): InternalReport = InternalReport(
    type = reporterType,
    elements = optimizeableComponents.flatMap(reportFn),
)

internal fun sortReportElements(report: InternalReport): InternalReport {
    val sorted = report.elements.sortedWith(
        compareBy<InternalReportElement> { it.action.id.length }
            .thenByDescending { toLodashPath(it.path).length },
    )
    return InternalReport(report.type, sorted)
}

internal fun filterReportElements(reports: List<InternalReport>): List<InternalReport> {
    val reuseTargets = HashSet<String>()
    for (report in reports) {
        if (report.type == "reuseComponents") {
            for (element in report.elements) {
                val target = element.target ?: continue
                reuseTargets += toLodashPath(target)
            }
        }
    }
    return reports.map { report ->
        if (report.type != "removeComponents") return@map report
        InternalReport(
            report.type,
            report.elements.filter { toLodashPath(it.path) !in reuseTargets },
        )
    }
}

internal fun isInComponents(component: OptimizableComponent): Boolean =
    component.path.startsWith("components.")

internal fun isInChannels(component: OptimizableComponent): Boolean =
    component.path.startsWith("channels.")

internal suspend fun toJS(asyncapiYAMLorJSON: Any?): Any? = when (asyncapiYAMLorJSON) {
    is Map<*, *> -> cloneGraph(asyncapiYAMLorJSON)
    is String -> {
        val parsed = AsyncApiParser.fromText(asyncapiYAMLorJSON).parse().getDocument().effectiveRoot
        cloneGraph(parsed)
    }
    else -> throw OptimizerInputError(
        OptimizerErrorCode.INPUT_INVALID,
        "Unknown input: Please make sure that your input is an Object/String of a valid AsyncAPI specification document.",
    )
}

internal fun getComponentName(component: OptimizableComponent): String {
    val origin = component.component.asStringMap()?.get("x-origin")
    if (origin != null) {
        return origin.toString().split('/').last()
    }
    // QUIRK Q400 (fixed): last path *segment*, not `path.split('.').last()` (keys may contain `.`).
    return when (val last = component.segments.lastOrNull()) {
        is PathSeg.Key -> last.name
        is PathSeg.Index -> last.index.toString()
        null -> ""
    }
}
