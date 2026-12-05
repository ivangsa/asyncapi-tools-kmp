package com.asyncapi.kmp.modelina.render

/** Port of `generators/AbstractDependencyManager.ts`. */
public open class AbstractDependencyManager(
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
