package com.asyncapi.kmp.modelina.generators.javascript

import com.asyncapi.kmp.modelina.constrain.Constraints
import com.asyncapi.kmp.modelina.constrain.TypeMapping
import com.asyncapi.kmp.modelina.generators.CommonGeneratorOptions
import com.asyncapi.kmp.modelina.generators.Indentation
import com.asyncapi.kmp.modelina.metamodel.ProcessorOptions
import com.asyncapi.kmp.modelina.util.ModelLogger
import kotlin.jvm.JvmOverloads

// Upstream: src/generators/javascript/JavaScriptGenerator.ts (`JavaScriptOptions`,
// `JavaScriptRenderCompleteModelOptions`, `JavaScriptGenerator.defaultOptions`). String union -> enum (D20).

/** Module system of rendered imports/exports. Upstream: `moduleSystem: 'ESM' | 'CJS'`. */
public enum class JsModuleSystem { ESM, CJS }

public typealias JavaScriptTypeMapping = TypeMapping<JavaScriptOptions, JavaScriptDependencyManager>
public typealias JavaScriptConstraints = Constraints<JavaScriptOptions>

/**
 * JavaScript generator options; indentation defaults to 2 spaces.
 *
 * @property moduleSystem `import`/`export default` (ESM) or `require`/`module.exports` (CJS) in complete models
 */
public data class JavaScriptOptions @JvmOverloads constructor(
    override val indentation: Indentation = Indentation(),
    override val presets: List<JavaScriptPreset> = emptyList(),
    override val processorOptions: ProcessorOptions = ProcessorOptions(),
    override val dependencyManager: (() -> JavaScriptDependencyManager)? = null,
    override val logger: ModelLogger = ModelLogger.NONE,
    val moduleSystem: JsModuleSystem = JsModuleSystem.ESM,
    val typeMapping: JavaScriptTypeMapping = JavaScriptDefaultTypeMapping,
    val constraints: JavaScriptConstraints = JavaScriptDefaultConstraints,
    override val defaultPreset: JavaScriptPreset = JavaScriptDefaultPreset,
) : CommonGeneratorOptions<JavaScriptPreset, JavaScriptDependencyManager>

/** Options of [JavaScriptGenerator.generateCompleteModels]; none yet. Upstream: `JavaScriptRenderCompleteModelOptions` (empty). */
public class JavaScriptCompleteModelOptions
