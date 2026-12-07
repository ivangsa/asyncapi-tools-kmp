@file:JvmName("JavaScriptConstrainers")
@file:JvmMultifileClass

package com.asyncapi.kmp.modelina.generators.javascript

import com.asyncapi.kmp.modelina.constrain.EnumKeyConstraint
import com.asyncapi.kmp.modelina.constrain.EnumValueConstraint
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName

// Upstream: src/generators/javascript/constrainer/EnumConstrainer.ts
// Enums for JS do not have any constraints because we never render anything specific for enums.

/** JavaScript enum key constraint: the key as is. Upstream: `defaultEnumKeyConstraints`. */
public fun javaScriptEnumKeyConstraint(): EnumKeyConstraint<JavaScriptOptions> = { it.enumKey }

/** JavaScript enum value constraint: the value as is. Upstream: `defaultEnumValueConstraints`. */
public fun javaScriptEnumValueConstraint(): EnumValueConstraint<JavaScriptOptions> = { it.enumValue }
