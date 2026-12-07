package com.asyncapi.kmp.modelina.generators.python

import com.asyncapi.kmp.modelina.constrain.Constraints
import com.asyncapi.kmp.modelina.constrain.TypeMapping
import com.asyncapi.kmp.modelina.generators.CommonGeneratorOptions
import com.asyncapi.kmp.modelina.generators.Indentation
import com.asyncapi.kmp.modelina.metamodel.ProcessorOptions
import com.asyncapi.kmp.modelina.util.ModelLogger
import kotlin.jvm.JvmOverloads

// Upstream: src/generators/python/PythonGenerator.ts (`PythonOptions`, `PythonRenderCompleteModelOptions`,
// `PythonGenerator.defaultOptions`). Deprecated, never read `importsStyle` dropped (D20).

public typealias PythonTypeMapping = TypeMapping<PythonOptions, PythonDependencyManager>
public typealias PythonConstraints = Constraints<PythonOptions>

/** Python generator options; indentation defaults to 2 spaces. */
public data class PythonOptions @JvmOverloads constructor(
    override val indentation: Indentation = Indentation(),
    override val presets: List<PythonPreset> = emptyList(),
    override val processorOptions: ProcessorOptions = ProcessorOptions(),
    override val dependencyManager: (() -> PythonDependencyManager)? = null,
    override val logger: ModelLogger = ModelLogger.NONE,
    val typeMapping: PythonTypeMapping = PythonDefaultTypeMapping,
    val constraints: PythonConstraints = PythonDefaultConstraints,
    override val defaultPreset: PythonPreset = PythonDefaultPreset,
) : CommonGeneratorOptions<PythonPreset, PythonDependencyManager>

/**
 * Options of [PythonGenerator.generateCompleteModels]. Upstream: `PythonRenderCompleteModelOptions`.
 *
 * @property packageName package the models are imported from (`from <packageName>.<module> import <Model>`)
 */
public data class PythonCompleteModelOptions @JvmOverloads constructor(
    val packageName: String = "asyncapimodels",
)
