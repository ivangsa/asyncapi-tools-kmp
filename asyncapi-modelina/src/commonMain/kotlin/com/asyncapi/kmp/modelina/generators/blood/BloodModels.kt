package com.asyncapi.kmp.modelina.generators.blood

import com.asyncapi.kmp.modelina.constrain.ModelNameContext
import com.asyncapi.kmp.modelina.input.AbstractInputProcessor
import com.asyncapi.kmp.modelina.input.InputProcessor
import com.asyncapi.kmp.modelina.jscompat.jsonStringify
import com.asyncapi.kmp.modelina.metamodel.AnyModel
import com.asyncapi.kmp.modelina.metamodel.ArrayModel
import com.asyncapi.kmp.modelina.metamodel.BooleanModel
import com.asyncapi.kmp.modelina.metamodel.DictionaryModel
import com.asyncapi.kmp.modelina.metamodel.DictionarySerialization
import com.asyncapi.kmp.modelina.metamodel.EnumModel
import com.asyncapi.kmp.modelina.metamodel.EnumValueModel
import com.asyncapi.kmp.modelina.metamodel.FloatModel
import com.asyncapi.kmp.modelina.metamodel.InputMetaModel
import com.asyncapi.kmp.modelina.metamodel.IntegerModel
import com.asyncapi.kmp.modelina.metamodel.MetaModel
import com.asyncapi.kmp.modelina.metamodel.MetaModelOptions
import com.asyncapi.kmp.modelina.metamodel.ObjectModel
import com.asyncapi.kmp.modelina.metamodel.ProcessorOptions
import com.asyncapi.kmp.modelina.metamodel.ReferenceModel
import com.asyncapi.kmp.modelina.metamodel.StringModel
import com.asyncapi.kmp.modelina.metamodel.TupleModel
import com.asyncapi.kmp.modelina.metamodel.UnionModel
import com.asyncapi.kmp.modelina.util.FormatHelpers
import com.asyncapi.kmp.modelina.util.IdentityMap
import com.asyncapi.kmp.modelina.util.IdentitySet

/** File name of the model [name] (a Blood type name), without extension. */
internal fun bloodFileName(name: String): String =
    FormatHelpers.snakeCase(name).let { if (isReservedBloodFile(it)) "${it}_model" else it }

/** The struct that reads the named keys of an object that also has an `additional_properties` map. */
internal fun namedKeysType(name: String): String = "${name}Fields"

/** [processor] whose meta models are ready for Blood ([BloodModels]): the only step that sees all the models at once. */
internal fun bloodInputProcessor(processor: InputProcessor, options: BloodOptions): InputProcessor = InputProcessor(
    processor.processors.map { BloodInputProcessor(it, options) },
    BloodInputProcessor(processor.defaultProcessor, options),
)

private class BloodInputProcessor(private val delegate: AbstractInputProcessor, private val options: BloodOptions) : AbstractInputProcessor() {
    override fun shouldProcess(input: Any?): Boolean = delegate.shouldProcess(input)

    override fun process(input: Any?, options: ProcessorOptions?): InputMetaModel = delegate.process(input, options).prepared()

    override suspend fun processResolvingRefs(input: Any?, options: ProcessorOptions?, baseUri: String): InputMetaModel =
        delegate.processResolvingRefs(input, options, baseUri).prepared()

    private fun InputMetaModel.prepared(): InputMetaModel = apply {
        models = BloodModels(options).prepare(models.values.toList()).associateByTo(LinkedHashMap()) { it.name }
    }
}

/**
 * Rewrites the meta models of one input, in place, into what a Blood type can hold: one type for each string `const`,
 * a map of extra keys only where the schema asks for it, enums and unions that have a value, structs that end, and one
 * name for each file. Preparing twice changes nothing.
 */
internal class BloodModels(private val options: BloodOptions) {
    private val logger get() = options.logger

    /** @return [roots], or their replacements */
    fun prepare(roots: List<MetaModel>): List<MetaModel> {
        val prepared = Rewriter().run { roots.map(::rewrite) }
        endRecursion(prepared)
        rename(prepared)
        return prepared
    }

    // 1. Rewriting

    private inner class Rewriter {
        private val replaced = IdentityMap<MetaModel, MetaModel>()
        private val schemas = OwnSchemas()

        fun rewrite(given: MetaModel): MetaModel {
            val model = schemas.owned(given)
            replaced[model]?.let { return it }
            val replacement = replacementOf(model)
            replaced[model] = replacement
            replaced[replacement] = replacement
            when (replacement) {
                is ObjectModel -> {
                    rewriteAdditionalProperties(replacement)
                    for ((key, property) in replacement.properties.entries.toList()) {
                        val value = schemas.own(property.property, replacement) { (it["properties"] as? Map<*, *>)?.get(key) }
                        property.property = constantProperty(replacement, property.propertyName, value) ?: rewrite(value)
                    }
                    replacement.options.extend?.let { extend -> extend.indices.forEach { extend[it] = rewrite(extend[it]) } }
                }
                is UnionModel -> replacement.union = replacement.union.mapTo(ArrayList()) { rewrite(schemas.ownMember(it, replacement)) }
                is ArrayModel -> {
                    val item = replacement.valueModel
                    if (item is UnionModel && item.originalInput === replacement.originalInput) {
                        // The items of an open tuple: a union that has the name `union` and the options of the array.
                        if (item.name == "union") item.name = "${replacement.name}_item"
                        item.options.isNullable = item.union.any { it.options.isNullable }
                        if (item.union.any { it is AnyModel }) replacement.valueModel = AnyModel(item.name, item.originalInput, MetaModelOptions())
                    }
                    replacement.valueModel = rewrite(schemas.own(replacement.valueModel, replacement) { it["items"] })
                }
                is TupleModel -> for (item in replacement.tuple) {
                    item.value = rewrite(schemas.own(item.value, replacement) { (it["items"] as? List<*>)?.getOrNull(item.index) })
                }
                is DictionaryModel -> {
                    replacement.key = rewrite(replacement.key)
                    replacement.value = rewrite(replacement.value)
                }
                is ReferenceModel -> replacement.ref = rewrite(replacement.ref)
                is AnyModel, is EnumModel, is StringModel, is FloatModel, is IntegerModel, is BooleanModel -> {}
            }
            return replacement
        }
    }

    private fun replacementOf(model: MetaModel): MetaModel = when (model) {
        is StringModel -> (model.options.const?.originalInput as? String)?.let { constantEnum(model.name, it, model) } ?: model
        is EnumModel -> enumOf(model)
        is UnionModel -> unionOf(model)
        else -> model
    }

    /** An enum without `null` (that is `Option`), repeated values, or no value at all. */
    private fun enumOf(model: EnumModel): MetaModel {
        if (model.values.any { it.value == null }) model.options.isNullable = true
        // `enum` and `const`: only the constant is left. A string constant has its own type already.
        model.options.const?.originalInput?.takeIf { it !is String }?.let { constant ->
            val text = jsonStringify(constant)
            if (model.values.any { jsonStringify(it.value) == text }) model.values.retainAll { jsonStringify(it.value) == text }
        }
        val seen = HashSet<String>()
        model.values = model.values.filterTo(ArrayList()) { it.value != null && seen.add(jsonStringify(it.value)) }
        for (value in model.values) {
            // `{"custom":"x"}` is `CustomX`, not the names of its brackets.
            if (value.value is Map<*, *> || value.value is List<*>) value.key = value.key.replace(NOT_ALPHANUMERIC, " ").trim()
        }
        if (model.values.isNotEmpty()) return model
        logger.warn("Blood: the enum ${model.name} has no value but null, it is any JSON value", model)
        return AnyModel(model.name, model.originalInput, model.options)
    }

    /** Whether `null` is a value of [model]: also of a union that has a type for any value, or another such union. */
    private fun acceptsNull(model: MetaModel, seen: IdentitySet<MetaModel> = IdentitySet()): Boolean = seen.add(model) && (
        model.options.isNullable || when (model) {
            is AnyModel -> true
            is ReferenceModel -> acceptsNull(model.ref, seen)
            is UnionModel -> model.union.any { acceptsNull(it, seen) }
            is EnumModel -> model.values.any { it.value == null }
            else -> false
        }
        )

    private fun unionOf(model: UnionModel): MetaModel {
        if (acceptsNull(model)) model.options.isNullable = true
        if (model.union.isEmpty()) {
            logger.warn("Blood: the union ${model.name} has no type but null, it is any JSON value", model)
            return AnyModel(model.name, model.originalInput, model.options)
        }
        // `oneOf` of string constants: that is an enum.
        val constants = model.union.map { member -> member.options.const?.originalInput as? String ?: return model }
        if (constants.size < 2) return model
        val values = constants.distinct().mapTo(ArrayList()) { EnumValueModel(it, it) }
        return EnumModel(model.name, model.originalInput, MetaModelOptions(isNullable = model.options.isNullable), values)
    }

    /** A string `const` of a property has its own type, so a wrong value cannot be written nor read. */
    private fun constantProperty(owner: ObjectModel, key: String, property: MetaModel): MetaModel? {
        val target = if (property is ReferenceModel) property.ref else property
        if (target !is StringModel && target !is EnumModel) return null
        val value = property.options.const?.originalInput as? String ?: return null
        if (target is EnumModel && target.values.size == 1 && target.name.contains("_$key")) return null // it has its own type already
        return constantEnum("${owner.name}_$key", value, property)
    }

    private fun constantEnum(name: String, value: String, model: MetaModel) = EnumModel(
        name,
        model.originalInput,
        MetaModelOptions(const = model.options.const, isNullable = model.options.isNullable),
        mutableListOf(EnumValueModel(value, value)),
    )

    private fun rewriteAdditionalProperties(model: ObjectModel) {
        val (key, property) = model.properties.entries.firstOrNull { (_, property) ->
            (property.property as? DictionaryModel)?.serializationType == DictionarySerialization.UNWRAP
        } ?: return
        val keep = when (options.additionalProperties) {
            BloodAdditionalProperties.DECLARED -> declaresAdditionalProperties(model.originalInput)
            BloodAdditionalProperties.ALL -> true
            BloodAdditionalProperties.NONE -> false
        }
        if (!keep) {
            model.properties.remove(key)
            return
        }
        val dictionary = property.property as DictionaryModel
        val value = dictionary.value
        if (value is UnionModel && value.name == dictionary.name) {
            // The types of `additionalProperties` and of every pattern, with a name that all objects share.
            if (value.union.any { it is AnyModel }) {
                dictionary.value = AnyModel(value.name, value.originalInput, MetaModelOptions())
            } else {
                value.name = "${model.name}_additionalProperty"
                value.options.isNullable = false
            }
        }
    }

    // 2. Structs that end

    /**
     * Blood refuses a struct that always contains itself, and no JSON value is long enough for it either: the first
     * property that closes such a cycle becomes optional.
     */
    private fun endRecursion(roots: List<MetaModel>) {
        val models = reachable(roots)
        while (true) {
            val finite = IdentitySet<MetaModel>()
            fun ends(model: MetaModel): Boolean = model.options.isNullable || when (model) {
                is ReferenceModel -> ends(model.ref)
                is ObjectModel, is UnionModel, is TupleModel -> model in finite
                else -> true
            }
            fun check(model: MetaModel): Boolean = when (model) {
                is ObjectModel -> model.properties.values.all { !it.required || ends(it.property) }
                is UnionModel -> model.union.any(::ends)
                is TupleModel -> model.tuple.all { ends(it.value) }
                else -> true
            }
            do {
                val found = models.filter { it !in finite && check(it) }
                found.forEach { finite.add(it) }
            } while (found.isNotEmpty())
            val endless = models.filter { it !in finite }
            val struct = endless.firstNotNullOfOrNull { it as? ObjectModel }
            if (struct != null) {
                val property = struct.properties.values.first { it.required && !ends(it.property) }
                logger.warn("Blood: ${struct.name}.${property.propertyName} is required and always contains another ${struct.name}, so no value can end: it is optional", struct)
                property.required = false
                continue
            }
            when (val model = endless.firstOrNull() ?: return) {
                is TupleModel -> model.tuple.first { !ends(it.value) }.let { it.value = endlessValue(it.value) }
                is UnionModel -> model.union[0] = endlessValue(model.union[0])
                else -> return
            }
        }
    }

    private fun endlessValue(model: MetaModel): MetaModel {
        logger.warn("Blood: ${model.name} always contains itself, so no value can end: it is any JSON value", model)
        return AnyModel(model.name, model.originalInput, MetaModelOptions())
    }

    // 3. Names

    /** One type and one file for each different model: the first one, in document order, keeps its name. */
    private fun rename(roots: List<MetaModel>) {
        val models = reachable(roots).filter { it is ObjectModel || it is EnumModel || it is UnionModel || it is TupleModel }
        val wanted = models.mapTo(HashSet()) { fileOf(typeOf(it.name)) }
        val taken = HashSet<String>()
        val byFile = HashMap<String, MutableList<MetaModel>>()
        val names = IdentityMap<MetaModel, String>()
        val shapes = Shapes()
        val namedKeys = models.filter { it is ObjectModel && it.hasAdditionalProperties() }.mapTo(HashSet()) { fileOf(namedKeysType(typeOf(it.name))) }
        for (model in models) {
            val file = fileOf(typeOf(model.name))
            val others = byFile.getOrPut(file) { mutableListOf() }
            if (shapes.isTwin(model) || others.any { shapes.unify(it, model) }) continue
            others += model
            if (file !in taken && file !in namedKeys) {
                taken += file
                continue
            }
            var number = 2
            while (fileOf(typeOf("${model.name}$number")).let { it in wanted || it in taken || it in namedKeys }) number++
            val name = "${model.name}$number"
            logger.warn("Blood: more than one model needs the file $file.blood: a model ${model.name} is now $name", model)
            taken += fileOf(typeOf(name))
            names[model] = name
        }
        for ((model, name) in models.map { model -> shapes.original(model).let { model to (names[it] ?: it.name) } }) model.name = name
        for (model in reachable(roots)) if (model is ReferenceModel) model.name = model.ref.name
    }

    private fun typeOf(name: String): String = options.constraints.modelName(ModelNameContext(name, options))
    private fun fileOf(type: String): String = bloodFileName(type)
}

private val NOT_ALPHANUMERIC = Regex("[^A-Za-z0-9]+")

internal fun ObjectModel.hasAdditionalProperties(): Boolean =
    properties.values.any { (it.property as? DictionaryModel)?.serializationType == DictionarySerialization.UNWRAP }

private fun childrenOf(model: MetaModel): List<MetaModel> = when (model) {
    is ObjectModel -> model.properties.values.map { it.property } + model.options.extend.orEmpty()
    is UnionModel -> model.union
    is TupleModel -> model.tuple.map { it.value }
    is ArrayModel -> listOf(model.valueModel)
    is DictionaryModel -> listOf(model.key, model.value)
    is ReferenceModel -> listOf(model.ref)
    is AnyModel, is EnumModel, is StringModel, is FloatModel, is IntegerModel, is BooleanModel -> emptyList()
}

/** [roots], then every model below them, each once. */
private fun reachable(roots: List<MetaModel>): List<MetaModel> {
    val seen = IdentitySet<MetaModel>()
    val result = roots.filterTo(ArrayList()) { seen.add(it) }
    var index = 0
    while (index < result.size) childrenOf(result[index++]).filterTo(result) { seen.add(it) }
    return result
}

/**
 * Finds the models that are the same type. The same schema can be interpreted more than once: for each message, or for
 * each place that refers to it, and then the names of its anonymous parts differ too.
 */
private class Shapes {
    /** A model and the equal one whose name it takes. */
    private val twins = IdentityMap<MetaModel, MetaModel>()

    fun original(model: MetaModel): MetaModel {
        var original = model
        while (true) original = twins[original] ?: return original
    }

    fun isTwin(model: MetaModel): Boolean = original(model) !== model

    /** Whether [b] is the same type as [a]; from then on, [b] and its parts have the names of [a] and its parts. */
    fun unify(a: MetaModel, b: MetaModel): Boolean {
        val pairs = mutableListOf<Pair<MetaModel, MetaModel>>()
        if (a.name != b.name || !compare(a, b, pairs, IdentityMap())) return false
        for ((left, right) in pairs) {
            val from = original(right)
            val to = original(left)
            if (from !== to) twins[from] = to
        }
        return true
    }

    /** @param assumed pairs that are being compared further up (cycles) */
    private fun compare(
        first: MetaModel,
        second: MetaModel,
        pairs: MutableList<Pair<MetaModel, MetaModel>>,
        assumed: IdentityMap<MetaModel, IdentitySet<MetaModel>>,
    ): Boolean {
        // One of them may be split already.
        val a = if (first is ReferenceModel) first.ref else first
        val b = if (second is ReferenceModel) second.ref else second
        if (a === b || !assumed.getOrPut(a) { IdentitySet() }.add(b)) return true
        pairs += a to b
        if (explicitName(a) != explicitName(b) || !sameSchema(a, b)) return false
        val sameKind = when (a) {
            is ObjectModel -> b is ObjectModel && a.properties.keys.toList() == b.properties.keys.toList() &&
                a.properties.keys.all { a.properties.getValue(it).required == b.properties.getValue(it).required }
            is EnumModel -> b is EnumModel && a.values.map { jsonStringify(it.value) } == b.values.map { jsonStringify(it.value) }
            is UnionModel -> b is UnionModel
            is TupleModel -> b is TupleModel
            is ArrayModel -> b is ArrayModel
            is DictionaryModel -> b is DictionaryModel && a.serializationType == b.serializationType
            is AnyModel -> b is AnyModel
            is StringModel -> b is StringModel
            is FloatModel -> b is FloatModel
            is IntegerModel -> b is IntegerModel
            is BooleanModel -> b is BooleanModel
            is ReferenceModel -> false
        }
        if (!sameKind) return false
        val left = childrenOf(a)
        val right = childrenOf(b)
        return left.size == right.size && left.indices.all { compare(left[it], right[it], pairs, assumed) }
    }

    /** The name that the schema gives, not one made from the place where the schema is. */
    private fun explicitName(model: MetaModel): Any? = (model.originalInput as? Map<*, *>)?.let { it["title"] ?: it["\$id"] }

    private fun sameSchema(a: MetaModel, b: MetaModel): Boolean {
        if (a.originalInput === b.originalInput) return a.options.isNullable == b.options.isNullable
        val left = a.originalInput as? Map<*, *>
        val right = b.originalInput as? Map<*, *>
        return a.options.isNullable == b.options.isNullable && a.options.format == b.options.format &&
            (a is EnumModel || constantText(a) == constantText(b)) &&
            a.options.discriminator?.discriminator == b.options.discriminator?.discriminator &&
            RULES.all { left?.get(it).ruleText() == right?.get(it).ruleText() }
    }

    private fun constantText(model: MetaModel): String? = model.options.const?.let { jsonStringify(it.originalInput) }

    private fun Any?.ruleText(): String? = when (this) {
        is Number -> numberText(this)
        is String, is Boolean -> toString()
        else -> null
    }

    private companion object {
        /** Keywords that the generated code depends on and the meta model does not carry. */
        val RULES = listOf(
            "additionalProperties", "description", "minimum", "maximum", "exclusiveMinimum", "exclusiveMaximum",
            "multipleOf", "minLength", "maxLength", "pattern", "minItems", "maxItems",
        )
    }
}
