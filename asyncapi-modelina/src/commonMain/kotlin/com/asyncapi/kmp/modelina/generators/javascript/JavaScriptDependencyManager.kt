package com.asyncapi.kmp.modelina.generators.javascript

import com.asyncapi.kmp.modelina.render.AbstractDependencyManager
import com.asyncapi.kmp.modelina.render.renderJavaScriptDependency
import kotlin.jvm.JvmOverloads

/** Upstream: src/generators/javascript/JavaScriptDependencyManager.ts */
public class JavaScriptDependencyManager @JvmOverloads constructor(
    public val options: JavaScriptOptions,
    dependencies: MutableList<String> = mutableListOf(),
) : AbstractDependencyManager(dependencies) {
    /** Simple helper function to render a dependency based on the module system that the user defines. */
    public fun renderDependency(toImport: String, fromModule: String): String =
        renderJavaScriptDependency(toImport, fromModule, options.moduleSystem.name)
}
