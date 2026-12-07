package com.asyncapi.kmp.modelina.generators.python

import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModel
import com.asyncapi.kmp.modelina.render.AbstractDependencyManager
import com.asyncapi.kmp.modelina.util.FormatHelpers
import kotlin.jvm.JvmOverloads

private val FROM_IMPORT = Regex("""from ([A-Za-z0-9._]+) import ([A-Za-z0-9_\-,\s]+)""")

/** Upstream: src/generators/python/PythonDependencyManager.ts */
public class PythonDependencyManager @JvmOverloads constructor(
    public val options: PythonOptions,
    dependencies: MutableList<String> = mutableListOf(),
) : AbstractDependencyManager(dependencies) {
    /** Import of a model from its module in [packageName]. */
    public fun renderDependency(model: ConstrainedMetaModel, packageName: String): String =
        "from $packageName.${FormatHelpers.snakeCase(model.name)} import ${model.name}"

    /**
     * Renders all added dependencies a single time.
     *
     * For example `from typing import Dict` and `from typing import Any` form a single import
     * `from typing import Dict, Any`; a `from __future__ import x` import always comes first.
     */
    public fun renderDependencies(): List<String> = moveFutureDependency(mergeIndividualDependencies(dependencies))

    /**
     * Keeps every dependency that is not `from x import y` as is, then renders one `from x import y1, y2` per
     * module (unique names, first-seen order).
     */
    private fun mergeIndividualDependencies(individualDependencies: List<String>): MutableList<String> {
        val importMap = LinkedHashMap<String, MutableList<String>>()
        val dependenciesToRender = mutableListOf<String>()
        for (dependency in individualDependencies) {
            val match = FROM_IMPORT.find(dependency)
            if (match == null) {
                dependenciesToRender.add(dependency)
            } else {
                val toImport = match.groupValues[2].split(",").map { it.trim() }
                importMap.getOrPut(match.groupValues[1]) { mutableListOf() }.addAll(toImport)
            }
        }
        for ((from, toImport) in importMap) {
            dependenciesToRender.add("from $from import ${toImport.distinct().joinToString(", ")}")
        }
        return dependenciesToRender
    }

    private fun moveFutureDependency(individualDependencies: MutableList<String>): List<String> {
        val futureDependencyIndex = individualDependencies.indexOfFirst { it.contains("__future__") }
        if (futureDependencyIndex != -1) {
            individualDependencies.add(0, individualDependencies.removeAt(futureDependencyIndex))
        }
        return individualDependencies
    }
}
