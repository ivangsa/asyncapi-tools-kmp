package com.asyncapi.kmp.modelina.generators.cplusplus

import com.asyncapi.kmp.modelina.render.AbstractDependencyManager

/** Dependencies are `#include` lines (e.g. `#include <string>`). Upstream: src/generators/cplusplus/CplusplusDependencyManager.ts */
public class CplusplusDependencyManager(
    public val options: CplusplusOptions,
    dependencies: MutableList<String> = mutableListOf(),
) : AbstractDependencyManager(dependencies)
