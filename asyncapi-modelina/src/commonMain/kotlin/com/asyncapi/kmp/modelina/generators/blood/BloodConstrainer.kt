@file:JvmName("BloodConstrainers")
@file:JvmMultifileClass

package com.asyncapi.kmp.modelina.generators.blood

import com.asyncapi.kmp.modelina.constrain.ConstantConstraint
import com.asyncapi.kmp.modelina.constrain.Constraints
import com.asyncapi.kmp.modelina.constrain.TypeMapping
import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModel
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName

internal const val BLOOD_ANY: String = "std.json.Value"
internal const val BLOOD_NUMBER: String = "std.json.Number"

/** The type of a value that has to be there: `null` is `.None`. A `std.json.Value` has its own `Null`. */
internal fun valueType(model: ConstrainedMetaModel): String =
    if (model.options.isNullable && model.type != BLOOD_ANY) "Option<${model.type}>" else model.type

public val BloodDefaultTypeMapping: BloodTypeMapping = TypeMapping(
    Object = { it.constrainedModel.name },
    Reference = { it.constrainedModel.name },
    Any = { BLOOD_ANY },
    Float = {
        when (it.constrainedModel.options.format) {
            "float", "single", "fp32", "f32", "float32" -> "f32"
            // The text of the number, digit by digit.
            "decimal" -> BLOOD_NUMBER
            else -> "f64"
        }
    },
    Integer = {
        when (it.constrainedModel.options.format) {
            "int8", "i8" -> "i8"
            "int16", "i16" -> "i16"
            "int32", "i32" -> "i32"
            "uint8", "u8" -> "u8"
            "uint16", "u16" -> "u16"
            "uint32", "u32" -> "u32"
            "uint64", "u64" -> "u64"
            else -> "i64"
        }
    },
    // Dates, UUIDs and binary data too: the std types write another text than the one they read (B3).
    String = { "str" },
    Boolean = { "bool" },
    Tuple = { it.constrainedModel.name },
    Array = { "Vec<${valueType(it.constrainedModel.valueModel)}>" },
    Enum = { it.constrainedModel.name },
    Union = { it.constrainedModel.name },
    Dictionary = { "Map<str, ${valueType(it.constrainedModel.value)}>" },
)

/** Blood constant constraint: a string `const` is an enum with one variant, other constants are not rendered (`null`). */
public fun bloodConstantConstraint(): ConstantConstraint<BloodOptions> = { null }

public val BloodDefaultConstraints: BloodConstraints = Constraints(
    enumKey = bloodEnumKeyConstraint(),
    enumValue = bloodEnumValueConstraint(),
    modelName = bloodModelNameConstraint(),
    propertyKey = bloodPropertyKeyConstraint(),
    constant = bloodConstantConstraint(),
)
