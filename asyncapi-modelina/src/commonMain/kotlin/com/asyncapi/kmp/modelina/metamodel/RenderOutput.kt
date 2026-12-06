package com.asyncapi.kmp.modelina.metamodel

/**
 * Common representation for the rendered output.
 *
 * Upstream: src/models/RenderOutput.ts (`ToRenderOutputArg`/`toRenderOutput` factory -> constructor, D20)
 */
public class RenderOutput(
    public val result: String,
    public val renderedName: String,
    public val dependencies: List<String> = emptyList(),
)
