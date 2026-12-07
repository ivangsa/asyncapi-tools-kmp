package com.asyncapi.kmp.modelina.generators.kotlin

import com.asyncapi.kmp.modelina.constrain.Constraints
import com.asyncapi.kmp.modelina.constrain.TypeMapping
import com.asyncapi.kmp.modelina.generators.CommonGeneratorOptions
import com.asyncapi.kmp.modelina.generators.Indentation
import com.asyncapi.kmp.modelina.metamodel.ProcessorOptions
import com.asyncapi.kmp.modelina.util.ModelLogger
import kotlin.jvm.JvmOverloads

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
) : CommonGeneratorOptions<KotlinPreset, KotlinDependencyManager>

/**
 * Options of [KotlinGenerator.generateCompleteModels]. Upstream: `KotlinRenderCompleteModelOptions`.
 *
 * @property packageName package of the generated files; reserved keywords are escaped with backticks
 */
public data class KotlinCompleteModelOptions @JvmOverloads constructor(
    val packageName: String = "Asyncapi.Models",
)
