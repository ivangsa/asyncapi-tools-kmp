@file:JvmName("JavaPresets")
@file:JvmMultifileClass

package com.asyncapi.kmp.modelina.generators.java

import com.asyncapi.kmp.modelina.jscompat.jsToString
import com.asyncapi.kmp.modelina.jscompat.jsonValueEquals
import com.asyncapi.kmp.modelina.metamodel.ConstrainedDictionaryModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectPropertyModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedReferenceModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedUnionModel
import com.asyncapi.kmp.modelina.metamodel.DictionarySerialization
import com.asyncapi.kmp.modelina.render.PresetHook
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName

// Upstream: src/generators/java/presets/JacksonPreset.ts (`JAVA_JACKSON_PRESET` -> factory).

private const val JACKSON_ANNOTATION_DEPENDENCY = "import com.fasterxml.jackson.annotation.*;"

/** Properties that are dictionaries with unwrapped options, cannot get the annotation because it cannot be accurately unwrapped by the jackson library. */
private fun hasUnwrappedOptions(property: ConstrainedObjectPropertyModel): Boolean {
    val model = property.property
    return model is ConstrainedDictionaryModel && model.serializationType == DictionarySerialization.UNWRAP
}

/** Whether a JSON value counts as set (upstream: JS truthiness of the discriminator `default`). */
private fun isSet(value: Any?): Boolean = when (value) {
    null, false, "" -> false
    is Number -> value.toDouble().let { it != 0.0 && !it.isNaN() }
    else -> true
}

/** The union member property that is the discriminator. */
private fun discriminatorProperty(union: ConstrainedReferenceModel, discriminator: String): ConstrainedObjectPropertyModel? =
    (union.ref as ConstrainedObjectModel).properties.values.firstOrNull { it.unconstrainedPropertyName == discriminator }

private fun findClassNameOfSubtype(model: ConstrainedUnionModel, discriminatorPropertyName: String, discriminatorValue: Any?): String {
    for (union in model.union) {
        if (union is ConstrainedReferenceModel && union.ref is ConstrainedObjectModel) {
            val const = discriminatorProperty(union, discriminatorPropertyName)?.property?.options?.const
            if (const != null && jsonValueEquals(const.originalInput, discriminatorValue)) {
                return "${union.name}.class"
            }
        }
    }
    return "${jsToString(discriminatorValue)}.class"
}

private fun subType(name: String, value: String) = "  @JsonSubTypes.Type(value = $name.class, name = \"$value\")"

/** Preset which adds `com.fasterxml.jackson` annotations to classes, enums and union interfaces. */
public fun javaJacksonPreset(): JavaPreset = JavaPreset(
    classPreset = JavaClassPreset(
        self = PresetHook { args ->
            args.renderer.dependencyManager.addDependency(JACKSON_ANNOTATION_DEPENDENCY)
            args.content
        },
        property = PresetHook { args ->
            val renderer = args.renderer
            val property = args.property
            if (args.model.options.isExtended) return@PresetHook ""
            val blocks = mutableListOf<String>()
            if (hasUnwrappedOptions(property)) {
                blocks.add(renderer.renderAnnotation("JsonAnySetter"))
            } else {
                blocks.add(renderer.renderAnnotation("JsonProperty", "\"${property.unconstrainedPropertyName}\""))
            }
            if (!property.required) {
                blocks.add(renderer.renderAnnotation("JsonInclude", "JsonInclude.Include.NON_NULL"))
            }
            blocks.add(args.content)
            renderer.renderBlock(blocks)
        },
        getter = PresetHook { args ->
            if (args.model.options.isExtended) return@PresetHook args.content
            val blocks = mutableListOf<String>()
            if (hasUnwrappedOptions(args.property)) {
                blocks.add(args.renderer.renderAnnotation("JsonAnyGetter"))
            }
            blocks.add(args.content)
            args.renderer.renderBlock(blocks)
        },
    ),
    enumPreset = JavaEnumPreset(
        // Fallback for unknown enum values has to be configured on the ObjectMapper
        // objectMapper.configure(
        //  DeserializationFeature.READ_UNKNOWN_ENUM_VALUES_USING_DEFAULT_VALUE, true
        // );
        item = PresetHook { args ->
            val input = args.model.originalInput as? Map<*, *>
            if (input != null && input.containsKey("default") && jsonValueEquals(args.item.originalInput, input["default"])) {
                "@JsonEnumDefaultValue ${args.content}"
            } else {
                args.content
            }
        },
        self = PresetHook { args ->
            args.renderer.dependencyManager.addDependency(JACKSON_ANNOTATION_DEPENDENCY)
            args.content
        },
        getValue = PresetHook { "@JsonValue\n${it.content}" },
        fromValue = PresetHook { "@JsonCreator\n${it.content}" },
    ),
    unionPreset = JavaUnionPreset(
        self = PresetHook { args ->
            val renderer = args.renderer
            val model = args.model
            renderer.dependencyManager.addDependency(JACKSON_ANNOTATION_DEPENDENCY)
            val blocks = mutableListOf<String>()
            val discriminator = model.options.discriminator
            if (discriminator != null) {
                val name = discriminator.discriminator
                val properties = (model.originalInput as? Map<*, *>)?.get("properties") as? Map<*, *>
                val defaultDiscriminator = (properties?.get(name) as? Map<*, *>)?.get("default")
                val typeInfo = LinkedHashMap<String, Any?>()
                typeInfo["use"] = "JsonTypeInfo.Id.NAME"
                typeInfo["include"] = "JsonTypeInfo.As.EXISTING_PROPERTY"
                if (isSet(defaultDiscriminator)) {
                    typeInfo["defaultImpl"] = findClassNameOfSubtype(model, name, defaultDiscriminator)
                }
                typeInfo["property"] = "\"$name\""
                typeInfo["visible"] = "true"
                blocks.add(renderer.renderAnnotation("JsonTypeInfo", typeInfo))
                val types = model.union.joinToString(",\n") { union ->
                    val const = if (union is ConstrainedReferenceModel && union.ref is ConstrainedObjectModel) {
                        discriminatorProperty(union, name)?.property?.options?.const
                    } else {
                        null
                    }
                    subType(union.name, if (const != null) jsToString(const.originalInput) else union.name)
                }
                blocks.add(renderer.renderAnnotation("JsonSubTypes", "{\n$types\n}"))
            } else {
                blocks.add(renderer.renderAnnotation("JsonTypeInfo", mapOf("use" to "JsonTypeInfo.Id.DEDUCTION")))
                val types = model.union.joinToString(",\n") { subType(it.name, it.name) }
                blocks.add(renderer.renderAnnotation("JsonSubTypes", "{\n$types\n}"))
            }
            renderer.renderBlock(blocks + args.content)
        },
    ),
)
