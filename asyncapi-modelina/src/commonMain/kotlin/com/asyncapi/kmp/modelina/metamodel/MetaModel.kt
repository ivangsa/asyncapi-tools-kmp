package com.asyncapi.kmp.modelina.metamodel

// Upstream: src/models/MetaModel.ts
// Sealed hierarchy (D20): exhaustive `when` in constrain/split/type mapping. Graph nodes: identity only (rule 7).

/** `const` of a model: the raw input value. */
class ConstOption(
    var originalInput: Any?,
)

/** Discriminator property name of a model. */
class DiscriminatorOption(
    var discriminator: String,
)

/** Plain mutable class, not a data class: holds graph references. */
class MetaModelOptions(
    var const: ConstOption? = null,
    var discriminator: DiscriminatorOption? = null,
    var isNullable: Boolean = false,
    var format: String? = null,
    var extend: MutableList<MetaModel>? = null,
    var isExtended: Boolean = false,
)

/** Upstream `serializationType: 'unwrap' | 'normal'`. */
enum class DictionarySerialization { NORMAL, UNWRAP }

sealed class MetaModel(
    var name: String,
    val originalInput: Any?,
    val options: MetaModelOptions,
)

class ReferenceModel(
    name: String,
    originalInput: Any?,
    options: MetaModelOptions,
    var ref: MetaModel,
) : MetaModel(name, originalInput, options)

class AnyModel(name: String, originalInput: Any?, options: MetaModelOptions) :
    MetaModel(name, originalInput, options)

class FloatModel(name: String, originalInput: Any?, options: MetaModelOptions) :
    MetaModel(name, originalInput, options)

class IntegerModel(name: String, originalInput: Any?, options: MetaModelOptions) :
    MetaModel(name, originalInput, options)

class StringModel(name: String, originalInput: Any?, options: MetaModelOptions) :
    MetaModel(name, originalInput, options)

class BooleanModel(name: String, originalInput: Any?, options: MetaModelOptions) :
    MetaModel(name, originalInput, options)

class TupleValueModel(
    var index: Int,
    var value: MetaModel,
)

class TupleModel(
    name: String,
    originalInput: Any?,
    options: MetaModelOptions,
    var tuple: MutableList<TupleValueModel>,
) : MetaModel(name, originalInput, options)

class ObjectPropertyModel(
    var propertyName: String,
    var required: Boolean,
    var property: MetaModel,
)

class ObjectModel(
    name: String,
    originalInput: Any?,
    options: MetaModelOptions,
    var properties: MutableMap<String, ObjectPropertyModel>,
) : MetaModel(name, originalInput, options)

class ArrayModel(
    name: String,
    originalInput: Any?,
    options: MetaModelOptions,
    var valueModel: MetaModel,
) : MetaModel(name, originalInput, options)

class UnionModel(
    name: String,
    originalInput: Any?,
    options: MetaModelOptions,
    var union: MutableList<MetaModel>,
) : MetaModel(name, originalInput, options)

class EnumValueModel(
    var key: String,
    var value: Any?,
)

class EnumModel(
    name: String,
    originalInput: Any?,
    options: MetaModelOptions,
    var values: MutableList<EnumValueModel>,
) : MetaModel(name, originalInput, options)

class DictionaryModel(
    name: String,
    originalInput: Any?,
    options: MetaModelOptions,
    var key: MetaModel,
    var value: MetaModel,
    var serializationType: DictionarySerialization = DictionarySerialization.NORMAL,
) : MetaModel(name, originalInput, options)
