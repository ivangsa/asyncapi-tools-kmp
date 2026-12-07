@file:JvmName("PythonConstrainers")
@file:JvmMultifileClass

package com.asyncapi.kmp.modelina.generators.python

import com.asyncapi.kmp.modelina.constrain.ConstantConstraint
import com.asyncapi.kmp.modelina.constrain.Constraints
import com.asyncapi.kmp.modelina.constrain.TypeMapping
import com.asyncapi.kmp.modelina.jscompat.jsToString
import com.asyncapi.kmp.modelina.jscompat.jsonValueEquals
import com.asyncapi.kmp.modelina.metamodel.ConstrainedConst
import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedReferenceModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedStringModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedUnionModel
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName

// Upstream: src/generators/python/PythonConstrainer.ts, src/generators/python/constrainer/ConstantConstrainer.ts

/**
 * `Union[...]` of the unique member types (supports Python < 3.10). With the Pydantic preset, a union with a
 * discriminator whose first member references an object having the discriminator property becomes
 * `Annotated[Union[...], Field(discriminator='<property>')]`.
 */
private fun unionType(model: ConstrainedUnionModel, options: PythonOptions, dependencyManager: PythonDependencyManager): String {
    dependencyManager.addDependency("from typing import Union")
    val union = "Union[${model.union.map { it.type }.distinct().joinToString(", ")}]"
    val discriminator = model.options.discriminator?.discriminator
    if (discriminator == null || options.presets.none { it === PythonPydanticPreset }) return union
    val ref = (model.union.firstOrNull() as? ConstrainedReferenceModel)?.ref as? ConstrainedObjectModel ?: return union
    val property = ref.properties.values.firstOrNull { it.unconstrainedPropertyName == discriminator } ?: return union
    dependencyManager.addDependency("from typing import Annotated")
    return "Annotated[$union, Field(discriminator='${property.propertyName}')]"
}

public val PythonDefaultTypeMapping: PythonTypeMapping = TypeMapping(
    //Returning name here because all object models have been split out
    Object = { it.constrainedModel.name },
    Reference = { it.constrainedModel.name },
    Any = {
        it.dependencyManager.addDependency("from typing import Any")
        "Any"
    },
    Float = { "float" },
    Integer = { "int" },
    String = { "str" },
    Boolean = { "bool" },
    Tuple = { context -> "tuple[${context.constrainedModel.tuple.joinToString(", ") { it.value.type }}]" },
    Array = {
        it.dependencyManager.addDependency("from typing import List")
        "List[${it.constrainedModel.valueModel.type}]"
    },
    //Returning name here because all enum models have been split out
    Enum = { it.constrainedModel.name },
    Union = { unionType(it.constrainedModel, it.options, it.dependencyManager) },
    Dictionary = { "dict[${it.constrainedModel.key.type}, ${it.constrainedModel.value.type}]" },
)

/** `<type>.<key>` of the enum value whose raw value is the const. */
private fun constrainedEnumModelConstant(
    constrainedMetaModel: ConstrainedMetaModel,
    constrainedEnumModel: ConstrainedEnumModel,
    constOptions: ConstrainedConst,
): String? = constrainedEnumModel.values
    .firstOrNull { jsonValueEquals(it.originalInput, constOptions.originalInput) }
    ?.let { "${constrainedMetaModel.type}.${it.key}" }

/** Default Python constant constraint: enum member reference or single-quoted string; `null` = no constant. */
public fun pythonConstantConstraint(): ConstantConstraint<PythonOptions> = { context ->
    val model = context.constrainedMetaModel
    val constOptions = model.options.const
    when {
        constOptions == null -> null
        model is ConstrainedReferenceModel && model.ref is ConstrainedEnumModel ->
            constrainedEnumModelConstant(model, model.ref as ConstrainedEnumModel, constOptions)
        model is ConstrainedEnumModel -> constrainedEnumModelConstant(model, model, constOptions)
        model is ConstrainedStringModel -> "'${jsToString(constOptions.originalInput)}'"
        else -> null
    }
}

public val PythonDefaultConstraints: PythonConstraints = Constraints(
    enumKey = pythonEnumKeyConstraint(),
    enumValue = pythonEnumValueConstraint(),
    modelName = pythonModelNameConstraint(),
    propertyKey = pythonPropertyKeyConstraint(),
    constant = pythonConstantConstraint(),
)
