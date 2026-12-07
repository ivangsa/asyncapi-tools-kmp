package com.asyncapi.kmp.modelina.generators.php

import com.asyncapi.kmp.modelina.constrain.Constraints
import com.asyncapi.kmp.modelina.constrain.TypeMapping
import com.asyncapi.kmp.modelina.generators.CommonGeneratorOptions
import com.asyncapi.kmp.modelina.generators.Indentation
import com.asyncapi.kmp.modelina.metamodel.ProcessorOptions
import com.asyncapi.kmp.modelina.util.ModelLogger
import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmStatic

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
) : CommonGeneratorOptions<PhpPreset, PhpDependencyManager> {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: PhpOptions) {
        public fun indentation(indentation: Indentation): Builder =
            apply { built = built.copy(indentation = indentation) }
        public fun presets(presets: List<PhpPreset>): Builder = apply { built = built.copy(presets = presets) }
        /** Appends [preset] to [PhpOptions.presets]. */
        public fun addPreset(preset: PhpPreset): Builder =
            apply { built = built.copy(presets = built.presets + preset) }
        public fun processorOptions(processorOptions: ProcessorOptions): Builder =
            apply { built = built.copy(processorOptions = processorOptions) }
        public fun dependencyManager(dependencyManager: (() -> PhpDependencyManager)?): Builder =
            apply { built = built.copy(dependencyManager = dependencyManager) }
        public fun logger(logger: ModelLogger): Builder = apply { built = built.copy(logger = logger) }
        public fun typeMapping(typeMapping: PhpTypeMapping): Builder =
            apply { built = built.copy(typeMapping = typeMapping) }
        public fun constraints(constraints: PhpConstraints): Builder =
            apply { built = built.copy(constraints = constraints) }
        public fun defaultPreset(defaultPreset: PhpPreset): Builder =
            apply { built = built.copy(defaultPreset = defaultPreset) }
        public fun build(): PhpOptions = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(PhpOptions())
    }
}

/**
 * Options of [PhpGenerator.generateCompleteModels]. Upstream: `PhpRenderCompleteModelOptions`.
 *
 * @property namespace namespace of the generated files; must not be a reserved PHP keyword
 * @property declareStrictTypes whether files start with `declare(strict_types=1);`
 */
public data class PhpCompleteModelOptions @JvmOverloads constructor(
    val namespace: String = "Asyncapi",
    val declareStrictTypes: Boolean = true,
) {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: PhpCompleteModelOptions) {
        public fun namespace(namespace: String): Builder = apply { built = built.copy(namespace = namespace) }
        public fun declareStrictTypes(declareStrictTypes: Boolean): Builder =
            apply { built = built.copy(declareStrictTypes = declareStrictTypes) }
        public fun build(): PhpCompleteModelOptions = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(PhpCompleteModelOptions())
    }
}
