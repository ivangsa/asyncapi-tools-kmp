package com.asyncapi.kmp.modelina.generators.csharp

import com.asyncapi.kmp.modelina.constrain.Constraints
import com.asyncapi.kmp.modelina.constrain.TypeMapping
import com.asyncapi.kmp.modelina.generators.CommonGeneratorOptions
import com.asyncapi.kmp.modelina.generators.Indentation
import com.asyncapi.kmp.modelina.metamodel.ProcessorOptions
import com.asyncapi.kmp.modelina.util.ModelLogger
import kotlin.jvm.JvmOverloads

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
) : CommonGeneratorOptions<CSharpPreset, CSharpDependencyManager>

/** Options of [CSharpGenerator.generateCompleteModels]. Upstream: `CSharpRenderCompleteModelOptions`. */
public data class CSharpCompleteModelOptions @JvmOverloads constructor(
    val namespace: String = "Asyncapi.Models",
)
