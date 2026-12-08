package com.asyncapi.kmp.tools.optimizer.internal

import com.asyncapi.kmp.tools.optimizer.Action
import com.asyncapi.kmp.tools.optimizer.Report
import com.asyncapi.kmp.tools.optimizer.ReportElement

/**
 * A node the reporters can act on. Holds the map-contract value (identity-meaningful).
 *
 * Upstream: packages/optimizer/src/types.ts (`OptimizableComponent`)
 */
internal class OptimizableComponent(
    internal val segments: List<PathSeg>,
    internal val component: Any?,
) {
    internal val path: String get() = toLodashPath(segments)
}

/**
 * Upstream: packages/optimizer/src/types.ts (`OptimizableComponentGroup`)
 */
internal class OptimizableComponentGroup(
    internal val type: String,
    internal val components: List<OptimizableComponent>,
)

internal class InternalReportElement(
    internal val path: List<PathSeg>,
    internal val action: Action,
    internal val target: List<PathSeg>? = null,
) {
    internal fun toPublic(): ReportElement = ReportElement(
        path = toLodashPath(path),
        action = action,
        target = target?.let { toLodashPath(it) },
    )
}

internal class InternalReport(
    internal val type: String,
    internal val elements: List<InternalReportElement>,
) {
    internal fun toPublic(): Report = Report(type, elements.map { it.toPublic() })
}
