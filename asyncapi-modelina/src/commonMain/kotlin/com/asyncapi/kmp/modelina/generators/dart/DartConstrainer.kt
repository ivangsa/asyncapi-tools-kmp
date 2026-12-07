@file:JvmName("DartConstrainers")
@file:JvmMultifileClass

package com.asyncapi.kmp.modelina.generators.dart

import com.asyncapi.kmp.modelina.constrain.ConstantConstraint
import com.asyncapi.kmp.modelina.constrain.Constraints
import com.asyncapi.kmp.modelina.constrain.TypeMapping
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName

// Upstream: src/generators/dart/DartConstrainer.ts, src/generators/dart/constrainer/ConstantConstrainer.ts

public val DartDefaultTypeMapping: DartTypeMapping = TypeMapping(
    Object = { it.constrainedModel.name },
    Reference = { it.constrainedModel.name },
    Any = { "Object" },
    Float = { "double" },
    Integer = { "int" },
    String = {
        when ((it.constrainedModel.originalInput as? Map<*, *>)?.get("format")) {
            "date", "time", "dateTime", "date-time" -> "DateTime"
            "binary" -> "byte[]"
            else -> "String"
        }
    },
    Boolean = { "bool" },
    //Since Dart dont support tuples, lets use the most generic type
    Tuple = { "List<Object>" },
    Array = { "List<${it.constrainedModel.valueModel.type}>" },
    Enum = { it.constrainedModel.name },
    Union = { "Object" },
    Dictionary = { "Map<${it.constrainedModel.key.type}, ${it.constrainedModel.value.type}>" },
)

/** Default Dart constant constraint: Dart models render no constants. */
public fun dartConstantConstraint(): ConstantConstraint<DartOptions> = { null }

public val DartDefaultConstraints: DartConstraints = Constraints(
    enumKey = dartEnumKeyConstraint(),
    enumValue = dartEnumValueConstraint(),
    modelName = dartModelNameConstraint(),
    propertyKey = dartPropertyKeyConstraint(),
    constant = dartConstantConstraint(),
)
