package com.asyncapi.kmp.modelina.generators.go

import com.asyncapi.kmp.modelina.constrain.Constraints
import com.asyncapi.kmp.modelina.constrain.TypeMapping
import com.asyncapi.kmp.modelina.generators.CommonGeneratorOptions
import com.asyncapi.kmp.modelina.generators.Indentation
import com.asyncapi.kmp.modelina.metamodel.ProcessorOptions
import com.asyncapi.kmp.modelina.util.ModelLogger
import kotlin.jvm.JvmOverloads

// Upstream: src/generators/go/GoGenerator.ts (`GoOptions`, `GoRenderCompleteModelOptions`,
// `GoGenerator.defaultOptions`, `defaultCompleteModelOptions`).

public typealias GoTypeMapping = TypeMapping<GoOptions, GoDependencyManager>
public typealias GoConstraints = Constraints<GoOptions>

/**
 * Go generator options; indentation defaults to 2 spaces.
 *
 * @property unionAnyModelName field name of an `interface{}` member in a union struct
 * @property unionDictModelName field name of a map member in a union struct
 * @property unionArrModelName field name of a slice member in a union struct
 */
public data class GoOptions @JvmOverloads constructor(
    override val indentation: Indentation = Indentation(),
    override val presets: List<GoPreset> = emptyList(),
    override val processorOptions: ProcessorOptions = ProcessorOptions(),
    override val dependencyManager: (() -> GoDependencyManager)? = null,
    override val logger: ModelLogger = ModelLogger.NONE,
    val typeMapping: GoTypeMapping = GoDefaultTypeMapping,
    val constraints: GoConstraints = GoDefaultConstraints,
    val unionAnyModelName: String = "ModelinaAnyType",
    val unionDictModelName: String = "ModelinaDictType",
    val unionArrModelName: String = "ModelinaArrType",
    override val defaultPreset: GoPreset = GoDefaultPreset,
) : CommonGeneratorOptions<GoPreset, GoDependencyManager>

/**
 * Options of [GoGenerator.generateCompleteModels]. Upstream: `GoRenderCompleteModelOptions`.
 *
 * @property packageName package of the generated files (rendered as is)
 */
public data class GoCompleteModelOptions @JvmOverloads constructor(
    val packageName: String = "AsyncapiModels",
)
