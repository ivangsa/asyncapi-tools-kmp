package com.asyncapi.kmp.modelina.generators.typescript

import com.asyncapi.kmp.modelina.constrain.Constraints
import com.asyncapi.kmp.modelina.constrain.TypeMapping
import com.asyncapi.kmp.modelina.generators.CommonGeneratorOptions
import com.asyncapi.kmp.modelina.generators.Indentation
import com.asyncapi.kmp.modelina.metamodel.ProcessorOptions
import com.asyncapi.kmp.modelina.util.ModelLogger
import kotlin.jvm.JvmOverloads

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
) : CommonGeneratorOptions<TypeScriptPreset, TypeScriptDependencyManager>

/** Options of [TypeScriptGenerator.generateCompleteModels]. Upstream: `TypeScriptRenderCompleteModelOptions`. */
public data class TypeScriptCompleteModelOptions @JvmOverloads constructor(
    val exportType: TsExportType = TsExportType.DEFAULT,
)
