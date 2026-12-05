package com.asyncapi.kmp.modelina.split

import com.asyncapi.kmp.modelina.metamodel.ArrayModel
import com.asyncapi.kmp.modelina.metamodel.BooleanModel
import com.asyncapi.kmp.modelina.metamodel.DictionaryModel
import com.asyncapi.kmp.modelina.metamodel.EnumModel
import com.asyncapi.kmp.modelina.metamodel.FloatModel
import com.asyncapi.kmp.modelina.metamodel.IntegerModel
import com.asyncapi.kmp.modelina.metamodel.MetaModel
import com.asyncapi.kmp.modelina.metamodel.ObjectModel
import com.asyncapi.kmp.modelina.metamodel.ReferenceModel
import com.asyncapi.kmp.modelina.metamodel.StringModel
import com.asyncapi.kmp.modelina.metamodel.TupleModel
import com.asyncapi.kmp.modelina.metamodel.UnionModel

// Port of `helpers/Splitter.ts`. Model lists compared by identity (rule 7).

/** TS object-literal type; `null` = absent. */
open class SplitOptions(
    var splitEnum: Boolean? = null,
    var splitUnion: Boolean? = null,
    var splitArray: Boolean? = null,
    var splitTuple: Boolean? = null,
    var splitString: Boolean? = null,
    var splitInteger: Boolean? = null,
    var splitFloat: Boolean? = null,
    var splitBoolean: Boolean? = null,
    var splitObject: Boolean? = null,
    var splitDictionary: Boolean? = null,
)

/**
 * Try split the model
 * @return whether the new or old MetaModel to use.
 */
private fun trySplitModel(
    model: MetaModel,
    options: SplitOptions,
    models: MutableList<MetaModel>,
): MetaModel {
    val shouldSplit =
        (options.splitEnum == true && model is EnumModel) ||
            (options.splitUnion == true && model is UnionModel) ||
            (options.splitArray == true && model is ArrayModel) ||
            (options.splitTuple == true && model is TupleModel) ||
            (options.splitString == true && model is StringModel) ||
            (options.splitInteger == true && model is IntegerModel) ||
            (options.splitFloat == true && model is FloatModel) ||
            (options.splitBoolean == true && model is BooleanModel) ||
            (options.splitObject == true && model is ObjectModel) ||
            (options.splitDictionary == true && model is DictionaryModel)

    if (shouldSplit) {
        var hasModel = false

        for (m in models.toList()) {
            if (m === model) {
                hasModel = true
            }

            // If a model with the same name is not extended somewhere, we have to force both not to be extended
            if (m.name == model.name) {
                // if both are extended we can continue
                if (m.options.isExtended == true && model.options.isExtended == true) {
                    continue
                }

                if (m.options.isExtended == true || model.options.isExtended == true) {
                    m.options.isExtended = false
                    model.options.isExtended = false
                }
            }
        }

        if (!hasModel) {
            models.add(model)
        }

        return ReferenceModel(
            model.name,
            model.originalInput,
            model.options,
            model,
        )
    }
    return model
}

/**
 * Overwrite the nested models with references where required.
 *
 * @return an array of all the split models
 */
fun split(
    model: MetaModel,
    options: SplitOptions,
    models: MutableList<MetaModel> = mutableListOf(model),
    alreadySeenModels: MutableList<MetaModel> = mutableListOf(),
): MutableList<MetaModel> {
    if (alreadySeenModels.none { it === model }) {
        alreadySeenModels.add(model)
    } else {
        return models
    }
    if (model is ObjectModel) {
        for ((prop, propModel) in model.properties.entries.toList()) {
            val propertyModel = propModel.property
            model.properties[prop]!!.property = trySplitModel(
                propModel.property,
                options,
                models,
            )
            split(propertyModel, options, models, alreadySeenModels)
        }

        val extend = model.options.extend
        if (!extend.isNullOrEmpty()) {
            var index = 0
            while (index < extend.size) {
                val extendModel = extend[index]
                extendModel.options.isExtended = true
                extend[index] = trySplitModel(
                    extendModel,
                    options,
                    models,
                )
                split(extendModel, options, models, alreadySeenModels)
                index++
            }
        }
    } else if (model is UnionModel) {
        var index = 0
        while (index < model.union.size) {
            val unionModel = model.union[index]
            model.union[index] = trySplitModel(unionModel, options, models)
            split(unionModel, options, models, alreadySeenModels)
            index++
        }
    } else if (model is ArrayModel) {
        val valueModel = model.valueModel
        model.valueModel = trySplitModel(valueModel, options, models)
        split(valueModel, options, models, alreadySeenModels)
    } else if (model is TupleModel) {
        for (tuple in model.tuple.toList()) {
            val tupleModel = tuple.value
            tuple.value = trySplitModel(tupleModel, options, models)
            split(tupleModel, options, models, alreadySeenModels)
        }
    } else if (model is DictionaryModel) {
        val keyModel = model.key
        val valueModel = model.value
        model.key = trySplitModel(keyModel, options, models)
        model.value = trySplitModel(valueModel, options, models)
        split(keyModel, options, models, alreadySeenModels)
        split(valueModel, options, models, alreadySeenModels)
    }
    return models
}
