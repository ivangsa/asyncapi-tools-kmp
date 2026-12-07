package com.asyncapi.kmp.modelina.generators.python

import com.asyncapi.kmp.modelina.constrain.Constraints
import com.asyncapi.kmp.modelina.constrain.TypeMapping
import com.asyncapi.kmp.modelina.generators.CommonGeneratorOptions
import com.asyncapi.kmp.modelina.generators.Indentation
import com.asyncapi.kmp.modelina.metamodel.ProcessorOptions
import com.asyncapi.kmp.modelina.util.ModelLogger
import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmStatic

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
) : CommonGeneratorOptions<PythonPreset, PythonDependencyManager> {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: PythonOptions) {
        public fun indentation(indentation: Indentation): Builder =
            apply { built = built.copy(indentation = indentation) }
        public fun presets(presets: List<PythonPreset>): Builder = apply { built = built.copy(presets = presets) }
        /** Appends [preset] to [PythonOptions.presets]. */
        public fun addPreset(preset: PythonPreset): Builder =
            apply { built = built.copy(presets = built.presets + preset) }
        public fun processorOptions(processorOptions: ProcessorOptions): Builder =
            apply { built = built.copy(processorOptions = processorOptions) }
        public fun dependencyManager(dependencyManager: (() -> PythonDependencyManager)?): Builder =
            apply { built = built.copy(dependencyManager = dependencyManager) }
        public fun logger(logger: ModelLogger): Builder = apply { built = built.copy(logger = logger) }
        public fun typeMapping(typeMapping: PythonTypeMapping): Builder =
            apply { built = built.copy(typeMapping = typeMapping) }
        public fun constraints(constraints: PythonConstraints): Builder =
            apply { built = built.copy(constraints = constraints) }
        public fun defaultPreset(defaultPreset: PythonPreset): Builder =
            apply { built = built.copy(defaultPreset = defaultPreset) }
        public fun build(): PythonOptions = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(PythonOptions())
    }
}

/**
 * Options of [PythonGenerator.generateCompleteModels]. Upstream: `PythonRenderCompleteModelOptions`.
 *
 * @property packageName package the models are imported from (`from <packageName>.<module> import <Model>`)
 */
public data class PythonCompleteModelOptions @JvmOverloads constructor(
    val packageName: String = "asyncapimodels",
)
