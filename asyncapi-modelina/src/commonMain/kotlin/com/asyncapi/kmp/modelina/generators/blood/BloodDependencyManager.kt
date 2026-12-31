package com.asyncapi.kmp.modelina.generators.blood

import com.asyncapi.kmp.modelina.render.AbstractDependencyManager
import kotlin.jvm.JvmOverloads

/** Blood has no imports: the default presets add no dependencies. */
public class BloodDependencyManager @JvmOverloads constructor(
    public val options: BloodOptions,
    dependencies: MutableList<String> = mutableListOf(),
) : AbstractDependencyManager(dependencies)
