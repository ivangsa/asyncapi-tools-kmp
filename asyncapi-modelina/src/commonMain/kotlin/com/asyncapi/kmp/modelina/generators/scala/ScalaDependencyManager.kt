package com.asyncapi.kmp.modelina.generators.scala

import com.asyncapi.kmp.modelina.render.AbstractDependencyManager
import kotlin.jvm.JvmOverloads

/** Upstream: src/generators/scala/ScalaDependencyManager.ts */
public class ScalaDependencyManager @JvmOverloads constructor(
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
