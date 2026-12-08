package com.asyncapi.kmp.tools.optimizer.internal

import com.asyncapi.kmp.tools.optimizer.Action

/**
 * Channel-side nodes that can `$ref` an equal node already in `components`.
 *
 * Upstream: packages/optimizer/src/reporters/ReuseComponents.ts
 */
internal fun reuseComponents(optimizeableComponents: List<OptimizableComponentGroup>): InternalReport =
    createReport(::findReusableComponents, optimizeableComponents, "reuseComponents")

private fun isChannelToComponent(a: OptimizableComponent, b: OptimizableComponent): Boolean =
    isInChannels(a) && isInComponents(b)

private fun findReusableComponents(group: OptimizableComponentGroup): List<InternalReportElement> {
    val elements = mutableListOf<InternalReportElement>()
    for (component1 in group.components) {
        for (component2 in group.components) {
            if (component1.path == component2.path || !isChannelToComponent(component1, component2)) continue
            if (isEqual(component1.component, component2.component, referentialEqualityCheck = false)) {
                elements += InternalReportElement(
                    path = component1.segments,
                    action = Action.Reuse,
                    target = component2.segments,
                )
                break
            }
        }
    }
    return elements
}
