package com.asyncapi.kmp.modelina.generators.csharp

import com.asyncapi.kmp.modelina.render.AbstractDependencyManager
import kotlin.jvm.JvmOverloads

/** Upstream: src/generators/csharp/CSharpDependencyManager.ts */
public class CSharpDependencyManager @JvmOverloads constructor(
    public val options: CSharpOptions,
    dependencies: MutableList<String> = mutableListOf(),
) : AbstractDependencyManager(dependencies)
