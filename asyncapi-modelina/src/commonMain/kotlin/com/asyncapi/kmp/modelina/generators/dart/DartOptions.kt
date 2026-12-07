package com.asyncapi.kmp.modelina.generators.dart

import com.asyncapi.kmp.modelina.constrain.Constraints
import com.asyncapi.kmp.modelina.constrain.TypeMapping
import com.asyncapi.kmp.modelina.generators.CommonGeneratorOptions
import com.asyncapi.kmp.modelina.generators.Indentation
import com.asyncapi.kmp.modelina.metamodel.ProcessorOptions
import com.asyncapi.kmp.modelina.util.ModelLogger
import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmStatic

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
) : CommonGeneratorOptions<DartPreset, DartDependencyManager> {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: DartOptions) {
        public fun indentation(indentation: Indentation): Builder =
            apply { built = built.copy(indentation = indentation) }
        public fun presets(presets: List<DartPreset>): Builder = apply { built = built.copy(presets = presets) }
        /** Appends [preset] to [DartOptions.presets]. */
        public fun addPreset(preset: DartPreset): Builder =
            apply { built = built.copy(presets = built.presets + preset) }
        public fun processorOptions(processorOptions: ProcessorOptions): Builder =
            apply { built = built.copy(processorOptions = processorOptions) }
        public fun dependencyManager(dependencyManager: (() -> DartDependencyManager)?): Builder =
            apply { built = built.copy(dependencyManager = dependencyManager) }
        public fun logger(logger: ModelLogger): Builder = apply { built = built.copy(logger = logger) }
        public fun typeMapping(typeMapping: DartTypeMapping): Builder =
            apply { built = built.copy(typeMapping = typeMapping) }
        public fun constraints(constraints: DartConstraints): Builder =
            apply { built = built.copy(constraints = constraints) }
        public fun defaultPreset(defaultPreset: DartPreset): Builder =
            apply { built = built.copy(defaultPreset = defaultPreset) }
        public fun build(): DartOptions = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(DartOptions())
    }
}

/**
 * Options of [DartGenerator.generateCompleteModels]. Upstream: `DartRenderCompleteModelOptions`.
 *
 * @property packageName package the referenced models are imported from (`import 'package:<packageName>/<file>.dart';`);
 * must not be a reserved Dart keyword
 */
public data class DartCompleteModelOptions @JvmOverloads constructor(
    val packageName: String = "AsyncapiModels",
)
