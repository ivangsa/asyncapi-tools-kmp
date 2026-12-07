package com.asyncapi.kmp.modelina.generators.kotlin

import com.asyncapi.kmp.modelina.constrain.Constraints
import com.asyncapi.kmp.modelina.constrain.TypeMapping
import com.asyncapi.kmp.modelina.generators.CommonGeneratorOptions
import com.asyncapi.kmp.modelina.generators.Indentation
import com.asyncapi.kmp.modelina.metamodel.ProcessorOptions
import com.asyncapi.kmp.modelina.util.ModelLogger
import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmStatic

// Upstream: src/generators/kotlin/KotlinGenerator.ts (`KotlinOptions`, `KotlinRenderCompleteModelOptions`,
// `KotlinGenerator.defaultOptions`). String unions -> enums (D20).

/** Collection type of arrays and tuples. Upstream: `collectionType: 'List' | 'Array'`. */
public enum class KotlinCollectionType { LIST, ARRAY }

public typealias KotlinTypeMapping = TypeMapping<KotlinOptions, KotlinDependencyManager>
public typealias KotlinConstraints = Constraints<KotlinOptions>

/** Kotlin generator options; indentation defaults to 4 spaces. */
public data class KotlinOptions @JvmOverloads constructor(
    override val indentation: Indentation = Indentation(size = 4),
    override val presets: List<KotlinPreset> = emptyList(),
    override val processorOptions: ProcessorOptions = ProcessorOptions(),
    override val dependencyManager: (() -> KotlinDependencyManager)? = null,
    override val logger: ModelLogger = ModelLogger.NONE,
    val collectionType: KotlinCollectionType = KotlinCollectionType.LIST,
    val typeMapping: KotlinTypeMapping = KotlinDefaultTypeMapping,
    val constraints: KotlinConstraints = KotlinDefaultConstraints,
    override val defaultPreset: KotlinPreset = KotlinDefaultPreset,
) : CommonGeneratorOptions<KotlinPreset, KotlinDependencyManager> {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: KotlinOptions) {
        public fun indentation(indentation: Indentation): Builder =
            apply { built = built.copy(indentation = indentation) }
        public fun presets(presets: List<KotlinPreset>): Builder = apply { built = built.copy(presets = presets) }
        /** Appends [preset] to [KotlinOptions.presets]. */
        public fun addPreset(preset: KotlinPreset): Builder =
            apply { built = built.copy(presets = built.presets + preset) }
        public fun processorOptions(processorOptions: ProcessorOptions): Builder =
            apply { built = built.copy(processorOptions = processorOptions) }
        public fun dependencyManager(dependencyManager: (() -> KotlinDependencyManager)?): Builder =
            apply { built = built.copy(dependencyManager = dependencyManager) }
        public fun logger(logger: ModelLogger): Builder = apply { built = built.copy(logger = logger) }
        public fun collectionType(collectionType: KotlinCollectionType): Builder =
            apply { built = built.copy(collectionType = collectionType) }
        public fun typeMapping(typeMapping: KotlinTypeMapping): Builder =
            apply { built = built.copy(typeMapping = typeMapping) }
        public fun constraints(constraints: KotlinConstraints): Builder =
            apply { built = built.copy(constraints = constraints) }
        public fun defaultPreset(defaultPreset: KotlinPreset): Builder =
            apply { built = built.copy(defaultPreset = defaultPreset) }
        public fun build(): KotlinOptions = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(KotlinOptions())
    }
}

/**
 * Options of [KotlinGenerator.generateCompleteModels]. Upstream: `KotlinRenderCompleteModelOptions`.
 *
 * @property packageName package of the generated files; reserved keywords are escaped with backticks
 */
public data class KotlinCompleteModelOptions @JvmOverloads constructor(
    val packageName: String = "Asyncapi.Models",
)
