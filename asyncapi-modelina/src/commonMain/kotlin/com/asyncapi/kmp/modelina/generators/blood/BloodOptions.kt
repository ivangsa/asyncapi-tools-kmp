package com.asyncapi.kmp.modelina.generators.blood

import com.asyncapi.kmp.modelina.constrain.Constraints
import com.asyncapi.kmp.modelina.constrain.TypeMapping
import com.asyncapi.kmp.modelina.generators.CommonGeneratorOptions
import com.asyncapi.kmp.modelina.generators.Indentation
import com.asyncapi.kmp.modelina.metamodel.ProcessorOptions
import com.asyncapi.kmp.modelina.util.ModelLogger
import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmStatic

public typealias BloodTypeMapping = TypeMapping<BloodOptions, BloodDependencyManager>
public typealias BloodConstraints = Constraints<BloodOptions>

/** Which objects with named properties keep the keys that their schema does not name (B5). */
public enum class BloodAdditionalProperties {
    /** Those whose schema says `additionalProperties: true`, `additionalProperties: {..}` or `patternProperties`. */
    DECLARED,

    /** Also those whose schema says nothing: for JSON Schema that means `additionalProperties: true`. */
    ALL,

    /** None: the keys are skipped. */
    NONE,
}

/**
 * Blood generator options; indentation defaults to 4 spaces.
 *
 * @property description write descriptions, examples and defaults as `///` comments
 * @property additionalProperties which structs get an `additional_properties` map
 * @property denyUnknownFields refuse unknown keys where the schema says `additionalProperties: false`, instead of
 * skipping them
 */
public data class BloodOptions @JvmOverloads constructor(
    override val indentation: Indentation = Indentation(size = 4),
    override val presets: List<BloodPreset> = emptyList(),
    override val processorOptions: ProcessorOptions = ProcessorOptions(),
    override val dependencyManager: (() -> BloodDependencyManager)? = null,
    override val logger: ModelLogger = ModelLogger.NONE,
    val typeMapping: BloodTypeMapping = BloodDefaultTypeMapping,
    val constraints: BloodConstraints = BloodDefaultConstraints,
    override val defaultPreset: BloodPreset = BloodDefaultPreset,
    val description: Boolean = true,
    val additionalProperties: BloodAdditionalProperties = BloodAdditionalProperties.DECLARED,
    val denyUnknownFields: Boolean = false,
) : CommonGeneratorOptions<BloodPreset, BloodDependencyManager> {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: BloodOptions) {
        public fun indentation(indentation: Indentation): Builder =
            apply { built = built.copy(indentation = indentation) }
        public fun presets(presets: List<BloodPreset>): Builder = apply { built = built.copy(presets = presets) }
        /** Appends [preset] to [BloodOptions.presets]. */
        public fun addPreset(preset: BloodPreset): Builder =
            apply { built = built.copy(presets = built.presets + preset) }
        public fun processorOptions(processorOptions: ProcessorOptions): Builder =
            apply { built = built.copy(processorOptions = processorOptions) }
        public fun dependencyManager(dependencyManager: (() -> BloodDependencyManager)?): Builder =
            apply { built = built.copy(dependencyManager = dependencyManager) }
        public fun logger(logger: ModelLogger): Builder = apply { built = built.copy(logger = logger) }
        public fun typeMapping(typeMapping: BloodTypeMapping): Builder =
            apply { built = built.copy(typeMapping = typeMapping) }
        public fun constraints(constraints: BloodConstraints): Builder =
            apply { built = built.copy(constraints = constraints) }
        public fun defaultPreset(defaultPreset: BloodPreset): Builder =
            apply { built = built.copy(defaultPreset = defaultPreset) }
        public fun description(description: Boolean): Builder =
            apply { built = built.copy(description = description) }
        public fun additionalProperties(additionalProperties: BloodAdditionalProperties): Builder =
            apply { built = built.copy(additionalProperties = additionalProperties) }
        public fun denyUnknownFields(denyUnknownFields: Boolean): Builder =
            apply { built = built.copy(denyUnknownFields = denyUnknownFields) }
        public fun build(): BloodOptions = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(BloodOptions())
    }
}

/**
 * Options of [BloodGenerator.generateCompleteModels] and [BloodGenerator.generateToPackage].
 *
 * @property namespace the namespace of every model, e.g. `orders.events`
 */
public data class BloodCompleteModelOptions @JvmOverloads constructor(
    val namespace: String = "models",
) {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: BloodCompleteModelOptions) {
        public fun namespace(namespace: String): Builder = apply { built = built.copy(namespace = namespace) }
        public fun build(): BloodCompleteModelOptions = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(BloodCompleteModelOptions())
    }
}
