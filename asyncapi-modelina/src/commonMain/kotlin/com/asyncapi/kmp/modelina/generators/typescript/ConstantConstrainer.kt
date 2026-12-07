@file:JvmName("TypeScriptConstrainers")
@file:JvmMultifileClass

package com.asyncapi.kmp.modelina.generators.typescript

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

// Upstream: src/generators/typescript/constrainer/ConstantConstrainer.ts

/** `<type>.<key>` of the enum value whose raw value is the const (`===`: values by value, containers by identity). */
private fun constrainedEnumModelConstant(
    constrainedMetaModel: ConstrainedMetaModel,
    constrainedEnumModel: ConstrainedEnumModel,
    constOptions: ConstrainedConst,
): String? = constrainedEnumModel.values
    .firstOrNull { jsonValueEquals(it.originalInput, constOptions.originalInput) }
    ?.let { "${constrainedMetaModel.type}.${it.key}" }

/** Default TypeScript constant constraint: enum member reference or quoted string; `null` = no constant. */
public fun typeScriptConstantConstraint(): ConstantConstraint<TypeScriptOptions> = { context ->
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
