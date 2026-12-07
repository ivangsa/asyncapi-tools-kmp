package com.asyncapi.kmp.modelina.generators.java

import com.asyncapi.kmp.modelina.constrain.Constraints
import com.asyncapi.kmp.modelina.constrain.TypeMapping
import com.asyncapi.kmp.modelina.generators.CommonGeneratorOptions
import com.asyncapi.kmp.modelina.generators.Indentation
import com.asyncapi.kmp.modelina.metamodel.ProcessorOptions
import com.asyncapi.kmp.modelina.util.ModelLogger
import kotlin.jvm.JvmOverloads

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
) : CommonGeneratorOptions<JavaPreset, JavaDependencyManager>

/** Options of [JavaGenerator.generateCompleteModels]. Upstream: `JavaRenderCompleteModelOptions`. */
public data class JavaCompleteModelOptions @JvmOverloads constructor(
    val packageName: String = "Asyncapi.Models",
)
