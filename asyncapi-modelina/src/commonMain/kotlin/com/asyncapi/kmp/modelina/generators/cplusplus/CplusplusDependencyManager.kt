package com.asyncapi.kmp.modelina.generators.cplusplus

import com.asyncapi.kmp.modelina.render.AbstractDependencyManager
import kotlin.jvm.JvmOverloads

/** Dependencies are `#include` lines (e.g. `#include <string>`). Upstream: src/generators/cplusplus/CplusplusDependencyManager.ts */
public class CplusplusDependencyManager @JvmOverloads constructor(
    public val options: CplusplusOptions,
    dependencies: MutableList<String> = mutableListOf(),
) : AbstractDependencyManager(dependencies)
