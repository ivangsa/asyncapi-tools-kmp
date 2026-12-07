package com.asyncapi.kmp.modelina.generators.javascript

import com.asyncapi.kmp.modelina.constrain.Constraints
import com.asyncapi.kmp.modelina.constrain.TypeMapping
import com.asyncapi.kmp.modelina.generators.CommonGeneratorOptions
import com.asyncapi.kmp.modelina.generators.Indentation
import com.asyncapi.kmp.modelina.metamodel.ProcessorOptions
import com.asyncapi.kmp.modelina.util.ModelLogger
import kotlin.jvm.JvmOverloads
import kotlin.jvm.JvmStatic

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
) : CommonGeneratorOptions<JavaScriptPreset, JavaScriptDependencyManager> {
    /** Java: a [Builder] pre-filled with this instance's values. */
    public fun toBuilder(): Builder = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use named arguments). Unset properties keep their defaults. */
    public class Builder internal constructor(private var built: JavaScriptOptions) {
        public fun indentation(indentation: Indentation): Builder =
            apply { built = built.copy(indentation = indentation) }
        public fun presets(presets: List<JavaScriptPreset>): Builder = apply { built = built.copy(presets = presets) }
        /** Appends [preset] to [JavaScriptOptions.presets]. */
        public fun addPreset(preset: JavaScriptPreset): Builder =
            apply { built = built.copy(presets = built.presets + preset) }
        public fun processorOptions(processorOptions: ProcessorOptions): Builder =
            apply { built = built.copy(processorOptions = processorOptions) }
        public fun dependencyManager(dependencyManager: (() -> JavaScriptDependencyManager)?): Builder =
            apply { built = built.copy(dependencyManager = dependencyManager) }
        public fun logger(logger: ModelLogger): Builder = apply { built = built.copy(logger = logger) }
        public fun moduleSystem(moduleSystem: JsModuleSystem): Builder =
            apply { built = built.copy(moduleSystem = moduleSystem) }
        public fun typeMapping(typeMapping: JavaScriptTypeMapping): Builder =
            apply { built = built.copy(typeMapping = typeMapping) }
        public fun constraints(constraints: JavaScriptConstraints): Builder =
            apply { built = built.copy(constraints = constraints) }
        public fun defaultPreset(defaultPreset: JavaScriptPreset): Builder =
            apply { built = built.copy(defaultPreset = defaultPreset) }
        public fun build(): JavaScriptOptions = built
    }

    public companion object {
        /** Java: a [Builder] starting from the defaults. */
        @JvmStatic
        public fun builder(): Builder = Builder(JavaScriptOptions())
    }
}

/** Options of [JavaScriptGenerator.generateCompleteModels]; none yet. Upstream: `JavaScriptRenderCompleteModelOptions` (empty). */
public class JavaScriptCompleteModelOptions
