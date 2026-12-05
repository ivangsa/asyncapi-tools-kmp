package com.asyncapi.kmp.modelina.metamodel

/**
 * Common representation for the output model: one generated model.
 *
 * Upstream: src/models/OutputModel.ts (`ToOutputModelArg`/`toOutputModel` factory -> constructor, D20)
 */
public class OutputModel(
    public val result: String,
    public val model: ConstrainedMetaModel,
    public val modelName: String,
    public val inputModel: InputMetaModel,
    public val dependencies: List<String>,
)
