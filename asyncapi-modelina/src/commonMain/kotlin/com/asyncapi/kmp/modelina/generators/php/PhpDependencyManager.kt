package com.asyncapi.kmp.modelina.generators.php

import com.asyncapi.kmp.modelina.render.AbstractDependencyManager
import kotlin.jvm.JvmOverloads

/** Upstream: src/generators/php/PhpDependencyManager.ts */
public class PhpDependencyManager @JvmOverloads constructor(
    public val options: PhpOptions,
    dependencies: MutableList<String> = mutableListOf(),
) : AbstractDependencyManager(dependencies)
