package com.asyncapi.kmp.modelina.generators.csharp

import com.asyncapi.kmp.modelina.constrain.Constraints
import com.asyncapi.kmp.modelina.constrain.TypeMapping
import com.asyncapi.kmp.modelina.generators.CommonGeneratorOptions
import com.asyncapi.kmp.modelina.generators.Indentation
import com.asyncapi.kmp.modelina.metamodel.ProcessorOptions
import com.asyncapi.kmp.modelina.util.ModelLogger
import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmStatic

// Upstream: src/generators/csharp/CSharpGenerator.ts (`CSharpOptions`, `CSharpRenderCompleteModelOptions`,
// `CSharpGenerator.defaultOptions`). String unions -> enums (D20). `enforceRequired` is read only from the Newtonsoft
// preset's own options upstream (the generator option is never read): it is a Newtonsoft preset option here.

/** Type of array properties. Upstream: `collectionType: 'Array' | 'List'`. */
public enum class CSharpCollectionType {
    /** `T[]` */
    ARRAY,

    /** `IEnumerable<T>` */
    LIST,
}

/** How object models are rendered. Upstream: `modelType: 'class' | 'record'`. */
public enum class CSharpModelType { CLASS, RECORD }

public typealias CSharpTypeMapping = TypeMapping<CSharpOptions, CSharpDependencyManager>
public typealias CSharpConstraints = Constraints<CSharpOptions>

/**
 * C# generator options.
 *
 * @property autoImplementedProperties classes use auto-implemented properties (`{ get; set; }`) instead of private
 * fields with accessors
 * @property handleNullable required reference-type properties of classes get the null-forgiving initializer
 * `= null!`
 */
public data class CSharpOptions @JvmOverloads constructor(
    override val indentation: Indentation = Indentation(),
    override val presets: List<CSharpPreset> = emptyList(),
    override val processorOptions: ProcessorOptions = ProcessorOptions(),
    override val dependencyManager: (() -> CSharpDependencyManager)? = null,
    override val logger: ModelLogger = ModelLogger.NONE,
    val collectionType: CSharpCollectionType = CSharpCollectionType.ARRAY,
    val modelType: CSharpModelType = CSharpModelType.CLASS,
    val autoImplementedProperties: Boolean = false,
    val handleNullable: Boolean = false,
    val typeMapping: CSharpTypeMapping = CSharpDefaultTypeMapping,
    val constraints: CSharpConstraints = CSharpDefaultConstraints,
    override val defaultPreset: CSharpPreset = CSharpDefaultPreset,
) : CommonGeneratorOptions<CSharpPreset, CSharpDependencyManager> {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: CSharpOptions) {
        public fun indentation(indentation: Indentation): Builder =
            apply { built = built.copy(indentation = indentation) }
        public fun presets(presets: List<CSharpPreset>): Builder = apply { built = built.copy(presets = presets) }
        /** Appends [preset] to [CSharpOptions.presets]. */
        public fun addPreset(preset: CSharpPreset): Builder =
            apply { built = built.copy(presets = built.presets + preset) }
        public fun processorOptions(processorOptions: ProcessorOptions): Builder =
            apply { built = built.copy(processorOptions = processorOptions) }
        public fun dependencyManager(dependencyManager: (() -> CSharpDependencyManager)?): Builder =
            apply { built = built.copy(dependencyManager = dependencyManager) }
        public fun logger(logger: ModelLogger): Builder = apply { built = built.copy(logger = logger) }
        public fun collectionType(collectionType: CSharpCollectionType): Builder =
            apply { built = built.copy(collectionType = collectionType) }
        public fun modelType(modelType: CSharpModelType): Builder = apply { built = built.copy(modelType = modelType) }
        public fun autoImplementedProperties(autoImplementedProperties: Boolean): Builder =
            apply { built = built.copy(autoImplementedProperties = autoImplementedProperties) }
        public fun handleNullable(handleNullable: Boolean): Builder =
            apply { built = built.copy(handleNullable = handleNullable) }
        public fun typeMapping(typeMapping: CSharpTypeMapping): Builder =
            apply { built = built.copy(typeMapping = typeMapping) }
        public fun constraints(constraints: CSharpConstraints): Builder =
            apply { built = built.copy(constraints = constraints) }
        public fun defaultPreset(defaultPreset: CSharpPreset): Builder =
            apply { built = built.copy(defaultPreset = defaultPreset) }
        public fun build(): CSharpOptions = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(CSharpOptions())
    }
}

/** Options of [CSharpGenerator.generateCompleteModels]. Upstream: `CSharpRenderCompleteModelOptions`. */
public data class CSharpCompleteModelOptions @JvmOverloads constructor(
    val namespace: String = "Asyncapi.Models",
)
