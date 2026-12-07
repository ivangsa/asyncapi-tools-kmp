package com.asyncapi.kmp.modelina.generators.kotlin

import com.asyncapi.kmp.modelina.render.AbstractDependencyManager
import kotlin.jvm.JvmOverloads

/** Upstream: src/generators/kotlin/KotlinDependencyManager.ts */
public class KotlinDependencyManager @JvmOverloads constructor(
    public val options: KotlinOptions,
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
