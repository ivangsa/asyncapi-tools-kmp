package com.asyncapi.kmp.modelina.generators.typescript

import com.asyncapi.kmp.modelina.constrain.Constraints
import com.asyncapi.kmp.modelina.constrain.TypeMapping
import com.asyncapi.kmp.modelina.generators.CommonGeneratorOptions
import com.asyncapi.kmp.modelina.generators.Indentation
import com.asyncapi.kmp.modelina.metamodel.ProcessorOptions
import com.asyncapi.kmp.modelina.util.ModelLogger
import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmStatic

// Upstream: src/generators/typescript/TypeScriptGenerator.ts (`TypeScriptOptions`, `TypeScriptRenderCompleteModelOptions`,
// `TypeScriptGenerator.defaultOptions`). String unions -> enums (D20). Unused `renderTypes` option dropped.

/** How object models are rendered. Upstream: `modelType: 'class' | 'interface'`. */
public enum class TsModelType { CLASS, INTERFACE }

/** How enum models are rendered. Upstream: `enumType: 'enum' | 'union'`. */
public enum class TsEnumType { ENUM, UNION }

/** How dictionaries are typed. Upstream: `mapType: 'indexedObject' | 'map' | 'record'`. */
public enum class TsMapType { INDEXED_OBJECT, MAP, RECORD }

/** Module system of rendered imports/exports. Upstream: `TypeScriptModuleSystemType`. */
public enum class TsModuleSystem { ESM, CJS }

/** Export style of complete models. Upstream: `TypeScriptExportType`. */
public enum class TsExportType { NAMED, DEFAULT }

public typealias TypeScriptTypeMapping = TypeMapping<TypeScriptOptions, TypeScriptDependencyManager>
public typealias TypeScriptConstraints = Constraints<TypeScriptOptions>

/**
 * TypeScript generator options.
 *
 * @property useJavascriptReservedKeywords also avoid JS reserved keywords, so the output can be transpiled to JS
 * @property rawPropertyNames interfaces use the raw (quoted) property names instead of constrained ones
 */
public data class TypeScriptOptions @JvmOverloads constructor(
    override val indentation: Indentation = Indentation(),
    override val presets: List<TypeScriptPreset> = emptyList(),
    override val processorOptions: ProcessorOptions = ProcessorOptions(),
    override val dependencyManager: (() -> TypeScriptDependencyManager)? = null,
    override val logger: ModelLogger = ModelLogger.NONE,
    val modelType: TsModelType = TsModelType.CLASS,
    val enumType: TsEnumType = TsEnumType.ENUM,
    val mapType: TsMapType = TsMapType.MAP,
    val moduleSystem: TsModuleSystem = TsModuleSystem.ESM,
    val useJavascriptReservedKeywords: Boolean = true,
    val rawPropertyNames: Boolean = false,
    val typeMapping: TypeScriptTypeMapping = TypeScriptDefaultTypeMapping,
    val constraints: TypeScriptConstraints = TypeScriptDefaultConstraints,
    override val defaultPreset: TypeScriptPreset = TypeScriptDefaultPreset,
) : CommonGeneratorOptions<TypeScriptPreset, TypeScriptDependencyManager> {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: TypeScriptOptions) {
        public fun indentation(indentation: Indentation): Builder =
            apply { built = built.copy(indentation = indentation) }
        public fun presets(presets: List<TypeScriptPreset>): Builder = apply { built = built.copy(presets = presets) }
        /** Appends [preset] to [TypeScriptOptions.presets]. */
        public fun addPreset(preset: TypeScriptPreset): Builder =
            apply { built = built.copy(presets = built.presets + preset) }
        public fun processorOptions(processorOptions: ProcessorOptions): Builder =
            apply { built = built.copy(processorOptions = processorOptions) }
        public fun dependencyManager(dependencyManager: (() -> TypeScriptDependencyManager)?): Builder =
            apply { built = built.copy(dependencyManager = dependencyManager) }
        public fun logger(logger: ModelLogger): Builder = apply { built = built.copy(logger = logger) }
        public fun modelType(modelType: TsModelType): Builder = apply { built = built.copy(modelType = modelType) }
        public fun enumType(enumType: TsEnumType): Builder = apply { built = built.copy(enumType = enumType) }
        public fun mapType(mapType: TsMapType): Builder = apply { built = built.copy(mapType = mapType) }
        public fun moduleSystem(moduleSystem: TsModuleSystem): Builder =
            apply { built = built.copy(moduleSystem = moduleSystem) }
        public fun useJavascriptReservedKeywords(useJavascriptReservedKeywords: Boolean): Builder =
            apply { built = built.copy(useJavascriptReservedKeywords = useJavascriptReservedKeywords) }
        public fun rawPropertyNames(rawPropertyNames: Boolean): Builder =
            apply { built = built.copy(rawPropertyNames = rawPropertyNames) }
        public fun typeMapping(typeMapping: TypeScriptTypeMapping): Builder =
            apply { built = built.copy(typeMapping = typeMapping) }
        public fun constraints(constraints: TypeScriptConstraints): Builder =
            apply { built = built.copy(constraints = constraints) }
        public fun defaultPreset(defaultPreset: TypeScriptPreset): Builder =
            apply { built = built.copy(defaultPreset = defaultPreset) }
        public fun build(): TypeScriptOptions = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(TypeScriptOptions())
    }
}

/** Options of [TypeScriptGenerator.generateCompleteModels]. Upstream: `TypeScriptRenderCompleteModelOptions`. */
public data class TypeScriptCompleteModelOptions @JvmOverloads constructor(
    val exportType: TsExportType = TsExportType.DEFAULT,
)
