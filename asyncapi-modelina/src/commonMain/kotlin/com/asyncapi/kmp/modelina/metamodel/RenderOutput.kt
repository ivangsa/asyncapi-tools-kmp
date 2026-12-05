package com.asyncapi.kmp.modelina.metamodel

public data class ToRenderOutputArg(
    val result: String,
    val renderedName: String,
    val dependencies: List<String>? = null,
)

/** Common representation for the rendered output. */
public class RenderOutput(
    public val result: String,
    public val renderedName: String,
    public val dependencies: List<String> = emptyList(),
) {
    public companion object {
        public fun toRenderOutput(args: ToRenderOutputArg): RenderOutput =
            RenderOutput(args.result, args.renderedName, args.dependencies ?: emptyList())
    }
}
