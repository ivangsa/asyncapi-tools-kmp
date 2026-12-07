@file:JvmName("JavaConstrainers")
@file:JvmMultifileClass

package com.asyncapi.kmp.modelina.generators.java

import com.asyncapi.kmp.modelina.constrain.ConstantConstraint
import com.asyncapi.kmp.modelina.jscompat.jsToString
import com.asyncapi.kmp.modelina.jscompat.jsonValueEquals
import com.asyncapi.kmp.modelina.metamodel.ConstrainedConst
import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedReferenceModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedStringModel
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName

// Upstream: src/generators/java/constrainer/ConstantConstrainer.ts

/** `<type>.<key>` of the enum value whose raw value is the const (`===`: values by value, containers by identity). */
private fun constrainedEnumModelConstant(
    constrainedMetaModel: ConstrainedMetaModel,
    constrainedEnumModel: ConstrainedEnumModel,
    constOptions: ConstrainedConst,
): String? = constrainedEnumModel.values
    .firstOrNull { jsonValueEquals(it.originalInput, constOptions.originalInput) }
    ?.let { "${constrainedMetaModel.type}.${it.key}" }

/** Default Java constant constraint: enum member reference or string literal; `null` = no constant. */
public fun javaConstantConstraint(): ConstantConstraint<JavaOptions> = { context ->
    val model = context.constrainedMetaModel
    val constOptions = model.options.const
    when {
        constOptions == null -> null
        model is ConstrainedReferenceModel && model.ref is ConstrainedEnumModel ->
            constrainedEnumModelConstant(model, model.ref as ConstrainedEnumModel, constOptions)
        model is ConstrainedEnumModel -> constrainedEnumModelConstant(model, model, constOptions)
        model is ConstrainedStringModel -> javaStringLiteral(jsToString(constOptions.originalInput))
        else -> null
    }
}
