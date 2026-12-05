package com.asyncapi.kmp.modelina.metamodel

// Port of `models/MetaModel.ts`.
// TS interfaces/object literals -> open classes with mutable nullable props (null = JS undefined/absent).

open class MetaModelOptionsConst(
    var originalInput: Any?,
)

open class MetaModelOptionsDiscriminator(
    var discriminator: String,
)

/**
 * Upstream declares `isNullable?: boolean = false`, but every upstream site builds options as an
 * object literal (`{}`), never `new MetaModelOptions()`, so the initializer never applies: default `null`.
 */
open class MetaModelOptions(
    var const: MetaModelOptionsConst? = null,
    var discriminator: MetaModelOptionsDiscriminator? = null,
    var isNullable: Boolean? = null,
    var format: String? = null,
    var extend: MutableList<MetaModel>? = null,
    var isExtended: Boolean? = null,
)

open class MetaModel(
    var name: String,
    var originalInput: Any?,
    options: MetaModelOptions,
) {
    open val options: MetaModelOptions = options
}

open class ReferenceModel(
    name: String,
    originalInput: Any?,
    options: MetaModelOptions,
    var ref: MetaModel,
) : MetaModel(name, originalInput, options)

open class AnyModel(name: String, originalInput: Any?, options: MetaModelOptions) :
    MetaModel(name, originalInput, options)

open class FloatModel(name: String, originalInput: Any?, options: MetaModelOptions) :
    MetaModel(name, originalInput, options)

open class IntegerModel(name: String, originalInput: Any?, options: MetaModelOptions) :
    MetaModel(name, originalInput, options)

open class StringModel(name: String, originalInput: Any?, options: MetaModelOptions) :
    MetaModel(name, originalInput, options)

open class BooleanModel(name: String, originalInput: Any?, options: MetaModelOptions) :
    MetaModel(name, originalInput, options)

open class TupleValueModel(
    var index: Int,
    var value: MetaModel,
)

open class TupleModel(
    name: String,
    originalInput: Any?,
    options: MetaModelOptions,
    var tuple: MutableList<TupleValueModel>,
) : MetaModel(name, originalInput, options)

open class ObjectPropertyModel(
    var propertyName: String,
    var required: Boolean,
    var property: MetaModel,
)

open class ObjectModel(
    name: String,
    originalInput: Any?,
    options: MetaModelOptions,
    var properties: MutableMap<String, ObjectPropertyModel>,
) : MetaModel(name, originalInput, options)

open class ArrayModel(
    name: String,
    originalInput: Any?,
    options: MetaModelOptions,
    var valueModel: MetaModel,
) : MetaModel(name, originalInput, options)

open class UnionModel(
    name: String,
    originalInput: Any?,
    options: MetaModelOptions,
    var union: MutableList<MetaModel>,
) : MetaModel(name, originalInput, options)

open class EnumValueModel(
    var key: String,
    var value: Any?,
)

open class EnumModel(
    name: String,
    originalInput: Any?,
    options: MetaModelOptions,
    var values: MutableList<EnumValueModel>,
) : MetaModel(name, originalInput, options)

/** [serializationType]: `"unwrap"` | `"normal"`. */
open class DictionaryModel(
    name: String,
    originalInput: Any?,
    options: MetaModelOptions,
    var key: MetaModel,
    var value: MetaModel,
    var serializationType: String = "normal",
) : MetaModel(name, originalInput, options)
