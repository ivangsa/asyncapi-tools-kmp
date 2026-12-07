@file:JvmName("GoConstrainers")
@file:JvmMultifileClass

package com.asyncapi.kmp.modelina.generators.go

import com.asyncapi.kmp.modelina.constrain.ConstantConstraint
import com.asyncapi.kmp.modelina.constrain.Constraints
import com.asyncapi.kmp.modelina.constrain.TypeContext
import com.asyncapi.kmp.modelina.constrain.TypeMapping
import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModel
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName

// Upstream: src/generators/go/GoConstrainer.ts, src/generators/go/constrainer/ConstantConstrainer.ts

/** [type], or [pointerType] for a nullable model that is not a required property. */
private fun nullableType(context: TypeContext<ConstrainedMetaModel, *, *>, pointerType: String, type: String): String {
    val required = context.partOfProperty?.required ?: false
    return if (context.constrainedModel.options.isNullable && !required) pointerType else type
}

public val GoDefaultTypeMapping: GoTypeMapping = TypeMapping(
    Object = { it.constrainedModel.name },
    Reference = { it.constrainedModel.name },
    Any = { "interface{}" },
    Float = { nullableType(it, "*float64", "float64") },
    Integer = { nullableType(it, "*int", "int") },
    String = { nullableType(it, "*string", "string") },
    Boolean = { nullableType(it, "*bool", "bool") },
    //Because Go have no notion of tuples (and no custom implementation), we have to render it as a list of any value.
    Tuple = { "[]interface{}" },
    Array = { "[]${it.constrainedModel.valueModel.type}" },
    Enum = { it.constrainedModel.name },
    // Unions are rendered as their own struct/interface.
    Union = { it.constrainedModel.name },
    Dictionary = { "map[${it.constrainedModel.key.type}]${it.constrainedModel.value.type}" },
)

/** Default Go constant constraint: Go renders no constants (`null`). */
public fun goConstantConstraint(): ConstantConstraint<GoOptions> = { null }

public val GoDefaultConstraints: GoConstraints = Constraints(
    enumKey = goEnumKeyConstraint(),
    enumValue = goEnumValueConstraint(),
    modelName = goModelNameConstraint(),
    propertyKey = goPropertyKeyConstraint(),
    constant = goConstantConstraint(),
)
