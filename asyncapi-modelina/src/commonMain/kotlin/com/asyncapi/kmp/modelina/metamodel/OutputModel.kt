package com.asyncapi.kmp.modelina.metamodel

/**
 * Common representation for the output model: one generated model.
 *
 * Upstream: src/models/OutputModel.ts (`ToOutputModelArg`/`toOutputModel` factory -> constructor, D20)
 */
class OutputModel(
    val result: String,
    val model: ConstrainedMetaModel,
    val modelName: String,
    val inputModel: InputMetaModel,
    val dependencies: List<String>,
)
