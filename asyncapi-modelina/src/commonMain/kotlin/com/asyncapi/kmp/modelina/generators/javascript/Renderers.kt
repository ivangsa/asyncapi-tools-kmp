package com.asyncapi.kmp.modelina.generators.javascript

import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectPropertyModel
import com.asyncapi.kmp.modelina.metamodel.InputMetaModel
import com.asyncapi.kmp.modelina.render.PresetArgs
import com.asyncapi.kmp.modelina.render.PropertyPresetArgs

// Upstream: src/generators/javascript/renderers/ClassRenderer.ts (renderer + default preset).

/** Renderer for JavaScript's `class` type. Upstream: `ClassRenderer`. */
public class JsClassRenderer internal constructor(
    options: JavaScriptOptions,
    presets: List<JsClassPreset>,
    model: ConstrainedObjectModel,
    inputModel: InputMetaModel,
    dependencyManager: JavaScriptDependencyManager,
) : JavaScriptRenderer<JsClassRenderer, JsClassPreset, ConstrainedObjectModel>(options, presets, model, inputModel, dependencyManager) {
    public fun defaultSelf(): String {
        val content = listOf(renderProperties(), runCtorPreset(), renderAccessors(), runAdditionalContentPreset())
        return "class ${model.name} {\n${indent(renderBlock(content, 2))}\n}"
    }

    public fun runCtorPreset(): String = runPreset({ it.ctor }) { PresetArgs(model, inputModel, renderer, it) }

    public fun renderAccessors(): String {
        val content = model.properties.values.map { property ->
            renderBlock(listOf(runGetterPreset(property), runSetterPreset(property)))
        }
        return renderBlock(content, 2)
    }

    public fun runGetterPreset(property: ConstrainedObjectPropertyModel): String =
        runPreset({ it.getter }) { PropertyPresetArgs(model, inputModel, renderer, it, property) }

    public fun runSetterPreset(property: ConstrainedObjectPropertyModel): String =
        runPreset({ it.setter }) { PropertyPresetArgs(model, inputModel, renderer, it, property) }

    public fun renderProperties(): String = renderBlock(model.properties.values.map(::runPropertyPreset))

    public fun runPropertyPreset(property: ConstrainedObjectPropertyModel): String =
        runPreset({ it.property }) { PropertyPresetArgs(model, inputModel, renderer, it, property) }
}

internal val JsDefaultClassPreset: JsClassPreset = JsClassPreset(
    self = { it.renderer.defaultSelf() },
    ctor = { args ->
        val renderer = args.renderer
        val assignments = args.model.properties.map { (propertyName, property) ->
            if (!property.required) {
                "if (input.hasOwnProperty('$propertyName')) {\n  this.$propertyName = input.$propertyName;\n}"
            } else {
                "this.$propertyName = input.$propertyName;"
            }
        }
        "constructor(input) {\n${renderer.indent(renderer.renderBlock(assignments))}\n}"
    },
    property = { "${it.property.propertyName};" },
    getter = { "get ${it.property.propertyName}() { return this.${it.property.propertyName}; }" },
    setter = { args ->
        val name = args.property.propertyName
        "set $name($name) { this.$name = $name; }"
    },
)
