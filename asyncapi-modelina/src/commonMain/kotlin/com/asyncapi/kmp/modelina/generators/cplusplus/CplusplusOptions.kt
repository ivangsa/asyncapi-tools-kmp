package com.asyncapi.kmp.modelina.generators.cplusplus

import com.asyncapi.kmp.modelina.constrain.Constraints
import com.asyncapi.kmp.modelina.constrain.TypeMapping
import com.asyncapi.kmp.modelina.generators.CommonGeneratorOptions
import com.asyncapi.kmp.modelina.generators.Indentation
import com.asyncapi.kmp.modelina.metamodel.ProcessorOptions
import com.asyncapi.kmp.modelina.util.ModelLogger
import kotlin.jvm.JvmOverloads

// Upstream: src/generators/cplusplus/CplusplusGenerator.ts (`CplusplusOptions`, `CplusplusGenerator.defaultOptions`).

public typealias CplusplusTypeMapping = TypeMapping<CplusplusOptions, CplusplusDependencyManager>
public typealias CplusplusConstraints = Constraints<CplusplusOptions>

/**
 * C++ generator options; indentation defaults to 2 spaces.
 *
 * @property namespace namespace of the complete models and prefix of model types (`<namespace>::<model>`); must not
 * be a reserved C++ keyword
 */
public data class CplusplusOptions @JvmOverloads constructor(
    override val indentation: Indentation = Indentation(),
    override val presets: List<CplusplusPreset> = emptyList(),
    override val processorOptions: ProcessorOptions = ProcessorOptions(),
    override val dependencyManager: (() -> CplusplusDependencyManager)? = null,
    override val logger: ModelLogger = ModelLogger.NONE,
    val typeMapping: CplusplusTypeMapping = CplusplusDefaultTypeMapping,
    val constraints: CplusplusConstraints = CplusplusDefaultConstraints,
    val namespace: String = "AsyncapiModels",
    override val defaultPreset: CplusplusPreset = CplusplusDefaultPreset,
) : CommonGeneratorOptions<CplusplusPreset, CplusplusDependencyManager>
