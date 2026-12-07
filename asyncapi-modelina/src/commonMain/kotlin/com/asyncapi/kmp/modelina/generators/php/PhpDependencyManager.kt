package com.asyncapi.kmp.modelina.generators.php

import com.asyncapi.kmp.modelina.render.AbstractDependencyManager

/** Upstream: src/generators/php/PhpDependencyManager.ts */
public class PhpDependencyManager(
    public val options: PhpOptions,
    dependencies: MutableList<String> = mutableListOf(),
) : AbstractDependencyManager(dependencies)
