package com.asyncapi.kmp.tools.optimizer.internal

import com.asyncapi.kmp.tools.optimizer.Action

/**
 * Unused `components.*` entries (no identity match outside the section).
 *
 * Upstream: packages/optimizer/src/reporters/RemoveComponents.ts
 */
internal fun removeComponents(optimizeableComponents: List<OptimizableComponentGroup>): InternalReport =
    createReport(::findUnusedComponents, optimizeableComponents, "removeComponents")

private fun findUnusedComponents(group: OptimizableComponentGroup): List<InternalReportElement> {
    val inside = group.components.filter(::isInComponents)
    val outside = IdentitySet()
    for (component in group.components) {
        if (!isInComponents(component)) {
            val node = component.component
            if (node != null) outside.add(node)
        }
    }
    return inside.filter { component ->
        val node = component.component
        node == null || node !in outside
    }.map { InternalReportElement(path = it.segments, action = Action.Remove) }
}
