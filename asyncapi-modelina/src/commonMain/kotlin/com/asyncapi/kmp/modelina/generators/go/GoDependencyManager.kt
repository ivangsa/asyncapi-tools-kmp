package com.asyncapi.kmp.modelina.generators.go

import com.asyncapi.kmp.modelina.render.AbstractDependencyManager
import kotlin.jvm.JvmOverloads

/** Dependencies are Go import paths (e.g. `encoding/json`), quoted in the `import` block. Upstream: src/generators/go/GoDependencyManager.ts */
public class GoDependencyManager @JvmOverloads constructor(
    public val options: GoOptions,
    dependencies: MutableList<String> = mutableListOf(),
) : AbstractDependencyManager(dependencies)
