@file:JvmName("RustConstrainers")
@file:JvmMultifileClass

package com.asyncapi.kmp.modelina.generators.rust

import com.asyncapi.kmp.modelina.constrain.ConstantConstraint
import com.asyncapi.kmp.modelina.constrain.Constraints
import com.asyncapi.kmp.modelina.constrain.TypeMapping
import com.asyncapi.kmp.modelina.metamodel.ConstrainedAnyModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedArrayModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedDictionaryModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedFloatModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedReferenceModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedStringModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedTupleModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedUnionModel
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName

// Upstream: src/generators/rust/RustConstrainer.ts, src/generators/rust/constrainer/ConstantConstrainer.ts.
// `derive*`/`all*` (which Rust traits a model can derive): one `when` per trait over the contents ([allContents]).

/**
 * Whether every content of a container model derives a trait; `false` for non-containers. Enum values are the
 * JSON values (not models) and always derive, like upstream (its `instanceof` checks never match them).
 */
private fun allContents(model: ConstrainedMetaModel, derive: (ConstrainedMetaModel) -> Boolean): Boolean = when (model) {
    is ConstrainedUnionModel -> model.union.all(derive)
    is ConstrainedTupleModel -> model.tuple.all { derive(it.value) }
    is ConstrainedObjectModel -> model.properties.values.all { derive(it.property) }
    is ConstrainedArrayModel -> derive(model.valueModel)
    is ConstrainedEnumModel -> model.values.all { val value = it.value; value !is ConstrainedMetaModel || derive(value) }
    is ConstrainedDictionaryModel -> derive(model.value)
    else -> false
}

private fun isContainer(model: ConstrainedMetaModel): Boolean =
    model is ConstrainedUnionModel || model is ConstrainedTupleModel || model is ConstrainedEnumModel ||
        model is ConstrainedArrayModel || model is ConstrainedObjectModel

internal fun deriveHash(model: ConstrainedMetaModel): Boolean = when {
    // float primitives and std::collection::HashMap do not implement Hash trait
    model is ConstrainedDictionaryModel || model is ConstrainedFloatModel || model is ConstrainedAnyModel -> false
    // all contents implement Hash trait
    isContainer(model) -> allContents(model, ::deriveHash)
    else -> true
}

internal fun deriveCopy(model: ConstrainedMetaModel): Boolean = when {
    // serde_json::Value, HashMap, Box, and String do not implement copy
    model is ConstrainedAnyModel || model is ConstrainedDictionaryModel || model is ConstrainedReferenceModel ||
        model is ConstrainedStringModel -> false
    // all contents implement Copy trait
    isContainer(model) -> allContents(model, ::deriveCopy)
    else -> true
}

internal fun derivePartialEq(model: ConstrainedMetaModel): Boolean = when {
    model is ConstrainedAnyModel -> false
    // all contents implement PartialEq trait
    isContainer(model) || model is ConstrainedDictionaryModel -> allContents(model, ::derivePartialEq)
    else -> true
}

internal fun deriveEq(model: ConstrainedMetaModel): Boolean = when {
    !derivePartialEq(model) -> false
    model is ConstrainedFloatModel || model is ConstrainedAnyModel -> false
    // all contents implement Eq trait
    isContainer(model) || model is ConstrainedDictionaryModel -> allContents(model, ::deriveEq)
    else -> true
}

internal fun derivePartialOrd(model: ConstrainedMetaModel): Boolean = when {
    model is ConstrainedAnyModel || model is ConstrainedDictionaryModel -> false
    // all contents implement PartialOrd trait
    isContainer(model) -> allContents(model, ::derivePartialOrd)
    else -> true
}

internal fun deriveOrd(model: ConstrainedMetaModel): Boolean = when {
    !derivePartialOrd(model) -> false
    model is ConstrainedFloatModel || model is ConstrainedAnyModel || model is ConstrainedDictionaryModel -> false
    // all contents implement Ord trait
    isContainer(model) -> allContents(model, ::deriveOrd)
    else -> true
}

/** Path prefix of a type from another model of the crate. */
internal fun cratePrefix(model: ConstrainedMetaModel): String = if (model is ConstrainedReferenceModel) "crate::" else ""

public val RustDefaultTypeMapping: RustTypeMapping = TypeMapping(
    Object = { it.constrainedModel.name },
    Reference = { it.constrainedModel.name },
    Any = { "serde_json::Value" },
    Float = {
        when (it.constrainedModel.options.format) {
            "fp32", "f32", "float32" -> "f32"
            else -> "f64"
        }
    },
    Integer = {
        when (it.constrainedModel.options.format) {
            "int8", "i8" -> "i8"
            "int16", "i16" -> "i16"
            "int32", "integer", "i32" -> "i32"
            "int64", "long", "i64" -> "i64"
            "int128", "i128" -> "i128"
            "uint8", "u8" -> "u8"
            "uint16", "u16" -> "u16"
            "uint32", "u32" -> "u32"
            "uint64", "u64" -> "u64"
            "uint128", "u128" -> "u128"
            else -> "i32"
        }
    },
    String = {
        when (it.constrainedModel.options.format) {
            "bytes", "bytes[]", "binary" -> "Vec<u8>"
            else -> "String"
        }
    },
    Boolean = { "bool" },
    Tuple = { it.constrainedModel.name },
    Array = {
        val valueModel = it.constrainedModel.valueModel
        // QUIRK Q111 (fixed): upstream upper-cases the first letter of the item type (`Vec<Bool>`, `Vec<I32>`).
        "Vec<${cratePrefix(valueModel)}${valueModel.type}>"
    },
    Enum = { it.constrainedModel.name },
    Union = { it.constrainedModel.name },
    Dictionary = {
        val model = it.constrainedModel
        "std::collections::HashMap<${cratePrefix(model.key)}${model.key.type}, ${cratePrefix(model.value)}${model.value.type}>"
    },
)

/** Default Rust constant constraint: Rust renders no constants (`null`). */
public fun rustConstantConstraint(): ConstantConstraint<RustOptions> = { null }

public val RustDefaultConstraints: RustConstraints = Constraints(
    enumKey = rustEnumKeyConstraint(),
    enumValue = rustEnumValueConstraint(),
    modelName = rustModelNameConstraint(),
    propertyKey = rustPropertyKeyConstraint(),
    constant = rustConstantConstraint(),
)
