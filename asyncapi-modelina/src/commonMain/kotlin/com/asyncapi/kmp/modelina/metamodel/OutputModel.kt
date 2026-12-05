package com.asyncapi.kmp.modelina.metamodel

// Port of `models/OutputModel.ts`.

class ToOutputModelArg(
    val result: String,
    val model: ConstrainedMetaModel,
    val modelName: String,
    val inputModel: InputMetaModel,
    val dependencies: List<String>,
)

/**
 * Common representation for the output model.
 */
open class OutputModel(
    val result: String,
    val model: ConstrainedMetaModel,
    val modelName: String,
    val inputModel: InputMetaModel,
    val dependencies: List<String>,
) {
    companion object {
        // upstream `new this(...)` builds the calling subclass; a Kotlin companion always builds OutputModel.
        fun toOutputModel(args: ToOutputModelArg): OutputModel =
            OutputModel(args.result, args.model, args.modelName, args.inputModel, args.dependencies)

        fun toOutputModel(args: List<ToOutputModelArg>): List<OutputModel> =
            args.map { arg -> OutputModel(arg.result, arg.model, arg.modelName, arg.inputModel, arg.dependencies) }
    }
}
