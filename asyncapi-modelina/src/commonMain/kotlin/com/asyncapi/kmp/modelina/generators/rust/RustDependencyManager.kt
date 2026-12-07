package com.asyncapi.kmp.modelina.generators.rust

import com.asyncapi.kmp.modelina.render.AbstractDependencyManager

/** Upstream: src/generators/rust/RustDependencyManager.ts */
public class RustDependencyManager(
    public val options: RustOptions,
    dependencies: MutableList<String> = mutableListOf(),
) : AbstractDependencyManager(dependencies)
