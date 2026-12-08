package com.asyncapi.kmp.tools.optimizer.internal

import com.asyncapi.kmp.tools.optimizer.Action

/**
 * Move every outside node that is not already (identity or value) in `components`.
 *
 * Upstream: packages/optimizer/src/reporters/moveAllToComponents.ts
 */
internal fun moveAllToComponents(optimizeableComponents: List<OptimizableComponentGroup>): InternalReport =
    createReport(::findAllComponents, optimizeableComponents, "moveAllToComponents")

private fun findAllComponents(group: OptimizableComponentGroup): List<InternalReportElement> {
    val inside = group.components.filter(::isInComponents)
    val outside = getOutsideComponents(group.components, inside)
    val result = mutableListOf<InternalReportElement>()
    val reported = HashSet<String>()
    for (component in outside) {
        if (!reported.add(component.path)) continue
        val target = listOf(PathSeg.Key("components"), PathSeg.Key(group.type), PathSeg.Key(getComponentName(component)))
        result += InternalReportElement(path = component.segments, action = Action.Move, target = target)
    }
    return result
}

internal fun getOutsideComponents(
    all: List<OptimizableComponent>,
    inside: List<OptimizableComponent>,
): List<OptimizableComponent> = all.filter { component ->
    !isInComponents(component) && inside.none { isEqual(component.component, it.component, referentialEqualityCheck = true) }
}
