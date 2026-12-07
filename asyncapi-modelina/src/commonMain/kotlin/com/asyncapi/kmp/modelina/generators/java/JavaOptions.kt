package com.asyncapi.kmp.modelina.generators.java

import com.asyncapi.kmp.modelina.constrain.Constraints
import com.asyncapi.kmp.modelina.constrain.TypeMapping
import com.asyncapi.kmp.modelina.generators.CommonGeneratorOptions
import com.asyncapi.kmp.modelina.generators.Indentation
import com.asyncapi.kmp.modelina.metamodel.ProcessorOptions
import com.asyncapi.kmp.modelina.util.ModelLogger
import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmStatic

// Upstream: src/generators/java/JavaGenerator.ts (`JavaOptions`, `JavaRenderCompleteModelOptions`,
// `JavaGenerator.defaultOptions`/`defaultCompleteModelOptions`). String unions -> enums (D20).

/** How arrays/tuples are typed. Upstream: `collectionType: 'List' | 'Array'`. */
public enum class JavaCollectionType { LIST, ARRAY }

/** How object models are rendered. Upstream: `modelType: 'class' | 'record'`. */
public enum class JavaModelType { CLASS, RECORD }

public typealias JavaTypeMapping = TypeMapping<JavaOptions, JavaDependencyManager>
public typealias JavaConstraints = Constraints<JavaOptions>

/**
 * Java generator options.
 *
 * @property useModelNameAsConstForDiscriminatorProperty a `String` discriminator property of a class is a constant
 * initialized with the model name
 * @property useOptionalForNullableProperties getters of optional properties without default return `Optional<T>`
 */
public data class JavaOptions @JvmOverloads constructor(
    override val indentation: Indentation = Indentation(),
    override val presets: List<JavaPreset> = emptyList(),
    override val processorOptions: ProcessorOptions = ProcessorOptions(),
    override val dependencyManager: (() -> JavaDependencyManager)? = null,
    override val logger: ModelLogger = ModelLogger.NONE,
    val collectionType: JavaCollectionType = JavaCollectionType.ARRAY,
    val modelType: JavaModelType = JavaModelType.CLASS,
    val useModelNameAsConstForDiscriminatorProperty: Boolean = false,
    val useOptionalForNullableProperties: Boolean = false,
    val typeMapping: JavaTypeMapping = JavaDefaultTypeMapping,
    val constraints: JavaConstraints = JavaDefaultConstraints,
    override val defaultPreset: JavaPreset = JavaDefaultPreset,
) : CommonGeneratorOptions<JavaPreset, JavaDependencyManager> {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: JavaOptions) {
        public fun indentation(indentation: Indentation): Builder =
            apply { built = built.copy(indentation = indentation) }
        public fun presets(presets: List<JavaPreset>): Builder = apply { built = built.copy(presets = presets) }
        /** Appends [preset] to [JavaOptions.presets]. */
        public fun addPreset(preset: JavaPreset): Builder =
            apply { built = built.copy(presets = built.presets + preset) }
        public fun processorOptions(processorOptions: ProcessorOptions): Builder =
            apply { built = built.copy(processorOptions = processorOptions) }
        public fun dependencyManager(dependencyManager: (() -> JavaDependencyManager)?): Builder =
            apply { built = built.copy(dependencyManager = dependencyManager) }
        public fun logger(logger: ModelLogger): Builder = apply { built = built.copy(logger = logger) }
        public fun collectionType(collectionType: JavaCollectionType): Builder =
            apply { built = built.copy(collectionType = collectionType) }
        public fun modelType(modelType: JavaModelType): Builder = apply { built = built.copy(modelType = modelType) }
        public fun useModelNameAsConstForDiscriminatorProperty(useModelNameAsConstForDiscriminatorProperty: Boolean): Builder =
            apply { built = built.copy(useModelNameAsConstForDiscriminatorProperty = useModelNameAsConstForDiscriminatorProperty) }
        public fun useOptionalForNullableProperties(useOptionalForNullableProperties: Boolean): Builder =
            apply { built = built.copy(useOptionalForNullableProperties = useOptionalForNullableProperties) }
        public fun typeMapping(typeMapping: JavaTypeMapping): Builder =
            apply { built = built.copy(typeMapping = typeMapping) }
        public fun constraints(constraints: JavaConstraints): Builder =
            apply { built = built.copy(constraints = constraints) }
        public fun defaultPreset(defaultPreset: JavaPreset): Builder =
            apply { built = built.copy(defaultPreset = defaultPreset) }
        public fun build(): JavaOptions = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(JavaOptions())
    }
}

/** Options of [JavaGenerator.generateCompleteModels]. Upstream: `JavaRenderCompleteModelOptions`. */
public data class JavaCompleteModelOptions @JvmOverloads constructor(
    val packageName: String = "Asyncapi.Models",
)
