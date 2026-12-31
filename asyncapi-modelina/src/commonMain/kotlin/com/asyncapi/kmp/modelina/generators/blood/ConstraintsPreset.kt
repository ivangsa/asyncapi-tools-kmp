@file:JvmName("BloodPresets")
@file:JvmMultifileClass

package com.asyncapi.kmp.modelina.generators.blood

import com.asyncapi.kmp.modelina.jscompat.jsonStringify
import com.asyncapi.kmp.modelina.metamodel.ConstrainedArrayModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedBooleanModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedDictionaryModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedFloatModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedIntegerModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedStringModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedTupleModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedUnionModel
import com.asyncapi.kmp.modelina.render.PresetArgs
import com.asyncapi.kmp.modelina.render.PresetHook
import com.asyncapi.kmp.modelina.util.IdentitySet
import com.asyncapi.kmp.modelina.util.ModelLogger
import kotlin.jvm.JvmMultifileClass
import kotlin.jvm.JvmName
import kotlin.math.ceil
import kotlin.math.floor

/**
 * Adds `pub fn X.validate(x: X)` to each struct and union: it fails with the field and the limit that a value breaks.
 * It checks the numeric limits, the lengths, the array sizes and the constants of the schema, also in the values
 * inside. `pattern` is left out with a warning: Blood has no regular expressions.
 */
public fun bloodConstraintsPreset(): BloodPreset = BloodPreset(
    structPreset = BloodStructPreset(additionalContent = PresetHook { args -> args.withValidate { Checks(it).struct(args.model) } }),
    tuplePreset = BloodTuplePreset(additionalContent = PresetHook { args -> args.withValidate { Checks(it).tuple(args.model) } }),
    unionPreset = BloodUnionPreset(additionalContent = PresetHook { args -> args.withValidate { Checks(it).union(args.renderer.variants) } }),
)

private fun <R : BloodRenderer<*, *, *>> PresetArgs<R, *>.withValidate(checks: (ModelLogger) -> List<String>): String {
    val name = model.name
    val body = checks(renderer.options.logger)
    val signature = "/// Fails with the first field that breaks a limit of the schema.\npub fn $name.validate(${if (body.isEmpty()) "_x" else "x"}: $name) $BAD"
    val function = if (body.isEmpty()) "$signature {}" else (listOf("$signature {") + body.indented() + "}").joinToString("\n")
    return listOf(content, function).filter { it.isNotEmpty() }.joinToString("\n\n")
}

/** Whether a value of [model] has a limit to check, at any depth. */
private fun hasChecks(model: ConstrainedMetaModel, seen: IdentitySet<ConstrainedMetaModel> = IdentitySet()): Boolean {
    val target = model.resolved()
    if (!seen.add(target)) return false
    val quiet = Checks(ModelLogger.NONE)
    return when (target) {
        is ConstrainedObjectModel -> target.properties.values.any {
            hasChecks(it.property, seen) || quiet.limits("x", it.property, target.schemasOf(it), "").isNotEmpty()
        }
        is ConstrainedTupleModel -> target.tuple.any { hasChecks(it.value, seen) }
        is ConstrainedUnionModel -> target.union.any { hasChecks(it, seen) }
        is ConstrainedArrayModel -> quiet.limits("x", target, mergedSchemas(target.originalInput), "").isNotEmpty() || hasChecks(target.valueModel, seen)
        is ConstrainedDictionaryModel -> hasChecks(target.value, seen)
        else -> quiet.limits("x", target, mergedSchemas(target.originalInput), "").isNotEmpty()
    }
}

private class Checks(private val logger: ModelLogger) {
    fun struct(model: ConstrainedObjectModel): List<String> = model.properties.values.flatMap { property ->
        val name = "x.${property.propertyName}"
        if (property === model.additionalProperties()) return@flatMap value(name, property.property, emptyList(), property.propertyName, 0)
        val label = property.unconstrainedPropertyName
        fun checks(value: String, depth: Int = 1) = value(value, property.property, model.schemasOf(property), label, depth)
        when (presenceOf(property)) {
            FieldPresence.REQUIRED -> nullable(name, property.property, 0, ::checks)
            FieldPresence.OPTION -> wrapped("if $name is .Some(v) {", checks("v"))
            FieldPresence.PATCH -> wrapped("if $name is .Set(v) {", checks("v"))
        }
    }

    fun tuple(model: ConstrainedTupleModel): List<String> = model.tuple.sortedBy { it.index }.flatMapIndexed { index, item ->
        nullable("x.item$index", item.value, 0) { value, depth -> value(value, item.value, mergedSchemas(item.value.originalInput), "item$index", depth) }
    }

    fun union(variants: List<UnionVariant>): List<String> {
        val arms = variants.map { variant -> variant.name to value("v", variant.model, mergedSchemas(variant.model.originalInput), "", 1) }
        if (arms.all { it.second.isEmpty() }) return emptyList()
        return listOf("match x {") + arms.flatMap { (name, checks) ->
            when {
                checks.isEmpty() -> listOf(".$name(_) => {},")
                checks.size == 1 -> listOf(".$name(v) => { ${checks.single()} },")
                else -> listOf(".$name(v) => {") + checks.indented() + "},"
            }
        }.indented() + "}"
    }

    private fun wrapped(open: String, checks: List<String>): List<String> = if (checks.isEmpty()) emptyList() else listOf(open) + checks.indented() + "}"

    private fun variable(depth: Int): String = if (depth == 0) "v" else "v${depth + 1}"

    /** [checks] of the value inside an `Option`, if [model] is one. */
    private fun nullable(name: String, model: ConstrainedMetaModel, depth: Int, checks: (String, Int) -> List<String>): List<String> {
        if (valueType(model) == model.type) return checks(name, depth)
        return wrapped("if $name is .Some(${variable(depth)}) {", checks(variable(depth), depth + 1))
    }

    private fun value(name: String, model: ConstrainedMetaModel, schemas: List<RawSchema>, field: String, depth: Int): List<String> {
        val target = model.resolved()
        val own = limits(name, target, schemas, field)
        fun items(source: String, item: ConstrainedMetaModel): List<String> {
            val each = variable(depth)
            val checks = nullable(each, item, depth + 1) { value, next -> value(value, item, mergedSchemas(item.originalInput), field, next) }
            return wrapped("for $each in $source {", checks)
        }
        return own + when (target) {
            is ConstrainedObjectModel, is ConstrainedTupleModel, is ConstrainedUnionModel ->
                if (hasChecks(target)) listOf("${target.type}.validate($name)?") else emptyList()
            is ConstrainedArrayModel -> items(name, target.valueModel)
            is ConstrainedDictionaryModel -> items("$name.values_view()", target.value)
            else -> emptyList()
        }
    }

    /** The checks of the value [name] itself. */
    fun limits(name: String, model: ConstrainedMetaModel, schemas: List<RawSchema>, field: String): List<String> = schemas.flatMap { schema ->
        when (model) {
            is ConstrainedStringModel -> text(name, schema, field)
            is ConstrainedIntegerModel, is ConstrainedFloatModel -> number(name, model.type, schema, field)
            is ConstrainedBooleanModel -> (schema["const"] as? Boolean)?.let { listOf(check(if (it) "!$name" else name, field, "$it", ".Other")) }.orEmpty()
            is ConstrainedArrayModel -> size("$name.len()", schema, "minItems", "maxItems", "item", field, ".Other")
            else -> emptyList()
        }
    }.distinct()

    private fun check(condition: String, field: String, expected: String, found: String): String {
        val at = if (field.isEmpty()) "at: 0" else "at: 0, field: .Some(${bloodString(field)})"
        return "if $condition { fail std.json.Bad { $at, expected: ${bloodString(expected)}, found: $found } }"
    }

    private fun text(name: String, schema: RawSchema, field: String): List<String> {
        val pattern = schema["pattern"] as? String
        if (pattern != null) logger.warn("Blood: the pattern of '$field' is not checked, Blood has no regular expressions: $pattern")
        return size("std.text.char_count($name)", schema, "minLength", "maxLength", "character", field, ".Str")
    }

    private fun size(length: String, schema: RawSchema, min: String, max: String, unit: String, field: String, found: String): List<String> {
        fun units(count: Long) = "$count $unit${if (count == 1L) "" else "s"}"
        fun limit(key: String): Long? = (schema[key] as? Number)?.takeIf { isI64(it) && it.toDouble() >= 0 }?.toLong()
        return listOfNotNull(
            limit(min)?.takeIf { it > 0 }?.let { check("$length < $it", field, "at least ${units(it)}", found) },
            limit(max)?.let { check("$length > $it", field, "at most ${units(it)}", found) },
        )
    }

    private fun number(name: String, type: String, schema: RawSchema, field: String): List<String> {
        val limits = listOf("minimum", "maximum", "exclusiveMinimum", "exclusiveMaximum", "multipleOf", "const").filter { schema[it] is Number }
        if (limits.isEmpty()) return emptyList()
        if (type == BLOOD_NUMBER) {
            logger.warn("Blood: ${limits.joinToString()} of '$field' is not checked: it is a decimal, which Blood cannot compare")
            return emptyList()
        }
        val range = RANGES[type]
        val checks = mutableListOf<String>()
        fun compare(operator: String, limit: Number, words: String) {
            val expected = "$words ${numberText(limit)}"
            if (range == null) {
                checks += check("$name $operator ${decimal(limit)}", field, expected, ".Number")
                return
            }
            // The same limit as a whole number: more than 1.5 is at least 2.
            val whole = if (operator == "<" || operator == ">=") ceil(limit.toDouble()) else floor(limit.toDouble())
            val exact = if (limit is Long) limit else if (isI64(whole)) whole.toLong() else null
            when (operator) {
                "<", "<=" -> if (whole < range.first) return
                else -> if (whole > range.second) return
            }
            if (exact == null || whole < range.first || whole > range.second) {
                logger.warn("Blood: '$field' cannot be $expected in $type: it is not checked")
                return
            }
            if (type.startsWith("u") && operator == "<" && exact == 0L) return
            checks += check("$name $operator $exact", field, expected, ".Number")
        }
        fun bound(key: String, exclusiveKey: String, inclusive: String, strict: String, words: String, strictWords: String) {
            val limit = schema[key] as? Number
            // Draft 4: `exclusiveMinimum: true` changes `minimum`.
            if (limit != null) if (schema[exclusiveKey] == true) compare(strict, limit, strictWords) else compare(inclusive, limit, words)
            (schema[exclusiveKey] as? Number)?.let { compare(strict, it, strictWords) }
        }
        bound("minimum", "exclusiveMinimum", "<", "<=", "at least", "more than")
        bound("maximum", "exclusiveMaximum", ">", ">=", "at most", "less than")
        (schema["multipleOf"] as? Number)?.takeIf { it.toDouble() > 0 }?.let { multiple(name, it, range, field)?.let(checks::add) }
        (schema["const"] as? Number)?.let {
            if (range == null) checks += check("$name != ${decimal(it)}", field, numberText(it), ".Number")
            else if (isI64(it) && it.toDouble() in range.first..range.second) checks += check("$name != ${it.toLong()}", field, numberText(it), ".Number")
        }
        return checks
    }

    private fun multiple(name: String, factor: Number, range: Pair<Double, Double>?, field: String): String? {
        val expected = "a multiple of ${numberText(factor)}"
        if (range != null) {
            if (isI64(factor)) return if (factor.toLong() == 1L) null else if (factor.toDouble() > range.second) check("$name != 0", field, expected, ".Number") else check("$name % ${factor.toLong()} != 0", field, expected, ".Number")
            // Every whole number is a multiple of 0.01.
            if (isWhole(1 / factor.toDouble())) return null
        } else if (isWhole(factor.toDouble() * EXACT)) {
            return check("$name % ${decimal(factor)} != 0.0", field, expected, ".Number")
        }
        logger.warn("Blood: multipleOf ${jsonStringify(factor)} of '$field' is not checked: binary numbers do not have that value exactly")
        return null
    }

    private fun isWhole(value: Double): Boolean = value == floor(value) && value < 1e15

    /** A literal of a floating point type. */
    private fun decimal(value: Number): String = numberText(value).let { if (it.any { c -> c == '.' || c == 'e' }) it else "$it.0" }

    private companion object {
        /** 2^20: a factor with at most 20 binary decimals is exact. */
        const val EXACT = 1048576.0
        val RANGES: Map<String, Pair<Double, Double>> = mapOf(
            "i8" to (-128.0 to 127.0), "i16" to (-32768.0 to 32767.0), "i32" to (-2147483648.0 to 2147483647.0),
            "i64" to (-9223372036854775808.0 to 9223372036854775807.0),
            "u8" to (0.0 to 255.0), "u16" to (0.0 to 65535.0), "u32" to (0.0 to 4294967295.0), "u64" to (0.0 to 18446744073709551615.0),
        )
    }
}
