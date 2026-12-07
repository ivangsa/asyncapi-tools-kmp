package com.asyncapi.kmp.modelina.generators.rust

import com.asyncapi.kmp.modelina.render.AbstractDependencyManager
import kotlin.jvm.JvmOverloads

/** Upstream: src/generators/rust/RustDependencyManager.ts */
public class RustDependencyManager @JvmOverloads constructor(
    public val options: RustOptions,
    dependencies: MutableList<String> = mutableListOf(),
) : AbstractDependencyManager(dependencies)
