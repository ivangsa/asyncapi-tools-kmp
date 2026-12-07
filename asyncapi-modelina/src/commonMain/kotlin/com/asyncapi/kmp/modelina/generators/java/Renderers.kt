package com.asyncapi.kmp.modelina.generators.java

import com.asyncapi.kmp.modelina.jscompat.jsToString
import com.asyncapi.kmp.modelina.metamodel.ConstrainedArrayModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedDictionaryModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumValueModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectPropertyModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedReferenceModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedUnionModel
import com.asyncapi.kmp.modelina.metamodel.InputMetaModel
import com.asyncapi.kmp.modelina.render.EnumItemPresetArgs
import com.asyncapi.kmp.modelina.render.PresetArgs
import com.asyncapi.kmp.modelina.render.PropertyPresetArgs
import com.asyncapi.kmp.modelina.util.FormatHelpers
import com.asyncapi.kmp.modelina.util.ReplaceSpecialCharactersOptions

// Upstream: src/generators/java/renderers/{Class,Enum,Record,Union}Renderer.ts (renderers + default presets).

/** Union parents rendered as Java interfaces (unions of objects only). */
private fun parentUnions(model: ConstrainedObjectModel): List<ConstrainedUnionModel> =
    model.options.parents.orEmpty().filterIsInstance<ConstrainedUnionModel>().filter { !unionIncludesBuiltInTypes(it) }

/** Renderer for Java's `class` type (an `interface` when the model is extended). Upstream: `ClassRenderer`. */
public class JavaClassRenderer internal constructor(
    options: JavaOptions,
    presets: List<JavaClassPreset>,
    model: ConstrainedObjectModel,
    inputModel: InputMetaModel,
    dependencyManager: JavaDependencyManager,
) : JavaRenderer<JavaClassRenderer, JavaClassPreset, ConstrainedObjectModel>(options, presets, model, inputModel, dependencyManager) {
    public fun defaultSelf(): String {
        val content = listOf(renderProperties(), runCtorPreset(), renderAccessors(), runAdditionalContentPreset())

        addCollectionDependencies(options, model.properties, dependencyManager)
        addDependenciesForStringTypes(model.properties, dependencyManager)
        if (options.useOptionalForNullableProperties && model.properties.values.any { !it.required }) {
            dependencyManager.addDependency("import java.util.Optional;")
            dependencyManager.addDependency("import static java.util.Optional.ofNullable;")
        }
        if (model.containsPropertyType<ConstrainedDictionaryModel>()) {
            dependencyManager.addDependency("import java.util.Map;")
        }

        val abstractType = if (model.options.isExtended) "interface" else "class"
        val parents = parentUnions(model) + model.options.extend.orEmpty().filter { it.options.isExtended }
        val body = "{\n${indent(renderBlock(content, 2))}\n}"
        if (parents.isEmpty()) {
            return "public $abstractType ${model.name} $body"
        }
        parents.forEach(dependencyManager::addModelDependency)
        val inheritanceKeyword = if (model.options.isExtended) "extends" else "implements"
        return "public $abstractType ${model.name} $inheritanceKeyword ${parents.joinToString(", ") { it.name }} $body"
    }

    public fun runCtorPreset(): String = runPreset({ it.ctor }) { PresetArgs(model, inputModel, renderer, it) }

    /** Render all the properties for the class. */
    public fun renderProperties(): String = renderBlock(model.properties.values.map(::runPropertyPreset))

    public fun runPropertyPreset(property: ConstrainedObjectPropertyModel): String =
        runPreset({ it.property }) { PropertyPresetArgs(model, inputModel, renderer, it, property) }

    /** Render all the accessors for the properties. */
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
}

/** Rendered `const` value of [model], if any. */
// QUIRK Q182 (fixed): upstream checks a truthy `options.const?.value` (custom constraints returning `""` render no const)
private fun constValueOf(model: ConstrainedMetaModel): Any? = model.options.const?.value

/** JSON `default` of [model], if any. */
// QUIRK Q71 (fixed): upstream checks a truthy `originalInput.default`, so `false`, `0` and `""` defaults are dropped.
internal fun defaultValueOf(model: ConstrainedMetaModel): Any? = (model.originalInput as? Map<*, *>)?.get("default")

/** Upstream `isEnum` (csharp/Constants.ts): the property references an enum. */
private fun isEnum(property: ConstrainedObjectPropertyModel): Boolean {
    val model = property.property
    return model is ConstrainedReferenceModel && model.ref is ConstrainedEnumModel
}

private fun ConstrainedMetaModel.objectProperty(name: String): ConstrainedObjectPropertyModel? = when (this) {
    is ConstrainedObjectModel -> properties[name]
    is ConstrainedReferenceModel -> (ref as? ConstrainedObjectModel)?.properties?.get(name)
    else -> null
}

private fun getOverride(model: ConstrainedObjectModel, property: ConstrainedObjectPropertyModel): String {
    val isOverride = model.options.extend.orEmpty().any { extend ->
        extend.options.isExtended && property.property !is ConstrainedDictionaryModel &&
            extend.objectProperty(property.propertyName) != null
    }
    return if (isOverride) "@Override\n" else ""
}

internal fun isDiscriminatorOrDictionary(model: ConstrainedObjectModel, property: ConstrainedObjectPropertyModel): Boolean =
    model.options.discriminator?.discriminator == property.unconstrainedPropertyName ||
        property.property is ConstrainedDictionaryModel

internal fun isDiscriminatorInTree(model: ConstrainedObjectModel, property: ConstrainedObjectPropertyModel): Boolean =
    model.options.extend.orEmpty().any { it.options.discriminator?.discriminator == property.unconstrainedPropertyName } ||
        model.options.parents.orEmpty().any { it.options.discriminator?.discriminator == property.unconstrainedPropertyName }

private fun isEnumImplementedByConstValue(model: ConstrainedObjectModel, property: ConstrainedObjectPropertyModel): Boolean {
    if (!isEnum(property)) return false
    // if the implementedBy property exist in the model options, check if the property exists in the implementedBy model and check if the property is set with a const value
    return model.options.implementedBy.orEmpty().any { implementedBy ->
        implementedBy is ConstrainedObjectModel &&
            implementedBy.properties[property.propertyName]?.let { constValueOf(it.property) } != null
    }
}

private fun isEnumOrEnumInExtended(model: ConstrainedObjectModel, property: ConstrainedObjectPropertyModel): Boolean {
    if (!isEnum(property)) return false
    return model.options.extend.orEmpty().any { extend ->
        extend is ConstrainedReferenceModel && extend.ref is ConstrainedObjectModel &&
            extend.objectProperty(property.propertyName)?.let(::isEnum) == true
    }
}

internal val JavaDefaultClassPreset: JavaClassPreset = JavaClassPreset(
    self = { it.renderer.defaultSelf() },
    property = { args ->
        val property = args.property
        val model = args.model
        val type = property.property.type
        val isDiscriminatorProperty = property.unconstrainedPropertyName == model.options.discriminator?.discriminator
        val constValue = constValueOf(property.property)
        when {
            model.options.isExtended -> ""
            constValue != null -> "private final $type ${property.propertyName} = ${jsToString(constValue)};"
            !isDiscriminatorProperty && defaultValueOf(property.property) != null -> renderFieldWithDefault(property)
            args.renderer.options.useModelNameAsConstForDiscriminatorProperty && isDiscriminatorProperty && type == "String" ->
                "private final $type ${property.propertyName} = \"${model.name}\";"
            else -> "private $type ${property.propertyName};"
        }
    },
    getter = { args ->
        val property = args.property
        val model = args.model
        val getterName = "get${FormatHelpers.toPascalCase(property.propertyName)}"
        val useOptional = args.renderer.options.useOptionalForNullableProperties && !property.required &&
            defaultValueOf(property.property) == null
        val returnType = if (useOptional) "Optional<${property.property.type}>" else property.property.type
        val returnValue = if (useOptional) "ofNullable(this.${property.propertyName})" else "this.${property.propertyName}"
        when {
            model.options.isExtended && isDiscriminatorOrDictionary(model, property) -> ""
            model.options.isExtended -> "$returnType $getterName();"
            else -> "${getOverride(model, property)}public $returnType $getterName() { return $returnValue; }"
        }
    },
    setter = { args ->
        val property = args.property
        val model = args.model
        val setterName = FormatHelpers.toPascalCase(property.propertyName)
        val signature = "set$setterName(${property.property.type} ${property.propertyName})"
        when {
            constValueOf(property.property) != null -> ""
            model.options.isExtended ->
                // don't render setters for discriminator, dictionary properties, or enums that are set with a const value
                if (isDiscriminatorOrDictionary(model, property) || isEnumImplementedByConstValue(model, property)) "" else "void $signature;"
            isDiscriminatorInTree(model, property) -> ""
            else -> {
                // don't render override for enums that are set with a const value
                val override = if (!isEnumOrEnumInExtended(model, property)) getOverride(model, property) else ""
                "${override}public void $signature { this.${property.propertyName} = ${property.propertyName}; }"
            }
        }
    },
)

/** Renderer for Java's `enum` type. Upstream: `EnumRenderer`. */
public class JavaEnumRenderer internal constructor(
    options: JavaOptions,
    presets: List<JavaEnumPreset>,
    model: ConstrainedEnumModel,
    inputModel: InputMetaModel,
    dependencyManager: JavaDependencyManager,
) : JavaRenderer<JavaEnumRenderer, JavaEnumPreset, ConstrainedEnumModel>(options, presets, model, inputModel, dependencyManager) {
    public fun defaultSelf(): String {
        val content = listOf(renderItems(), runCtorPreset(), runGetValuePreset(), runFromValuePreset(), runAdditionalContentPreset())
        return "public enum ${model.name} {\n${indent(renderBlock(content, 2))}\n}"
    }

    public fun renderItems(): String = "${model.values.joinToString(", ", transform = ::runItemPreset)};"

    public fun runItemPreset(item: ConstrainedEnumValueModel): String =
        runPreset({ it.item }) { EnumItemPresetArgs(model, inputModel, renderer, it, item) }

    public fun runCtorPreset(): String = runPreset({ it.ctor }) { PresetArgs(model, inputModel, renderer, it) }

    public fun runGetValuePreset(): String = runPreset({ it.getValue }) { PresetArgs(model, inputModel, renderer, it) }

    public fun runFromValuePreset(): String = runPreset({ it.fromValue }) { PresetArgs(model, inputModel, renderer, it) }
}

internal val JavaDefaultEnumPreset: JavaEnumPreset = JavaEnumPreset(
    self = { it.renderer.defaultSelf() },
    //Cast the enum type just to be sure, as some cases can be `int` type with floating value.
    item = { "${it.item.key}((${it.model.type})${jsToString(it.item.value)})" },
    ctor = { args ->
        val model = args.model
        "private final ${model.type} value;\n\n${model.name}(${model.type} value) {\n  this.value = value;\n}"
    },
    getValue = { "public ${it.model.type} getValue() {\n  return value;\n}" },
    fromValue = { args ->
        val model = args.model
        val first = model.type.take(1)
        val valueComparitor = if (first == first.uppercase()) "e.value.equals(value)" else "e.value == value"
        "public static ${model.name} fromValue(${model.type} value) {\n" +
            "  for (${model.name} e : ${model.name}.values()) {\n" +
            "    if ($valueComparitor) {\n" +
            "      return e;\n" +
            "    }\n" +
            "  }\n" +
            "  throw new IllegalArgumentException(\"Unexpected value '\" + value + \"'\");\n" +
            "}"
    },
    additionalContent = { "@Override\npublic String toString() {\n  return String.valueOf(value);\n}" },
)

/** Renderer for Java's `record` type. Upstream: `RecordRenderer`. */
public class JavaRecordRenderer internal constructor(
    options: JavaOptions,
    presets: List<JavaRecordPreset>,
    model: ConstrainedObjectModel,
    inputModel: InputMetaModel,
    dependencyManager: JavaDependencyManager,
) : JavaRenderer<JavaRecordRenderer, JavaRecordPreset, ConstrainedObjectModel>(options, presets, model, inputModel, dependencyManager) {
    public fun defaultSelf(): String {
        val content = listOf(runCtorPreset(), runAdditionalContentPreset())

        if (model.containsPropertyType<ConstrainedArrayModel>() && options.collectionType == JavaCollectionType.LIST) {
            dependencyManager.addDependency("import java.util.List;")
        }
        if (model.containsPropertyType<ConstrainedDictionaryModel>()) {
            dependencyManager.addDependency("import java.util.Map;")
        }
        addCollectionDependencies(options, model.properties, dependencyManager)
        addDependenciesForStringTypes(model.properties, dependencyManager)

        val parents = parentUnions(model)
        val recordProperties = renderProperties()
        val body = "{\n${indent(renderBlock(content, 2))}\n}"
        if (parents.isEmpty()) {
            return "public record ${model.name}($recordProperties) $body"
        }
        parents.forEach(dependencyManager::addModelDependency)
        return "public record ${model.name}($recordProperties) implements ${parents.joinToString(", ") { it.name }} $body"
    }

    public fun runCtorPreset(): String = runPreset({ it.ctor }) { PresetArgs(model, inputModel, renderer, it) }

    /** Render all the record components. */
    public fun renderProperties(): String = model.properties.values.joinToString(", ", transform = ::runPropertyPreset)

    public fun runPropertyPreset(property: ConstrainedObjectPropertyModel): String =
        runPreset({ it.property }) { PropertyPresetArgs(model, inputModel, renderer, it, property) }
}

internal val JavaDefaultRecordPreset: JavaRecordPreset = JavaRecordPreset(
    self = { it.renderer.defaultSelf() },
    property = { "${it.property.property.type} ${it.property.propertyName}" },
)

/** Renderer for Java's union `interface` type. Upstream: `UnionRenderer`. */
public class JavaUnionRenderer internal constructor(
    options: JavaOptions,
    presets: List<JavaUnionPreset>,
    model: ConstrainedUnionModel,
    inputModel: InputMetaModel,
    dependencyManager: JavaDependencyManager,
) : JavaRenderer<JavaUnionRenderer, JavaUnionPreset, ConstrainedUnionModel>(options, presets, model, inputModel, dependencyManager) {
    public fun defaultSelf(): String {
        val doc = renderComments("${model.name} represents a union of types: ${model.union.joinToString(", ") { it.type }}")
        val content = mutableListOf<String>()
        if (model.options.discriminator != null) {
            content.add(runDiscriminatorGetterPreset())
        }
        content.add(runAdditionalContentPreset())
        return renderBlock(listOf(doc, "public interface ${model.name} {", indent(renderBlock(content)), "}"))
    }

    public fun runDiscriminatorGetterPreset(): String =
        runPreset({ it.discriminatorGetter }) { PresetArgs(model, inputModel, renderer, it) }
}

private fun getterName(sanitizedName: String, options: JavaOptions): String =
    if (options.modelType == JavaModelType.RECORD) {
        FormatHelpers.toCamelCase(sanitizedName)
    } else {
        "get${FormatHelpers.toPascalCase(sanitizedName)}"
    }

internal val JavaDefaultUnionPreset: JavaUnionPreset = JavaUnionPreset(
    self = { it.renderer.defaultSelf() },
    discriminatorGetter = { args ->
        val discriminator = args.model.options.discriminator
        val type = discriminator?.type
        if (discriminator == null || type.isNullOrEmpty()) {
            ""
        } else {
            val sanitizedName = FormatHelpers.replaceSpecialCharacters(
                discriminator.discriminator,
                ReplaceSpecialCharactersOptions(exclude = listOf(" ", "_"), separator = "_"),
            )
            "$type ${getterName(sanitizedName, args.renderer.options)}();"
        }
    },
)
