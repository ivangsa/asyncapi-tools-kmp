package com.asyncapi.kmp.modelina.generators.php

import com.asyncapi.kmp.modelina.constrain.Constraints
import com.asyncapi.kmp.modelina.constrain.TypeMapping
import com.asyncapi.kmp.modelina.generators.CommonGeneratorOptions
import com.asyncapi.kmp.modelina.generators.Indentation
import com.asyncapi.kmp.modelina.metamodel.ProcessorOptions
import com.asyncapi.kmp.modelina.util.ModelLogger
import kotlin.jvm.JvmOverloads

// Upstream: src/generators/php/PhpGenerator.ts (`PhpOptions`, `PhpRenderCompleteModelOptions`,
// `PhpGenerator.defaultOptions`).

public typealias PhpTypeMapping = TypeMapping<PhpOptions, PhpDependencyManager>
public typealias PhpConstraints = Constraints<PhpOptions>

/** PHP generator options; indentation defaults to 2 spaces. */
public data class PhpOptions @JvmOverloads constructor(
    override val indentation: Indentation = Indentation(),
    override val presets: List<PhpPreset> = emptyList(),
    override val processorOptions: ProcessorOptions = ProcessorOptions(),
    override val dependencyManager: (() -> PhpDependencyManager)? = null,
    override val logger: ModelLogger = ModelLogger.NONE,
    val typeMapping: PhpTypeMapping = PhpDefaultTypeMapping,
    val constraints: PhpConstraints = PhpDefaultConstraints,
    override val defaultPreset: PhpPreset = PhpDefaultPreset,
) : CommonGeneratorOptions<PhpPreset, PhpDependencyManager>

/**
 * Options of [PhpGenerator.generateCompleteModels]. Upstream: `PhpRenderCompleteModelOptions`.
 *
 * @property namespace namespace of the generated files; must not be a reserved PHP keyword
 * @property declareStrictTypes whether files start with `declare(strict_types=1);`
 */
public data class PhpCompleteModelOptions @JvmOverloads constructor(
    val namespace: String = "Asyncapi",
    val declareStrictTypes: Boolean = true,
)
