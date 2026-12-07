@file:JvmName("JavaScriptConstrainers")
@file:JvmMultifileClass

package com.asyncapi.kmp.modelina.generators.javascript

import com.asyncapi.kmp.modelina.constrain.ConstantConstraint
import com.asyncapi.kmp.modelina.constrain.Constraints
import com.asyncapi.kmp.modelina.constrain.TypeMapping
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName

// Upstream: src/generators/javascript/JavaScriptConstrainer.ts, src/generators/javascript/constrainer/ConstantConstrainer.ts

/** JavaScript is untyped: every type renders `""`. */
public val JavaScriptDefaultTypeMapping: JavaScriptTypeMapping = TypeMapping(
    Object = { "" },
    Reference = { "" },
    Any = { "" },
    Float = { "" },
    Integer = { "" },
    String = { "" },
    Boolean = { "" },
    Tuple = { "" },
    Array = { "" },
    Enum = { "" },
    Union = { "" },
    Dictionary = { "" },
)

/** Default JavaScript constant constraint: no constants rendered (`null`). */
public fun javaScriptConstantConstraint(): ConstantConstraint<JavaScriptOptions> = { null }

public val JavaScriptDefaultConstraints: JavaScriptConstraints = Constraints(
    enumKey = javaScriptEnumKeyConstraint(),
    enumValue = javaScriptEnumValueConstraint(),
    modelName = javaScriptModelNameConstraint(),
    propertyKey = javaScriptPropertyKeyConstraint(),
    constant = javaScriptConstantConstraint(),
)
