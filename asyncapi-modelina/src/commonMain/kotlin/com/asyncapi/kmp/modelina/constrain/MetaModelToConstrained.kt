package com.asyncapi.kmp.modelina.constrain

import com.asyncapi.kmp.modelina.metamodel.AnyModel
import com.asyncapi.kmp.modelina.metamodel.ArrayModel
import com.asyncapi.kmp.modelina.metamodel.BooleanModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedAnyModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedArrayModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedBooleanModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedConst
import com.asyncapi.kmp.modelina.metamodel.ConstrainedDiscriminator
import com.asyncapi.kmp.modelina.metamodel.ConstrainedDictionaryModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumValueModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedFloatModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedIntegerModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModelOptions
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectPropertyModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedReferenceModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedStringModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedTupleModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedTupleValueModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedUnionModel
import com.asyncapi.kmp.modelina.metamodel.DictionaryModel
import com.asyncapi.kmp.modelina.metamodel.EnumModel
import com.asyncapi.kmp.modelina.metamodel.EnumValueModel
import com.asyncapi.kmp.modelina.metamodel.FloatModel
import com.asyncapi.kmp.modelina.metamodel.IntegerModel
import com.asyncapi.kmp.modelina.metamodel.MetaModel
import com.asyncapi.kmp.modelina.metamodel.ObjectModel
import com.asyncapi.kmp.modelina.metamodel.ObjectPropertyModel
import com.asyncapi.kmp.modelina.metamodel.ReferenceModel
import com.asyncapi.kmp.modelina.metamodel.StringModel
import com.asyncapi.kmp.modelina.metamodel.TupleModel
import com.asyncapi.kmp.modelina.metamodel.UnionModel
import com.asyncapi.kmp.modelina.render.AbstractDependencyManager
import com.asyncapi.kmp.modelina.util.IdentityMap
import kotlin.jvm.JvmOverloads

// Port of `helpers/MetaModelToConstrained.ts`.
// Upstream declares ConstrainContext, the *Context/*Constraint types and Constraints twice (here and in
// ConstrainHelpers.ts, identical); Kotlin cannot, so they live here only. They are public because
// upstream exports them through ConstrainHelpers.ts.
// TS object-literal types -> classes (no data classes: they hold model graphs, rule 7); `{ ...context, x }`
// -> explicit copies. `dependencyManager: undefined as never` in upstream specs -> nullable bound.
// Function types -> typealiases of Kotlin function types.

internal class ConstrainContext<Options, out M : MetaModel, DependencyManager : AbstractDependencyManager?>(
    val partOfProperty: ConstrainedObjectPropertyModel? = null,
    val metaModel: M,
    val constrainedName: String,
    val options: Options,
    val dependencyManager: DependencyManager,
)

public class EnumKeyContext<Options>(
    public val enumKey: String,
    public val constrainedEnumModel: ConstrainedEnumModel,
    public val enumModel: EnumModel,
    public val options: Options,
)
public typealias EnumKeyConstraint<Options> = (context: EnumKeyContext<Options>) -> String

public class EnumValueContext<Options>(
    public val enumValue: Any?,
    public val constrainedEnumModel: ConstrainedEnumModel,
    public val enumModel: EnumModel,
    public val options: Options,
)
public typealias EnumValueConstraint<Options> = (context: EnumValueContext<Options>) -> Any?

public class ModelNameContext<Options>(
    public val modelName: String,
    public val options: Options,
)
public typealias ModelNameConstraint<Options> = (context: ModelNameContext<Options>) -> String

public class PropertyKeyContext<Options>(
    public val constrainedObjectPropertyModel: ConstrainedObjectPropertyModel,
    public val objectPropertyModel: ObjectPropertyModel,
    public val constrainedObjectModel: ConstrainedObjectModel,
    public val objectModel: ObjectModel,
    public val options: Options,
)
public typealias PropertyKeyConstraint<Options> = (context: PropertyKeyContext<Options>) -> String

public class ConstantContext<Options>(
    public val constrainedMetaModel: ConstrainedMetaModel,
    public val options: Options,
)
public typealias ConstantConstraint<Options> = (context: ConstantContext<Options>) -> Any?

/** TS interface used as an object literal (spread/overridden): Kotlin class with [copy]. */
public open class Constraints<Options>(
    public val enumKey: EnumKeyConstraint<Options>,
    public val enumValue: EnumValueConstraint<Options>,
    public val modelName: ModelNameConstraint<Options>,
    public val propertyKey: PropertyKeyConstraint<Options>,
    public val constant: ConstantConstraint<Options>,
) {
    /** `{ ...constraints, x }`. */
    @JvmOverloads
    public fun copy(
        enumKey: EnumKeyConstraint<Options> = this.enumKey,
        enumValue: EnumValueConstraint<Options> = this.enumValue,
        modelName: ModelNameConstraint<Options> = this.modelName,
        propertyKey: PropertyKeyConstraint<Options> = this.propertyKey,
        constant: ConstantConstraint<Options> = this.constant,
    ): Constraints<Options> = Constraints(enumKey, enumValue, modelName, propertyKey, constant)

    /** Java: a [Builder] pre-filled with these constraints (e.g. a language's defaults), to override some. */
    public fun toBuilder(): Builder<Options> = Builder(this)

    /** Fluent builder for Java callers (Kotlin: use [copy] with named arguments). Start from [toBuilder]. */
    public class Builder<Options> internal constructor(private var built: Constraints<Options>) {
        public fun enumKey(enumKey: EnumKeyConstraint<Options>): Builder<Options> =
            apply { built = built.copy(enumKey = enumKey) }
        public fun enumValue(enumValue: EnumValueConstraint<Options>): Builder<Options> =
            apply { built = built.copy(enumValue = enumValue) }
        public fun modelName(modelName: ModelNameConstraint<Options>): Builder<Options> =
            apply { built = built.copy(modelName = modelName) }
        public fun propertyKey(propertyKey: PropertyKeyConstraint<Options>): Builder<Options> =
            apply { built = built.copy(propertyKey = propertyKey) }
        public fun constant(constant: ConstantConstraint<Options>): Builder<Options> =
            apply { built = built.copy(constant = constant) }
        public fun build(): Constraints<Options> = built
    }
}

/** `{ ...context, metaModel, partOfProperty, constrainedName }`. */
private fun <Options, N : MetaModel, DependencyManager : AbstractDependencyManager?> ConstrainContext<Options, *, DependencyManager>.with(
    metaModel: N,
    partOfProperty: ConstrainedObjectPropertyModel? = this.partOfProperty,
    constrainedName: String = this.constrainedName,
): ConstrainContext<Options, N, DependencyManager> =
    ConstrainContext(partOfProperty, metaModel, constrainedName, options, dependencyManager)

private val placeHolderConstrainedObject = ConstrainedAnyModel("", null, ConstrainedMetaModelOptions(), "")

private fun getConstrainedMetaModelOptions(metaModel: MetaModel): ConstrainedMetaModelOptions {
    val options = ConstrainedMetaModelOptions()

    options.const = metaModel.options.const?.let { ConstrainedConst(it.originalInput) }
    options.isNullable = metaModel.options.isNullable
    options.discriminator = metaModel.options.discriminator?.let { ConstrainedDiscriminator(it.discriminator) }
    options.format = metaModel.options.format
    options.isExtended = metaModel.options.isExtended

    return options
}

private fun <Options, DependencyManager : AbstractDependencyManager?> referenceModelFactory(
    constrainRules: Constraints<Options>,
    context: ConstrainContext<Options, ReferenceModel, DependencyManager>,
    alreadySeenModels: IdentityMap<MetaModel, ConstrainedMetaModel>,
): ConstrainedReferenceModel {
    val constrainedModel = ConstrainedReferenceModel(
        context.constrainedName,
        context.metaModel.originalInput,
        getConstrainedMetaModelOptions(context.metaModel),
        "",
        placeHolderConstrainedObject,
    )
    alreadySeenModels[context.metaModel] = constrainedModel

    val constrainedRefModel = metaModelFactory(
        constrainRules,
        context.with(metaModel = context.metaModel.ref, partOfProperty = null),
        alreadySeenModels,
    )
    constrainedModel.ref = constrainedRefModel

    return constrainedModel
}

private fun <Options, DependencyManager : AbstractDependencyManager?> anyModelFactory(
    context: ConstrainContext<Options, AnyModel, DependencyManager>,
): ConstrainedAnyModel = ConstrainedAnyModel(
    context.constrainedName,
    context.metaModel.originalInput,
    getConstrainedMetaModelOptions(context.metaModel),
    "",
)

private fun <Options, DependencyManager : AbstractDependencyManager?> floatModelFactory(
    context: ConstrainContext<Options, FloatModel, DependencyManager>,
): ConstrainedFloatModel = ConstrainedFloatModel(
    context.constrainedName,
    context.metaModel.originalInput,
    getConstrainedMetaModelOptions(context.metaModel),
    "",
)

private fun <Options, DependencyManager : AbstractDependencyManager?> integerModelFactory(
    context: ConstrainContext<Options, IntegerModel, DependencyManager>,
): ConstrainedIntegerModel = ConstrainedIntegerModel(
    context.constrainedName,
    context.metaModel.originalInput,
    getConstrainedMetaModelOptions(context.metaModel),
    "",
)

private fun <Options, DependencyManager : AbstractDependencyManager?> stringModelFactory(
    context: ConstrainContext<Options, StringModel, DependencyManager>,
): ConstrainedStringModel = ConstrainedStringModel(
    context.constrainedName,
    context.metaModel.originalInput,
    getConstrainedMetaModelOptions(context.metaModel),
    "",
)

private fun <Options, DependencyManager : AbstractDependencyManager?> booleanModelFactory(
    context: ConstrainContext<Options, BooleanModel, DependencyManager>,
): ConstrainedBooleanModel = ConstrainedBooleanModel(
    context.constrainedName,
    context.metaModel.originalInput,
    getConstrainedMetaModelOptions(context.metaModel),
    "",
)

private fun <Options, DependencyManager : AbstractDependencyManager?> tupleModelFactory(
    constrainRules: Constraints<Options>,
    context: ConstrainContext<Options, TupleModel, DependencyManager>,
    alreadySeenModels: IdentityMap<MetaModel, ConstrainedMetaModel>,
): ConstrainedTupleModel {
    val constrainedModel = ConstrainedTupleModel(
        context.constrainedName,
        context.metaModel.originalInput,
        getConstrainedMetaModelOptions(context.metaModel),
        "",
        mutableListOf(),
    )
    alreadySeenModels[context.metaModel] = constrainedModel

    val constrainedTupleModels = context.metaModel.tuple.mapTo(ArrayList()) { tupleValue ->
        val tupleType = metaModelFactory(
            constrainRules,
            context.with(metaModel = tupleValue.value, partOfProperty = null),
            alreadySeenModels,
        )
        ConstrainedTupleValueModel(tupleValue.index, tupleType)
    }
    constrainedModel.tuple = constrainedTupleModels

    return constrainedModel
}

private fun <Options, DependencyManager : AbstractDependencyManager?> arrayModelFactory(
    constrainRules: Constraints<Options>,
    context: ConstrainContext<Options, ArrayModel, DependencyManager>,
    alreadySeenModels: IdentityMap<MetaModel, ConstrainedMetaModel>,
): ConstrainedArrayModel {
    val constrainedModel = ConstrainedArrayModel(
        context.constrainedName,
        context.metaModel.originalInput,
        getConstrainedMetaModelOptions(context.metaModel),
        "",
        placeHolderConstrainedObject,
    )
    alreadySeenModels[context.metaModel] = constrainedModel
    val constrainedValueModel = metaModelFactory(
        constrainRules,
        context.with(metaModel = context.metaModel.valueModel, partOfProperty = null),
        alreadySeenModels,
    )
    constrainedModel.valueModel = constrainedValueModel

    return constrainedModel
}

private fun <Options, DependencyManager : AbstractDependencyManager?> unionModelFactory(
    constrainRules: Constraints<Options>,
    context: ConstrainContext<Options, UnionModel, DependencyManager>,
    alreadySeenModels: IdentityMap<MetaModel, ConstrainedMetaModel>,
): ConstrainedUnionModel {
    val constrainedModel = ConstrainedUnionModel(
        context.constrainedName,
        context.metaModel.originalInput,
        getConstrainedMetaModelOptions(context.metaModel),
        "",
        mutableListOf(),
    )
    alreadySeenModels[context.metaModel] = constrainedModel

    val constrainedUnionModels = context.metaModel.union.mapTo(ArrayList()) { unionValue ->
        metaModelFactory(
            constrainRules,
            context.with(metaModel = unionValue, partOfProperty = null),
            alreadySeenModels,
        )
    }
    constrainedModel.union = constrainedUnionModels

    return constrainedModel
}

private fun <Options, DependencyManager : AbstractDependencyManager?> dictionaryModelFactory(
    constrainRules: Constraints<Options>,
    context: ConstrainContext<Options, DictionaryModel, DependencyManager>,
    alreadySeenModels: IdentityMap<MetaModel, ConstrainedMetaModel>,
): ConstrainedDictionaryModel {
    val constrainedModel = ConstrainedDictionaryModel(
        context.constrainedName,
        context.metaModel.originalInput,
        getConstrainedMetaModelOptions(context.metaModel),
        "",
        placeHolderConstrainedObject,
        placeHolderConstrainedObject,
        context.metaModel.serializationType,
    )
    alreadySeenModels[context.metaModel] = constrainedModel

    val keyModel = metaModelFactory(
        constrainRules,
        context.with(metaModel = context.metaModel.key, partOfProperty = null),
        alreadySeenModels,
    )
    constrainedModel.key = keyModel
    val valueModel = metaModelFactory(
        constrainRules,
        context.with(metaModel = context.metaModel.value, partOfProperty = null),
        alreadySeenModels,
    )
    constrainedModel.value = valueModel

    return constrainedModel
}

private fun <Options, DependencyManager : AbstractDependencyManager?> objectModelFactory(
    constrainRules: Constraints<Options>,
    context: ConstrainContext<Options, ObjectModel, DependencyManager>,
    alreadySeenModels: IdentityMap<MetaModel, ConstrainedMetaModel>,
): ConstrainedObjectModel {
    val options = getConstrainedMetaModelOptions(context.metaModel)

    val extendList = context.metaModel.options.extend
    if (!extendList.isNullOrEmpty()) {
        val extend = ArrayList<ConstrainedMetaModel>()
        options.extend = extend

        for (extendModel in extendList.toList()) {
            extend.add(
                metaModelFactory(
                    constrainRules,
                    context.with(metaModel = extendModel, partOfProperty = null),
                    alreadySeenModels,
                ),
            )
        }
    }

    val constrainedModel = ConstrainedObjectModel(
        context.constrainedName,
        context.metaModel.originalInput,
        options,
        "",
        LinkedHashMap(),
    )
    alreadySeenModels[context.metaModel] = constrainedModel

    for (propertyMetaModel in context.metaModel.properties.values.toList()) {
        val constrainedPropertyModel = ConstrainedObjectPropertyModel(
            "",
            propertyMetaModel.propertyName,
            propertyMetaModel.required,
            constrainedModel,
        )
        fun constrainKey(objectPropertyModel: ObjectPropertyModel): String = constrainRules.propertyKey(
            PropertyKeyContext(
                objectPropertyModel = objectPropertyModel,
                constrainedObjectPropertyModel = constrainedPropertyModel,
                constrainedObjectModel = constrainedModel,
                objectModel = context.metaModel,
                options = context.options,
            ),
        )
        var constrainedPropertyName = constrainKey(propertyMetaModel)
        // QUIRK Q180 (fixed): upstream assigns `properties[name]` even when an earlier property already constrained to
        // `name`, silently dropping it (`type` + `reserved_type` -> `reservedType`; `noDuplicateProperties` compares
        // against unformatted keys, unmanipulated keys are never checked). Ours: constrain `reserved_<key>` (again) until
        // unique; stops if the constraint ignores the key.
        var renamedKey = propertyMetaModel.propertyName
        while (constrainedPropertyName in constrainedModel.properties) {
            renamedKey = "reserved_$renamedKey"
            val next = constrainKey(ObjectPropertyModel(renamedKey, propertyMetaModel.required, propertyMetaModel.property))
            if (next == constrainedPropertyName) break
            constrainedPropertyName = next
        }
        constrainedPropertyModel.propertyName = constrainedPropertyName
        val constrainedProperty = metaModelFactory(
            constrainRules,
            context.with(metaModel = propertyMetaModel.property, partOfProperty = constrainedPropertyModel),
            alreadySeenModels,
        )
        constrainedPropertyModel.property = constrainedProperty

        constrainedModel.properties[constrainedPropertyName] = constrainedPropertyModel
    }
    return constrainedModel
}

private fun <Options, DependencyManager : AbstractDependencyManager?> enumModelFactory(
    constrainRules: Constraints<Options>,
    context: ConstrainContext<Options, EnumModel, DependencyManager>,
): ConstrainedEnumModel {
    val constrainedModel = ConstrainedEnumModel(
        context.constrainedName,
        context.metaModel.originalInput,
        getConstrainedMetaModelOptions(context.metaModel),
        "",
        mutableListOf(),
    )

    val enumValueToConstrainedEnumValueModel = { enumValue: EnumValueModel ->
        val constrainedEnumKey = constrainRules.enumKey(
            EnumKeyContext(
                enumKey = enumValue.key,
                enumModel = context.metaModel,
                constrainedEnumModel = constrainedModel,
                options = context.options,
            ),
        )
        val constrainedEnumValue = constrainRules.enumValue(
            EnumValueContext(
                enumValue = enumValue.value,
                enumModel = context.metaModel,
                constrainedEnumModel = constrainedModel,
                options = context.options,
            ),
        )
        ConstrainedEnumValueModel(constrainedEnumKey, constrainedEnumValue, enumValue.value)
    }

    for (enumValue in context.metaModel.values.toList()) {
        constrainedModel.values.add(enumValueToConstrainedEnumValueModel(enumValue))
    }

    return constrainedModel
}

internal fun <Options, DependencyManager : AbstractDependencyManager?> metaModelFactory(
    constrainRules: Constraints<Options>,
    context: ConstrainContext<Options, MetaModel, DependencyManager>,
    alreadySeenModels: IdentityMap<MetaModel, ConstrainedMetaModel> = IdentityMap(),
): ConstrainedMetaModel {
    if (alreadySeenModels.containsKey(context.metaModel)) {
        return alreadySeenModels[context.metaModel]!!
    }
    val constrainedName = constrainRules.modelName(
        ModelNameContext(modelName = context.metaModel.name, options = context.options),
    )
    val metaModel = context.metaModel
    fun rememberSimple(model: ConstrainedMetaModel) = model.also { alreadySeenModels[metaModel] = it }

    return when (metaModel) {
        is ObjectModel -> objectModelFactory(
            constrainRules,
            context.with(metaModel = metaModel, constrainedName = constrainedName),
            alreadySeenModels,
        )
        is ReferenceModel -> referenceModelFactory(
            constrainRules,
            context.with(metaModel = metaModel, constrainedName = constrainedName),
            alreadySeenModels,
        )
        is DictionaryModel -> dictionaryModelFactory(
            constrainRules,
            context.with(metaModel = metaModel, constrainedName = constrainedName),
            alreadySeenModels,
        )
        is TupleModel -> tupleModelFactory(
            constrainRules,
            context.with(metaModel = metaModel, constrainedName = constrainedName),
            alreadySeenModels,
        )
        is ArrayModel -> arrayModelFactory(
            constrainRules,
            context.with(metaModel = metaModel, constrainedName = constrainedName),
            alreadySeenModels,
        )
        is UnionModel -> unionModelFactory(
            constrainRules,
            context.with(metaModel = metaModel, constrainedName = constrainedName),
            alreadySeenModels,
        )
        // Simple models are those who does not have properties that can contain other MetaModels.
        is EnumModel -> rememberSimple(enumModelFactory(constrainRules, context.with(metaModel = metaModel, constrainedName = constrainedName)))
        is BooleanModel -> rememberSimple(booleanModelFactory(context.with(metaModel = metaModel, constrainedName = constrainedName)))
        is AnyModel -> rememberSimple(anyModelFactory(context.with(metaModel = metaModel, constrainedName = constrainedName)))
        is FloatModel -> rememberSimple(floatModelFactory(context.with(metaModel = metaModel, constrainedName = constrainedName)))
        is IntegerModel -> rememberSimple(integerModelFactory(context.with(metaModel = metaModel, constrainedName = constrainedName)))
        is StringModel -> rememberSimple(stringModelFactory(context.with(metaModel = metaModel, constrainedName = constrainedName)))
    }
}
