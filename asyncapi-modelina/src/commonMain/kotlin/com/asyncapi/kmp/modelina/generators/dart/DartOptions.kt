package com.asyncapi.kmp.modelina.generators.dart

import com.asyncapi.kmp.modelina.constrain.Constraints
import com.asyncapi.kmp.modelina.constrain.TypeMapping
import com.asyncapi.kmp.modelina.generators.CommonGeneratorOptions
import com.asyncapi.kmp.modelina.generators.Indentation
import com.asyncapi.kmp.modelina.metamodel.ProcessorOptions
import com.asyncapi.kmp.modelina.util.ModelLogger
import kotlin.jvm.JvmOverloads

// Upstream: src/generators/dart/DartGenerator.ts (`DartOptions`, `DartRenderCompleteModelOptions`,
// `DartGenerator.defaultOptions`). `collectionType?: 'List'` dropped: its only value is the default (arrays and
// tuples are always `List<...>`; the `T[]` branch is unreachable with typed options).

public typealias DartTypeMapping = TypeMapping<DartOptions, DartDependencyManager>
public typealias DartConstraints = Constraints<DartOptions>

/** Dart generator options; indentation defaults to 2 spaces. */
public data class DartOptions @JvmOverloads constructor(
    override val indentation: Indentation = Indentation(),
    override val presets: List<DartPreset> = emptyList(),
    override val processorOptions: ProcessorOptions = ProcessorOptions(),
    override val dependencyManager: (() -> DartDependencyManager)? = null,
    override val logger: ModelLogger = ModelLogger.NONE,
    val typeMapping: DartTypeMapping = DartDefaultTypeMapping,
    val constraints: DartConstraints = DartDefaultConstraints,
    override val defaultPreset: DartPreset = DartDefaultPreset,
) : CommonGeneratorOptions<DartPreset, DartDependencyManager>

/**
 * Options of [DartGenerator.generateCompleteModels]. Upstream: `DartRenderCompleteModelOptions`.
 *
 * @property packageName package the referenced models are imported from (`import 'package:<packageName>/<file>.dart';`);
 * must not be a reserved Dart keyword
 */
public data class DartCompleteModelOptions @JvmOverloads constructor(
    val packageName: String = "AsyncapiModels",
)
