@file:JvmName("PhpConstrainers")
@file:JvmMultifileClass

package com.asyncapi.kmp.modelina.generators.php

import com.asyncapi.kmp.modelina.constrain.ConstantConstraint
import com.asyncapi.kmp.modelina.constrain.Constraints
import com.asyncapi.kmp.modelina.constrain.TypeMapping
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName

// Upstream: src/generators/php/PhpConstrainer.ts, src/generators/php/constrainer/ConstantConstrainer.ts

public val PhpDefaultTypeMapping: PhpTypeMapping = TypeMapping(
    //Returning name here because all object models have been split out
    Object = { it.constrainedModel.name },
    Reference = { it.constrainedModel.name },
    Any = { "mixed" },
    Float = { "float" },
    Integer = { "int" },
    String = { "string" },
    Boolean = { "bool" },
    Tuple = { "mixed" },
    Array = { "array" },
    //Returning name here because all enum models have been split out
    Enum = { it.constrainedModel.name },
    Union = { "mixed" },
    Dictionary = { "mixed" },
)

/** Default PHP constant constraint: PHP renders no constants (`null`). */
public fun phpConstantConstraint(): ConstantConstraint<PhpOptions> = { null }

public val PhpDefaultConstraints: PhpConstraints = Constraints(
    enumKey = phpEnumKeyConstraint(),
    enumValue = phpEnumValueConstraint(),
    modelName = phpModelNameConstraint(),
    propertyKey = phpPropertyKeyConstraint(),
    constant = phpConstantConstraint(),
)
