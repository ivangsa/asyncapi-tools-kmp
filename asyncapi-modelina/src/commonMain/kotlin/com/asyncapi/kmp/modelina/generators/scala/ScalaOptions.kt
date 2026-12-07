package com.asyncapi.kmp.modelina.generators.scala

import com.asyncapi.kmp.modelina.constrain.Constraints
import com.asyncapi.kmp.modelina.constrain.TypeMapping
import com.asyncapi.kmp.modelina.generators.CommonGeneratorOptions
import com.asyncapi.kmp.modelina.generators.Indentation
import com.asyncapi.kmp.modelina.metamodel.ProcessorOptions
import com.asyncapi.kmp.modelina.util.ModelLogger
import kotlin.jvm.JvmOverloads

// Upstream: src/generators/scala/ScalaGenerator.ts (`ScalaOptions`, `ScalaRenderCompleteModelOptions`,
// `ScalaGenerator.defaultOptions`). String unions -> enums (D20).

/** Collection type of arrays and tuples. Upstream: `collectionType: 'List' | 'Array'`. */
public enum class ScalaCollectionType { LIST, ARRAY }

public typealias ScalaTypeMapping = TypeMapping<ScalaOptions, ScalaDependencyManager>
public typealias ScalaConstraints = Constraints<ScalaOptions>

/** Scala generator options; indentation defaults to 2 spaces. */
public data class ScalaOptions @JvmOverloads constructor(
    override val indentation: Indentation = Indentation(),
    override val presets: List<ScalaPreset> = emptyList(),
    override val processorOptions: ProcessorOptions = ProcessorOptions(),
    override val dependencyManager: (() -> ScalaDependencyManager)? = null,
    override val logger: ModelLogger = ModelLogger.NONE,
    val collectionType: ScalaCollectionType = ScalaCollectionType.LIST,
    val typeMapping: ScalaTypeMapping = ScalaDefaultTypeMapping,
    val constraints: ScalaConstraints = ScalaDefaultConstraints,
    override val defaultPreset: ScalaPreset = ScalaDefaultPreset,
) : CommonGeneratorOptions<ScalaPreset, ScalaDependencyManager>

/**
 * Options of [ScalaGenerator.generateCompleteModels]. Upstream: `ScalaRenderCompleteModelOptions`.
 *
 * @property packageName package of the generated files; reserved keywords are escaped with backticks
 */
public data class ScalaCompleteModelOptions @JvmOverloads constructor(
    val packageName: String = "Asyncapi.Models",
)
