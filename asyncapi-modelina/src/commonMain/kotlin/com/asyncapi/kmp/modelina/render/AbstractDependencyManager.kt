package com.asyncapi.kmp.modelina.render

import kotlin.jvm.JvmOverloads

/** Port of `generators/AbstractDependencyManager.ts`. */
public open class AbstractDependencyManager @JvmOverloads constructor(
    public var dependencies: MutableList<String> = mutableListOf(),
) {
    /**
     * Adds a dependency while ensuring that unique dependencies.
     *
     * @param dependency complete dependency string so it can be rendered as is.
     */
    public open fun addDependency(dependency: String) {
        if (!dependencies.contains(dependency)) {
            dependencies.add(dependency)
        }
    }
}
