package com.asyncapi.kmp.modelina.generators.python

import com.asyncapi.kmp.modelina.jscompat.jsToString
import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumValueModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectPropertyModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedReferenceModel
import com.asyncapi.kmp.modelina.metamodel.InputMetaModel
import com.asyncapi.kmp.modelina.render.EnumItemPresetArgs
import com.asyncapi.kmp.modelina.render.PresetArgs
import com.asyncapi.kmp.modelina.render.PropertyPresetArgs

// Upstream: src/generators/python/renderers/{Class,Enum}Renderer.ts (renderers + default presets).

/** Renderer for Python's `class` type. Upstream: `ClassRenderer`. */
public class PythonClassRenderer internal constructor(
    options: PythonOptions,
    presets: List<PythonClassPreset>,
    model: ConstrainedObjectModel,
    inputModel: InputMetaModel,
    dependencyManager: PythonDependencyManager,
) : PythonRenderer<PythonClassRenderer, PythonClassPreset, ConstrainedObjectModel>(options, presets, model, inputModel, dependencyManager) {
    public fun defaultSelf(): String {
        val content = listOf(renderProperties(), runCtorPreset(), renderAccessors(), runAdditionalContentPreset())
        dependencyManager.addDependency("from __future__ import annotations")
        return "class ${model.name}: \n${indent(renderBlock(content, 2))}\n"
    }

    public fun runCtorPreset(): String = runPreset({ it.ctor }) { PresetArgs(model, inputModel, renderer, it) }

    /** Render all the properties for the class. */
    public fun renderProperties(): String = renderBlock(model.properties.values.map(::runPropertyPreset))

    public fun runPropertyPreset(property: ConstrainedObjectPropertyModel): String =
        runPreset({ it.property }) { PropertyPresetArgs(model, inputModel, renderer, it, property) }

    /** Render all the accessors (getter and setter) for the properties. */
    public fun renderAccessors(): String = renderBlock(
        model.properties.values.map { renderBlock(listOf(runGetterPreset(it), runSetterPreset(it))) },
        2,
    )

    public fun runGetterPreset(property: ConstrainedObjectPropertyModel): String =
        runPreset({ it.getter }) { PropertyPresetArgs(model, inputModel, renderer, it, property) }

    public fun runSetterPreset(property: ConstrainedObjectPropertyModel): String =
        runPreset({ it.setter }) { PropertyPresetArgs(model, inputModel, renderer, it, property) }

    /**
     * Self-referencing property types should not use the default constrained `type`, instead it should use the type
     * as is (forward references for getters and setters): `<modelType>.<modelType>` becomes `<modelType>`.
     */
    public fun renderPropertyType(modelType: String, propertyType: String): String =
        propertyType.replace("$modelType.$modelType", modelType)
}

/**
 * Rendered `const` value of [model], if any.
 *
 * QUIRK Q101 (fixed): upstream checks only that `options.const` exists and renders `= ${value}`, so a const the
 * constant constraint has no value for (numbers, booleans, objects, unmatched enum values) renders `= undefined`.
 * Ours: such a property is rendered as a regular property (with a setter, as upstream already does).
 */
private fun constValueOf(model: ConstrainedMetaModel): String? = model.options.const?.value?.let(::jsToString)

internal val PythonDefaultClassPreset: PythonClassPreset = PythonClassPreset(
    self = { it.renderer.defaultSelf() },
    ctor = { args ->
        val renderer = args.renderer
        val model = args.model
        val body = if (model.properties.isNotEmpty()) {
            renderer.renderBlock(
                model.properties.values.map { property ->
                    val propertyName = property.propertyName
                    val propertyType = renderer.renderPropertyType(model.type, property.property.type)
                    val constValue = constValueOf(property.property)
                    when {
                        constValue != null -> "self._$propertyName: $propertyType = $constValue"
                        else -> {
                            val value = if (property.property is ConstrainedReferenceModel) {
                                "$propertyType(input['$propertyName'])"
                            } else {
                                "input['$propertyName']"
                            }
                            val assignment = "self._$propertyName: $propertyType = $value"
                            if (property.required) assignment else "if '$propertyName' in input:\n${renderer.indent(assignment, 2)}"
                        }
                    }
                },
            )
        } else {
            "\"\"\"\nNo properties\n\"\"\""
        }
        renderer.dependencyManager.addDependency("from typing import Dict")
        "def __init__(self, input: Dict):\n${renderer.indent(body, 2)}"
    },
    getter = { args ->
        val property = args.property
        val propertyType = args.renderer.renderPropertyType(args.model.type, property.property.type)
        "@property\ndef ${property.propertyName}(self) -> $propertyType:\n${args.renderer.indent("return self._${property.propertyName}", 2)}"
    },
    setter = { args ->
        val property = args.property
        // if const value exists we should not render a setter
        if (constValueOf(property.property) != null) {
            ""
        } else {
            val propertyName = property.propertyName
            val propertyType = args.renderer.renderPropertyType(args.model.type, property.property.type)
            "@$propertyName.setter\ndef $propertyName(self, $propertyName: $propertyType):\n" +
                args.renderer.indent("self._$propertyName = $propertyName", 2)
        }
    },
)

/** Renderer for Python's `Enum` classes. Upstream: `EnumRenderer`. */
public class PythonEnumRenderer internal constructor(
    options: PythonOptions,
    presets: List<PythonEnumPreset>,
    model: ConstrainedEnumModel,
    inputModel: InputMetaModel,
    dependencyManager: PythonDependencyManager,
) : PythonRenderer<PythonEnumRenderer, PythonEnumPreset, ConstrainedEnumModel>(options, presets, model, inputModel, dependencyManager) {
    public fun defaultSelf(): String {
        val content = listOf(renderItems(), runAdditionalContentPreset())
        return "class ${model.name}(Enum): \n${indent(renderBlock(content, 2), 2)}"
    }

    public fun renderItems(): String = model.values.joinToString("\n") { runItemPreset(it) }

    public fun runItemPreset(item: ConstrainedEnumValueModel): String =
        runPreset({ it.item }) { EnumItemPresetArgs(model, inputModel, renderer, it, item) }
}

internal val PythonDefaultEnumPreset: PythonEnumPreset = PythonEnumPreset(
    self = {
        it.renderer.dependencyManager.addDependency("from enum import Enum")
        it.renderer.defaultSelf()
    },
    item = { "${it.item.key} = ${jsToString(it.item.value)}" },
)
