package com.asyncapi.kmp.modelina.generators.scala

import com.asyncapi.kmp.modelina.constrain.Constraints
import com.asyncapi.kmp.modelina.constrain.TypeMapping
import com.asyncapi.kmp.modelina.generators.CommonGeneratorOptions
import com.asyncapi.kmp.modelina.generators.Indentation
import com.asyncapi.kmp.modelina.metamodel.ProcessorOptions
import com.asyncapi.kmp.modelina.util.ModelLogger
import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmStatic

// Upstream: src/generators/scala/ScalaGenerator.ts (`ScalaOptions`, `ScalaRenderCompleteModelOptions`,
// `ScalaGenerator.defaultOptions`). String unions -> enums (D20).

/** Collection type of arrays and tuples. Upstream: `collectionType: 'List' | 'Array'`. */
public enum class ScalaCollectionType { LIST, ARRAY }

public typealias ScalaTypeMapping = TypeMapping<ScalaOptions, ScalaDependencyManager>
public typealias ScalaConstraints = Constraints<ScalaOptions>

/** Scala generator options; indentation defaults to 2 spaces. */
public data class ScalaOptions @JvmOverloads constructor(
    override val indentation: Indentation = Indentation(),
    override val presets: List<ScalaPreset> = emptyList(),
    override val processorOptions: ProcessorOptions = ProcessorOptions(),
    override val dependencyManager: (() -> ScalaDependencyManager)? = null,
    override val logger: ModelLogger = ModelLogger.NONE,
    val collectionType: ScalaCollectionType = ScalaCollectionType.LIST,
    val typeMapping: ScalaTypeMapping = ScalaDefaultTypeMapping,
    val constraints: ScalaConstraints = ScalaDefaultConstraints,
    override val defaultPreset: ScalaPreset = ScalaDefaultPreset,
) : CommonGeneratorOptions<ScalaPreset, ScalaDependencyManager> {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: ScalaOptions) {
        public fun indentation(indentation: Indentation): Builder =
            apply { built = built.copy(indentation = indentation) }
        public fun presets(presets: List<ScalaPreset>): Builder = apply { built = built.copy(presets = presets) }
        /** Appends [preset] to [ScalaOptions.presets]. */
        public fun addPreset(preset: ScalaPreset): Builder =
            apply { built = built.copy(presets = built.presets + preset) }
        public fun processorOptions(processorOptions: ProcessorOptions): Builder =
            apply { built = built.copy(processorOptions = processorOptions) }
        public fun dependencyManager(dependencyManager: (() -> ScalaDependencyManager)?): Builder =
            apply { built = built.copy(dependencyManager = dependencyManager) }
        public fun logger(logger: ModelLogger): Builder = apply { built = built.copy(logger = logger) }
        public fun collectionType(collectionType: ScalaCollectionType): Builder =
            apply { built = built.copy(collectionType = collectionType) }
        public fun typeMapping(typeMapping: ScalaTypeMapping): Builder =
            apply { built = built.copy(typeMapping = typeMapping) }
        public fun constraints(constraints: ScalaConstraints): Builder =
            apply { built = built.copy(constraints = constraints) }
        public fun defaultPreset(defaultPreset: ScalaPreset): Builder =
            apply { built = built.copy(defaultPreset = defaultPreset) }
        public fun build(): ScalaOptions = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(ScalaOptions())
    }
}

/**
 * Options of [ScalaGenerator.generateCompleteModels]. Upstream: `ScalaRenderCompleteModelOptions`.
 *
 * @property packageName package of the generated files; reserved keywords are escaped with backticks
 */
public data class ScalaCompleteModelOptions @JvmOverloads constructor(
    val packageName: String = "Asyncapi.Models",
)
