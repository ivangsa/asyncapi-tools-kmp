package com.asyncapi.kmp.modelina.generators.blood

import com.asyncapi.kmp.modelina.jscompat.jsonStringify
import com.asyncapi.kmp.modelina.metamodel.ConstrainedAnyModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedArrayModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedBooleanModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedDictionaryModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedFloatModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedIntegerModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectPropertyModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedReferenceModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedStringModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedTupleModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedUnionModel
import com.asyncapi.kmp.modelina.metamodel.DictionarySerialization
import com.asyncapi.kmp.modelina.util.IdentitySet
import com.asyncapi.kmp.modelina.util.ModelLogger

/** The map of the keys that the schema does not name, if the struct has one. */
internal fun ConstrainedObjectModel.additionalProperties(): ConstrainedObjectPropertyModel? = properties.values.firstOrNull {
    (it.property as? ConstrainedDictionaryModel)?.serializationType == DictionarySerialization.UNWRAP
}

/** The properties that the schema names. */
internal fun ConstrainedObjectModel.namedProperties(): List<ConstrainedObjectPropertyModel> {
    val additional = additionalProperties()
    return properties.values.filter { it !== additional }
}

/** One variant of a union enum. */
internal class UnionVariant(val name: String, val model: ConstrainedMetaModel) {
    val type: String get() = model.type
    val target: ConstrainedMetaModel = model.resolved()
}

/** How a payload has the discriminator key. */
internal enum class TagKey { ALWAYS, OPTIONAL, UNDECLARED }

/** The [values] of the discriminator that mean [variant]. */
internal class DispatchArm(val variant: UnionVariant, val values: List<String>, val key: TagKey, val field: String?)

internal class Dispatch(val key: String, val arms: List<DispatchArm>)

/** The variants of [model]: one for each different Blood type, with unique names. */
internal fun unionVariants(model: ConstrainedUnionModel, logger: ModelLogger): List<UnionVariant> {
    val variants = mutableListOf<UnionVariant>()
    for (member in model.union) {
        if (variants.any { it.type == member.type }) {
            logger.warn("Blood: two types of the union ${model.name} are the same Blood type ${member.type}: they are one variant", model)
            continue
        }
        val base = variantName(member)
        var name = base
        var number = 2
        while (variants.any { it.name == name }) name = "$base${number++}"
        variants += UnionVariant(name, member)
    }
    return variants
}

private fun variantName(model: ConstrainedMetaModel): String = when (model) {
    is ConstrainedStringModel -> "String"
    is ConstrainedIntegerModel -> "Integer"
    is ConstrainedFloatModel -> "Number"
    is ConstrainedBooleanModel -> "Boolean"
    is ConstrainedArrayModel -> "List"
    is ConstrainedDictionaryModel -> "Map"
    is ConstrainedAnyModel -> "Any"
    else -> model.type
}

// Discriminator

/**
 * How the discriminator of [model] picks a variant, or `null` if the union has none. The value of a payload is, in this
 * order: the `mapping` of the discriminator (OpenAPI), the `const` or `enum` of the key in the payload schema, the name
 * of the payload schema.
 */
internal fun dispatchOf(model: ConstrainedUnionModel, variants: List<UnionVariant>, options: BloodOptions): Dispatch? {
    val key = model.options.discriminator?.discriminator ?: return constantDispatch(variants)
    fun untagged(reason: String): Dispatch? {
        val lossy = variants.firstOrNull { it.target.let { target -> target is ConstrainedObjectModel && !target.keepsKey(key) } }
        require(lossy == null) {
            "Blood: cannot generate the union ${model.name}: $reason, and ${lossy?.type} does not declare the discriminator '$key', " +
                "so its value would be lost. Add '$key' to the schema of ${lossy?.type}."
        }
        options.logger.warn("Blood: the discriminator '$key' of ${model.name} is not used to choose the type: $reason", model)
        return null
    }

    val structs = variants.map { it.target as? ConstrainedObjectModel ?: return untagged("${it.type} is not an object") }
    val mapping = mappingOf(model.originalInput)
    val own = structs.map { struct -> struct.property(key)?.let { allowedValues(struct, it) } }
    val names = structs.map { schemaNames(it.originalInput) }
    val used = own.filterNotNull().flatten()
    val sharedEnum = used.size != used.distinct().size

    val arms = structs.indices.map { index ->
        val struct = structs[index]
        val mapped = mapping.filter { (_, target) -> target in names[index] || target == struct.name }.map { it.first }
        val allowed = own[index]
        val name = names[index].firstOrNull { allowed == null || it in allowed }
        val values = when {
            mapped.isNotEmpty() && allowed != null -> mapped.filter { it in allowed }.ifEmpty {
                options.logger.warn("Blood: ${struct.name} only accepts ${allowed.joinToString()} in '$key', but the discriminator of ${model.name} maps ${mapped.joinToString()} to it: the mapping is ignored", model)
                allowed
            }
            mapped.isNotEmpty() -> mapped
            allowed != null && !sharedEnum -> allowed
            name != null -> listOf(name)
            else -> return untagged("the value that means ${struct.name} is not known (give its schema a title, or a const in '$key')")
        }
        val property = struct.property(key)
        if (property != null && !property.property.resolved().isText()) return untagged("'$key' of ${struct.name} is not a string")
        val tag = when {
            property == null -> TagKey.UNDECLARED
            property.required -> TagKey.ALWAYS
            else -> TagKey.OPTIONAL
        }
        if (tag == TagKey.UNDECLARED) {
            require(values.size == 1) {
                "Blood: cannot generate the union ${model.name}: ${values.joinToString { "'$it'" }} all mean ${struct.name}, which does not declare " +
                    "the discriminator '$key', so the value would be lost. Add '$key' to the schema of ${struct.name}."
            }
            require(!(options.denyUnknownFields && struct.isClosed())) {
                "Blood: cannot generate the union ${model.name}: ${struct.name} has additionalProperties: false and does not declare the " +
                    "discriminator '$key', so with denyUnknownFields it refuses every payload. Add '$key' to the schema of ${struct.name}."
            }
        } else if (tag == TagKey.OPTIONAL && values.size > 1) {
            options.logger.warn("Blood: ${struct.name}.$key is optional and more than one value of the discriminator means ${struct.name}: ${model.name} writes no '$key' if the field has no value", model)
        }
        DispatchArm(variants[index], values, tag, property?.propertyName)
    }
    val all = arms.flatMap { it.values }
    if (all.size != all.distinct().size) return untagged("the same value means more than one type")
    return Dispatch(key, arms)
}

/** Without a discriminator: a required key that has other constants in each payload. */
private fun constantDispatch(variants: List<UnionVariant>): Dispatch? {
    if (variants.size < 2) return null
    val structs = variants.map { it.target as? ConstrainedObjectModel ?: return null }
    for (key in structs.first().namedProperties().map { it.unconstrainedPropertyName }) {
        val arms = structs.mapIndexed { index, struct ->
            val property = struct.property(key)?.takeIf { it.required && !it.property.options.isNullable }
            val values = property?.let { allowedValues(struct, it) }
            if (values == null) null else DispatchArm(variants[index], values, TagKey.ALWAYS, property.propertyName)
        }.filterNotNull()
        val values = arms.flatMap { it.values }
        if (arms.size == structs.size && values.size == values.distinct().size) return Dispatch(key, arms)
    }
    return null
}

/** `discriminator.mapping` (OpenAPI 3): value to schema name. */
private fun mappingOf(schema: Any?): List<Pair<String, String>> {
    val mapping = ((schema as? Map<*, *>)?.get("discriminator") as? Map<*, *>)?.get("mapping") as? Map<*, *> ?: return emptyList()
    return mapping.entries.mapNotNull { (value, target) ->
        if (value is String && target is String) value to target.substringAfterLast('/') else null
    }
}

private fun ConstrainedObjectModel.property(key: String): ConstrainedObjectPropertyModel? =
    namedProperties().firstOrNull { it.unconstrainedPropertyName == key }

/** The struct still has [key] after reading and writing it. */
private fun ConstrainedObjectModel.keepsKey(key: String): Boolean = property(key) != null || additionalProperties() != null

private fun allowedValues(struct: ConstrainedObjectModel, property: ConstrainedObjectPropertyModel): List<String>? {
    (property.property.options.const?.originalInput as? String)?.let { return listOf(it) }
    if (!property.property.resolved().isText()) return null
    return allowedStrings(struct.schemasOf(property))
}

private fun ConstrainedMetaModel.isText(): Boolean =
    this is ConstrainedStringModel || (this is ConstrainedEnumModel && values.all { it.originalInput is String })

/** `additionalProperties: false`. */
internal fun ConstrainedObjectModel.isClosed(): Boolean =
    additionalProperties() == null && mergedSchemas(originalInput).any { it["additionalProperties"] == false }

// Without a discriminator

/** The keys of the objects that a type reads. */
private class ObjectKeys(val named: Set<String>, val open: Boolean)

/**
 * One try of the reader: [variant] is not tried if the object has one of the [foreign] keys, which it would lose.
 * With [strict], if it has any key but [known]: another variant keeps every key.
 */
internal class UnionTry(val variant: UnionVariant, val rank: Int, val foreign: List<String>, val strict: Boolean, val known: List<String>)

/** [tries] of the same rank; with [ambiguous], more than one can read the same value. */
internal class UnionStep(val tries: List<UnionTry>, val ambiguous: Boolean)

/** The order in which an untagged union tries its types: the narrow ones first. Warns about types that overlap. */
internal fun untaggedSteps(model: ConstrainedUnionModel, variants: List<UnionVariant>, logger: ModelLogger): List<UnionStep> {
    val keepsAll = variants.any { it.target is ConstrainedDictionaryModel || it.target is ConstrainedAnyModel }
    val keys = variants.map { objectKeys(it.target, IdentitySet()) }
    val tries = variants.mapIndexed { index, variant ->
        val own = keys[index]
        val others = keys.filterIndexed { other, _ -> other != index }.filterNotNull().flatMap { it.named }.distinct()
        val loses = own != null && !own.open
        UnionTry(
            variant,
            rankOf(variant.target, variant.type),
            if (loses && !keepsAll) others.filter { it !in own.named } else emptyList(),
            loses && keepsAll,
            own?.named.orEmpty().toList(),
        )
    }
    val steps = tries.groupBy { it.rank }.entries.sortedBy { it.key }.map { (_, group) ->
        var ambiguous = false
        for (i in group.indices) {
            val alike = (i + 1 until group.size).map { group[it].variant }.filter { overlap(group[i].variant.target, it.target, 0) }
            if (alike.isEmpty()) continue
            ambiguous = true
            logger.warn(
                "Blood: the union ${model.name} cannot always tell ${group[i].variant.type} from ${alike.joinToString { it.type }}: a value that fits two types is refused",
                model,
            )
        }
        UnionStep(group, ambiguous)
    }
    return steps
}

private fun objectKeys(model: ConstrainedMetaModel, seen: IdentitySet<ConstrainedMetaModel>): ObjectKeys? = when (val target = model.resolved()) {
    is ConstrainedObjectModel ->
        ObjectKeys(target.namedProperties().mapTo(LinkedHashSet()) { it.unconstrainedPropertyName }, target.additionalProperties() != null)
    is ConstrainedUnionModel -> if (!seen.add(target)) null else {
        val members = target.union.mapNotNull { objectKeys(it, seen) }
        if (members.isEmpty()) null else ObjectKeys(members.flatMapTo(LinkedHashSet()) { it.named }, members.any { it.open })
    }
    else -> null
}

private val INTEGERS = listOf("i8", "u8", "i16", "u16", "i32", "u32", "i64", "u64")

/** Lower ranks are tried first: a type comes before the types that read all its values. */
private fun rankOf(model: ConstrainedMetaModel, type: String): Int = when (model) {
    is ConstrainedEnumModel, is ConstrainedTupleModel -> 0
    is ConstrainedIntegerModel -> 20 + INTEGERS.indexOf(type)
    is ConstrainedFloatModel -> when (type) {
        BLOOD_NUMBER -> 30
        "f64" -> 31
        else -> 32
    }
    is ConstrainedStringModel -> 33
    is ConstrainedDictionaryModel -> 40
    is ConstrainedAnyModel -> 50
    else -> 10
}

private const val OBJECT = "object"
private const val ARRAY = "array"
private const val STRING = "string"
private const val NUMBER = "number"
private const val BOOLEAN = "boolean"
private val ALL_KINDS = setOf(OBJECT, ARRAY, STRING, NUMBER, BOOLEAN)
private const val MAX_DEPTH = 8

/** The JSON kinds that a type reads. */
private fun kindsOf(model: ConstrainedMetaModel, depth: Int): Set<String> = when (val target = model.resolved()) {
    is ConstrainedObjectModel, is ConstrainedDictionaryModel -> setOf(OBJECT)
    is ConstrainedArrayModel, is ConstrainedTupleModel -> setOf(ARRAY)
    is ConstrainedStringModel -> setOf(STRING)
    is ConstrainedIntegerModel, is ConstrainedFloatModel -> setOf(NUMBER)
    is ConstrainedBooleanModel -> setOf(BOOLEAN)
    is ConstrainedEnumModel -> target.values.mapTo(HashSet()) {
        when (it.originalInput) {
            is String -> STRING
            is Number -> NUMBER
            is Boolean -> BOOLEAN
            is List<*> -> ARRAY
            else -> OBJECT
        }
    }
    is ConstrainedUnionModel -> if (depth > MAX_DEPTH) ALL_KINDS else target.union.flatMapTo(HashSet()) { kindsOf(it, depth + 1) }
    is ConstrainedAnyModel, is ConstrainedReferenceModel -> ALL_KINDS
}

/** Whether some JSON value may fit both types, as an untagged union reads them. `true` if it is not known. */
private fun overlap(left: ConstrainedMetaModel, right: ConstrainedMetaModel, depth: Int): Boolean {
    // Not for the types of the union itself: its `null` is the `.None` of the place that uses it.
    if (depth > 0 && left.options.isNullable && right.options.isNullable) return true
    if (kindsOf(left, 0).intersect(kindsOf(right, 0)).isEmpty()) return false
    val a = left.resolved()
    val b = right.resolved()
    if (depth > MAX_DEPTH) return true
    return when {
        a is ConstrainedUnionModel -> a.union.any { overlap(it, b, depth + 1) }
        b is ConstrainedUnionModel -> b.union.any { overlap(a, it, depth + 1) }
        a is ConstrainedEnumModel && b is ConstrainedEnumModel -> {
            val values = a.values.map { jsonStringify(it.originalInput) }
            b.values.any { jsonStringify(it.originalInput) in values }
        }
        a is ConstrainedObjectModel && b is ConstrainedObjectModel -> objectsOverlap(a, b, depth)
        else -> true
    }
}

private fun objectsOverlap(a: ConstrainedObjectModel, b: ConstrainedObjectModel, depth: Int): Boolean {
    // Every value of one has a key that keeps the union from trying the other. Structs inside them skip such a key.
    if (depth == 0 && (alwaysHasKeyThatStops(a, b) || alwaysHasKeyThatStops(b, a))) return false
    // A key that both need, with values that never fit both.
    return a.namedProperties().filter { it.required }.all { property ->
        val other = b.namedProperties().firstOrNull { it.required && it.unconstrainedPropertyName == property.unconstrainedPropertyName }
        other == null || overlap(property.property, other.property, depth + 1)
    }
}

private fun alwaysHasKeyThatStops(a: ConstrainedObjectModel, b: ConstrainedObjectModel): Boolean {
    if (b.additionalProperties() != null) return false
    val known = b.namedProperties().map { it.unconstrainedPropertyName }
    return a.namedProperties().any { it.required && it.unconstrainedPropertyName !in known }
}
