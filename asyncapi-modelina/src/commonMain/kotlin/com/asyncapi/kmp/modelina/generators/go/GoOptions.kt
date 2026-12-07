package com.asyncapi.kmp.modelina.generators.go

import com.asyncapi.kmp.modelina.constrain.Constraints
import com.asyncapi.kmp.modelina.constrain.TypeMapping
import com.asyncapi.kmp.modelina.generators.CommonGeneratorOptions
import com.asyncapi.kmp.modelina.generators.Indentation
import com.asyncapi.kmp.modelina.metamodel.ProcessorOptions
import com.asyncapi.kmp.modelina.util.ModelLogger
import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmStatic

// Upstream: src/generators/go/GoGenerator.ts (`GoOptions`, `GoRenderCompleteModelOptions`,
// `GoGenerator.defaultOptions`, `defaultCompleteModelOptions`).

public typealias GoTypeMapping = TypeMapping<GoOptions, GoDependencyManager>
public typealias GoConstraints = Constraints<GoOptions>

/**
 * Go generator options; indentation defaults to 2 spaces.
 *
 * @property unionAnyModelName field name of an `interface{}` member in a union struct
 * @property unionDictModelName field name of a map member in a union struct
 * @property unionArrModelName field name of a slice member in a union struct
 */
public data class GoOptions @JvmOverloads constructor(
    override val indentation: Indentation = Indentation(),
    override val presets: List<GoPreset> = emptyList(),
    override val processorOptions: ProcessorOptions = ProcessorOptions(),
    override val dependencyManager: (() -> GoDependencyManager)? = null,
    override val logger: ModelLogger = ModelLogger.NONE,
    val typeMapping: GoTypeMapping = GoDefaultTypeMapping,
    val constraints: GoConstraints = GoDefaultConstraints,
    val unionAnyModelName: String = "ModelinaAnyType",
    val unionDictModelName: String = "ModelinaDictType",
    val unionArrModelName: String = "ModelinaArrType",
    override val defaultPreset: GoPreset = GoDefaultPreset,
) : CommonGeneratorOptions<GoPreset, GoDependencyManager> {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: GoOptions) {
        public fun indentation(indentation: Indentation): Builder =
            apply { built = built.copy(indentation = indentation) }
        public fun presets(presets: List<GoPreset>): Builder = apply { built = built.copy(presets = presets) }
        /** Appends [preset] to [GoOptions.presets]. */
        public fun addPreset(preset: GoPreset): Builder = apply { built = built.copy(presets = built.presets + preset) }
        public fun processorOptions(processorOptions: ProcessorOptions): Builder =
            apply { built = built.copy(processorOptions = processorOptions) }
        public fun dependencyManager(dependencyManager: (() -> GoDependencyManager)?): Builder =
            apply { built = built.copy(dependencyManager = dependencyManager) }
        public fun logger(logger: ModelLogger): Builder = apply { built = built.copy(logger = logger) }
        public fun typeMapping(typeMapping: GoTypeMapping): Builder =
            apply { built = built.copy(typeMapping = typeMapping) }
        public fun constraints(constraints: GoConstraints): Builder =
            apply { built = built.copy(constraints = constraints) }
        public fun unionAnyModelName(unionAnyModelName: String): Builder =
            apply { built = built.copy(unionAnyModelName = unionAnyModelName) }
        public fun unionDictModelName(unionDictModelName: String): Builder =
            apply { built = built.copy(unionDictModelName = unionDictModelName) }
        public fun unionArrModelName(unionArrModelName: String): Builder =
            apply { built = built.copy(unionArrModelName = unionArrModelName) }
        public fun defaultPreset(defaultPreset: GoPreset): Builder =
            apply { built = built.copy(defaultPreset = defaultPreset) }
        public fun build(): GoOptions = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(GoOptions())
    }
}

/**
 * Options of [GoGenerator.generateCompleteModels]. Upstream: `GoRenderCompleteModelOptions`.
 *
 * @property packageName package of the generated files (rendered as is)
 */
public data class GoCompleteModelOptions @JvmOverloads constructor(
    val packageName: String = "AsyncapiModels",
)
