package com.asyncapi.kmp.modelina.generators.cplusplus

import com.asyncapi.kmp.modelina.constrain.Constraints
import com.asyncapi.kmp.modelina.constrain.TypeMapping
import com.asyncapi.kmp.modelina.generators.CommonGeneratorOptions
import com.asyncapi.kmp.modelina.generators.Indentation
import com.asyncapi.kmp.modelina.metamodel.ProcessorOptions
import com.asyncapi.kmp.modelina.util.ModelLogger
import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmStatic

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
) : CommonGeneratorOptions<CplusplusPreset, CplusplusDependencyManager> {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: CplusplusOptions) {
        public fun indentation(indentation: Indentation): Builder =
            apply { built = built.copy(indentation = indentation) }
        public fun presets(presets: List<CplusplusPreset>): Builder = apply { built = built.copy(presets = presets) }
        /** Appends [preset] to [CplusplusOptions.presets]. */
        public fun addPreset(preset: CplusplusPreset): Builder =
            apply { built = built.copy(presets = built.presets + preset) }
        public fun processorOptions(processorOptions: ProcessorOptions): Builder =
            apply { built = built.copy(processorOptions = processorOptions) }
        public fun dependencyManager(dependencyManager: (() -> CplusplusDependencyManager)?): Builder =
            apply { built = built.copy(dependencyManager = dependencyManager) }
        public fun logger(logger: ModelLogger): Builder = apply { built = built.copy(logger = logger) }
        public fun typeMapping(typeMapping: CplusplusTypeMapping): Builder =
            apply { built = built.copy(typeMapping = typeMapping) }
        public fun constraints(constraints: CplusplusConstraints): Builder =
            apply { built = built.copy(constraints = constraints) }
        public fun namespace(namespace: String): Builder = apply { built = built.copy(namespace = namespace) }
        public fun defaultPreset(defaultPreset: CplusplusPreset): Builder =
            apply { built = built.copy(defaultPreset = defaultPreset) }
        public fun build(): CplusplusOptions = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(CplusplusOptions())
    }
}
