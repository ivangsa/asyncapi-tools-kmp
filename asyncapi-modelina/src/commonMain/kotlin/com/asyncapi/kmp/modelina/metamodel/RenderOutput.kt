package com.asyncapi.kmp.modelina.metamodel

import kotlin.jvm.JvmOverloads

/**
 * Common representation for the rendered output.
 *
 * Upstream: src/models/RenderOutput.ts (`ToRenderOutputArg`/`toRenderOutput` factory -> constructor, D20)
 */
public class RenderOutput @JvmOverloads constructor(
    public val result: String,
    public val renderedName: String,
    public val dependencies: List<String> = emptyList(),
)
