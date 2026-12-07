package com.asyncapi.kmp.modelina.generators.scala

import com.asyncapi.kmp.modelina.render.AbstractDependencyManager

/** Upstream: src/generators/scala/ScalaDependencyManager.ts */
public class ScalaDependencyManager(
    public val options: ScalaOptions,
    dependencies: MutableList<String> = mutableListOf(),
) : AbstractDependencyManager(dependencies) {
    /**
     * Adds a dependency package ensuring correct syntax.
     *
     * @param dependency package to import, for example `javax.validation.constraints.*`
     */
    override fun addDependency(dependency: String) {
        super.addDependency("import $dependency")
    }
}
