package com.asyncapi.kmp.modelina.metamodel

import kotlin.jvm.JvmOverloads

// Upstream: src/models/MetaModel.ts
// Sealed hierarchy (D20): exhaustive `when` in constrain/split/type mapping. Graph nodes: identity only (rule 7).

/** `const` of a model: the raw input value. */
public class ConstOption(
    public var originalInput: Any?,
)

/** Discriminator property name of a model. */
public class DiscriminatorOption(
    public var discriminator: String,
)

/** Plain mutable class, not a data class: holds graph references. */
public class MetaModelOptions @JvmOverloads constructor(
    public var const: ConstOption? = null,
    public var discriminator: DiscriminatorOption? = null,
    public var isNullable: Boolean = false,
    public var format: String? = null,
    public var extend: MutableList<MetaModel>? = null,
    public var isExtended: Boolean = false,
)

/** Upstream `serializationType: 'unwrap' | 'normal'`. */
public enum class DictionarySerialization { NORMAL, UNWRAP }

public sealed class MetaModel(
    public var name: String,
    public val originalInput: Any?,
    public val options: MetaModelOptions,
)

public class ReferenceModel(
    name: String,
    originalInput: Any?,
    options: MetaModelOptions,
    public var ref: MetaModel,
) : MetaModel(name, originalInput, options)

public class AnyModel(name: String, originalInput: Any?, options: MetaModelOptions) :
    MetaModel(name, originalInput, options)

public class FloatModel(name: String, originalInput: Any?, options: MetaModelOptions) :
    MetaModel(name, originalInput, options)

public class IntegerModel(name: String, originalInput: Any?, options: MetaModelOptions) :
    MetaModel(name, originalInput, options)

public class StringModel(name: String, originalInput: Any?, options: MetaModelOptions) :
    MetaModel(name, originalInput, options)

public class BooleanModel(name: String, originalInput: Any?, options: MetaModelOptions) :
    MetaModel(name, originalInput, options)

public class TupleValueModel(
    public var index: Int,
    public var value: MetaModel,
)

public class TupleModel(
    name: String,
    originalInput: Any?,
    options: MetaModelOptions,
    public var tuple: MutableList<TupleValueModel>,
) : MetaModel(name, originalInput, options)

public class ObjectPropertyModel(
    public var propertyName: String,
    public var required: Boolean,
    public var property: MetaModel,
)

public class ObjectModel(
    name: String,
    originalInput: Any?,
    options: MetaModelOptions,
    public var properties: MutableMap<String, ObjectPropertyModel>,
) : MetaModel(name, originalInput, options)

public class ArrayModel(
    name: String,
    originalInput: Any?,
    options: MetaModelOptions,
    public var valueModel: MetaModel,
) : MetaModel(name, originalInput, options)

public class UnionModel(
    name: String,
    originalInput: Any?,
    options: MetaModelOptions,
    public var union: MutableList<MetaModel>,
) : MetaModel(name, originalInput, options)

public class EnumValueModel(
    public var key: String,
    public var value: Any?,
)

public class EnumModel(
    name: String,
    originalInput: Any?,
    options: MetaModelOptions,
    public var values: MutableList<EnumValueModel>,
) : MetaModel(name, originalInput, options)

public class DictionaryModel @JvmOverloads constructor(
    name: String,
    originalInput: Any?,
    options: MetaModelOptions,
    public var key: MetaModel,
    public var value: MetaModel,
    public var serializationType: DictionarySerialization = DictionarySerialization.NORMAL,
) : MetaModel(name, originalInput, options)
