package com.asyncapi.kmp.modelina.generators.csharp

import com.asyncapi.kmp.modelina.render.AbstractDependencyManager

/** Upstream: src/generators/csharp/CSharpDependencyManager.ts */
public class CSharpDependencyManager(
    public val options: CSharpOptions,
    dependencies: MutableList<String> = mutableListOf(),
) : AbstractDependencyManager(dependencies)
