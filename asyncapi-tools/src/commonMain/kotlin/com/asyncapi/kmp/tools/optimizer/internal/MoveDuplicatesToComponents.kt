package com.asyncapi.kmp.tools.optimizer.internal

import com.asyncapi.kmp.tools.optimizer.Action

/**
 * Move the first of each duplicate cluster into `components`; reuse the rest.
 *
 * Upstream: packages/optimizer/src/reporters/moveDuplicatesToComponents.ts
 */
internal fun moveDuplicatesToComponents(optimizeableComponents: List<OptimizableComponentGroup>): InternalReport =
    createReport(::findDuplicateComponents, optimizeableComponents, "moveDuplicatesToComponents")

private fun findDuplicateComponents(group: OptimizableComponentGroup): List<InternalReportElement> {
    val inside = group.components.filter(::isInComponents)
    val outside = getOutsideComponents(group.components, inside)
    val result = mutableListOf<InternalReportElement>()
    val movedPath = HashSet<String>()
    val targetByPath = HashMap<String, List<PathSeg>>()

    for (index in outside.indices) {
        val component = outside[index]
        for (j in (index + 1) until outside.size) {
            val compare = outside[j]
            if (!isEqual(component.component, compare.component, referentialEqualityCheck = false)) continue
            val existingTarget = targetByPath[component.path]
            if (existingTarget == null && component.path !in movedPath) {
                val target = listOf(
                    PathSeg.Key("components"),
                    PathSeg.Key(group.type),
                    PathSeg.Key(getComponentName(component)),
                )
                result += InternalReportElement(path = component.segments, action = Action.Move, target = target)
                result += InternalReportElement(path = compare.segments, action = Action.Reuse, target = target)
                movedPath += component.path
                targetByPath[component.path] = target
                targetByPath[compare.path] = target
            } else {
                // QUIRK Q403 (fixed): upstream reused `component` (the first, already moved) instead of
                // `compareComponent` (the later duplicate).
                val target = existingTarget ?: targetByPath[component.path] ?: continue
                if (compare.path in movedPath || targetByPath.containsKey(compare.path)) continue
                result += InternalReportElement(path = compare.segments, action = Action.Reuse, target = target)
                targetByPath[compare.path] = target
            }
        }
    }
    return result
}
