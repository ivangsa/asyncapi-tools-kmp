@file:JvmName("DartPresets")
@file:JvmMultifileClass

package com.asyncapi.kmp.modelina.generators.dart

import com.asyncapi.kmp.modelina.util.FormatHelpers
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName

// Upstream: src/generators/dart/presets/JsonSerializablePreset.ts

/** Adds the `json_annotation` import and the `part '<file>.g.dart';` directive of [modelName]. */
private fun addJsonSerializableDependencies(dependencyManager: DartDependencyManager, modelName: String) {
    dependencyManager.addDependency("import 'package:json_annotation/json_annotation.dart';")
    dependencyManager.addDependency("part '${FormatHelpers.snakeCase(modelName)}.g.dart';")
}

private val DartJsonSerializablePreset: DartPreset = DartPreset(
    classPreset = DartClassPreset(
        self = { args ->
            addJsonSerializableDependencies(args.renderer.dependencyManager, args.model.name)
            args.renderer.dependencyManager.addDependency("@JsonSerializable()")
            args.content
        },
        additionalContent = { args ->
            val name = args.model.name
            "factory $name.fromJson(Map<String, dynamic> json) => _\$${name}FromJson(json);\n" +
                "Map<String, dynamic> toJson() => _\$${name}ToJson(this);"
        },
    ),
    enumPreset = DartEnumPreset(
        self = { args ->
            addJsonSerializableDependencies(args.renderer.dependencyManager, args.model.name)
            args.renderer.dependencyManager.addDependency("@JsonEnum(alwaysCreate:true)")
            args.content
        },
    ),
)

/**
 * Preset adding `json_serializable` support: the `json_annotation` import, the `part` directive and the
 * `@JsonSerializable()`/`@JsonEnum(alwaysCreate:true)` annotation as dependencies (rendered before the model by
 * [DartGenerator.generateCompleteModels]), and `fromJson`/`toJson` to classes. Upstream: `DART_JSON_PRESET`.
 */
public fun dartJsonSerializablePreset(): DartPreset = DartJsonSerializablePreset
