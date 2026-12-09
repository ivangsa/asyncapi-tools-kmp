package com.asyncapi.kmp.generator.sampler

import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min

/** Options of [OpenApiSampler.sample]. Upstream defaults. */
internal data class SamplerOptions(
    val skipNonRequired: Boolean = false,
    val skipReadOnly: Boolean = false,
    val skipWriteOnly: Boolean = false,
    val maxSampleDepth: Int = 15,
)

/**
 * Example values from a JSON Schema (map contract), deterministic (D39). Port of openapi-sampler 1.3.1.
 *
 * Schemas are already dereferenced: shared and cyclic nodes are fine. Cycles are cut by identity (a schema that is
 * already being sampled yields `{}`/`[]`/null) and by [SamplerOptions.maxSampleDepth]. A `$ref` that is still
 * present is looked up in the `spec` document (`#/...` JSON pointers).
 *
 * Upstream: `src/openapi-sampler.js`, `src/traverse.js`. Result values: maps (key order as JS own-property order),
 * lists, text, booleans, `null`, numbers (`Long` when whole).
 */
internal object OpenApiSampler {
    /**
     * Sample [schema]. [spec] resolves `$ref`s. A `$ref` without [spec], or one that does not resolve, throws
     * [IllegalArgumentException].
     */
    fun sample(schema: Any?, options: SamplerOptions = SamplerOptions(), spec: Any? = null): Any? =
        Traversal(options, spec).traverse(schema, null).value.let { if (it === Undefined) null else it }
}

/** Where in the document a schema is sampled: nesting [depth] and the [propertyName] it belongs to. */
internal class SampleContext(val depth: Int, val propertyName: String? = null)

/** Result of sampling one schema, with the annotations the parents need. */
internal class Sampled(
    val value: Any?,
    val readOnly: Any? = Undefined,
    val writeOnly: Any? = Undefined,
    val type: Any? = Undefined,
)

/** One `sample` run: the `$ref` guard and the identity stack of schemas being sampled. */
internal class Traversal(private val options: SamplerOptions, private val spec: Any?) {
    private val refsInProgress = HashSet<String>()
    private val stack = ArrayList<Any?>()

    fun traverse(schema: Any?, context: SampleContext?): Sampled {
        val s = schemaMap(schema)
        if (context != null) {
            if (stack.any { it === schema }) return circular(inferType(s))
            stack.add(schema)
        }
        if (context != null && context.depth > options.maxSampleDepth) {
            pop(context)
            return circular(inferType(s))
        }

        val ref = s.js("\$ref")
        if (truthy(ref)) {
            requireNotNull(spec) { "Your schema contains \$ref. You must provide full specification in the third parameter." }
            var pointer = decodeUriComponent(ref.toString())
            if (pointer.startsWith("#")) pointer = pointer.substring(1)
            val referenced = jsonPointerGet(spec, pointer)
            val result = if (refsInProgress.add(pointer)) {
                try {
                    traverse(referenced, context)
                } finally {
                    refsInProgress.remove(pointer)
                }
            } else {
                circular(inferType(schemaMap(referenced)))
            }
            pop(context)
            return result
        }

        val example = s.js("example")
        if (example !== Undefined) {
            pop(context)
            return Sampled(example, s.js("readOnly"), s.js("writeOnly"), s.js("type"))
        }

        val allOf = s.js("allOf")
        if (allOf is List<*>) {
            pop(context)
            return tryInferExample(s) ?: allOfSample(without(s, "allOf"), allOf, context)
        }

        val oneOf = s.js("oneOf")
        if (oneOf is List<*> && oneOf.isNotEmpty()) {
            pop(context)
            return traverseOneOrAnyOf(s, withAnnotationsOf(s, oneOf[0]), context)
        }

        val anyOf = s.js("anyOf")
        if (anyOf is List<*> && anyOf.isNotEmpty()) {
            pop(context)
            return traverseOneOrAnyOf(s, withAnnotationsOf(s, anyOf[0]), context)
        }

        if (truthy(s.js("if")) && truthy(s.js("then"))) {
            pop(context)
            return traverse(mergeDeep(without(s, "if", "then"), s["if"], s["then"]), context)
        }

        var value = inferExample(s)
        var type: Any? = null
        if (value === Undefined) {
            value = null
            type = s.js("type")
            if (type is List<*> && type.isNotEmpty()) type = type[0]
            if (!truthy(type)) type = inferType(s)
            // QUIRK Q370 (fixed): sampler lookup by exact type name only (upstream indexes a plain object).
            value = when (type) {
                "array" -> sampleArray(s, context)
                "boolean" -> true
                "integer", "number" -> sampleNumber(s)
                "object" -> sampleObject(s, context)
                "string" -> StringSamples.sample(s, context?.propertyName)
                else -> null
            }
        }
        pop(context)
        return Sampled(value, s.js("readOnly"), s.js("writeOnly"), type)
    }

    private fun traverseOneOrAnyOf(schema: Map<String, Any?>, selected: Map<String, Any?>, context: SampleContext?): Sampled {
        tryInferExample(schema)?.let { return it }
        val local = traverse(without(schema, "oneOf", "anyOf"), context)
        val sub = traverse(selected, context)
        if (typeofObject(local.value) && typeofObject(sub.value)) {
            return Sampled(mergeDeep(local.value, sub.value), sub.readOnly, sub.writeOnly, sub.type)
        }
        return sub
    }

    /** Upstream `allOfSample`: sample the schema without `allOf`, then merge every member into it. */
    private fun allOfSample(into: Map<String, Any?>, children: List<*>, context: SampleContext?): Sampled {
        val base = traverse(into, null)
        var type = base.type
        var readOnly = base.readOnly
        var writeOnly = base.writeOnly
        val subSamples = ArrayList<Any?>()
        for (child in children) {
            // a copy per member: identity cycle detection does not see through allOf
            val member = LinkedHashMap<String, Any?>()
            // QUIRK Q371 (fixed): an unknown parent type is not forced onto a member (blocked keyword inference).
            if (truthy(type)) member["type"] = type
            (child as? Map<*, *>)?.forEach { (k, v) -> member[k.toString()] = v }
            val sampled = traverse(member, context)
            if (truthy(type) && truthy(sampled.type) && !sameType(type, sampled.type)) type = sampled.type
            if (!truthy(type)) type = sampled.type
            if (!truthy(readOnly)) readOnly = sampled.readOnly
            if (!truthy(writeOnly)) writeOnly = sampled.writeOnly
            if (sampled.value != null && sampled.value !== Undefined) subSamples.add(sampled.value)
        }
        val value = if (type == "object") {
            mergeDeep(if (truthy(base.value)) base.value else emptyMap<String, Any?>(), *subSamples.filter(::isContainer).toTypedArray())
        } else {
            subSamples.lastOrNull() ?: base.value
        }
        return Sampled(value, readOnly, writeOnly, type)
    }

    fun sampleArray(schema: Map<String, Any?>, context: SampleContext?): List<Any?> {
        val depth = depthOf(context)
        val maxItems = schema.js("maxItems")
        val minItems = schema.js("minItems")
        var length = min(
            if (maxItems === Undefined || maxItems == null) Double.POSITIVE_INFINITY else num(maxItems),
            if (truthy(minItems)) num(minItems) else 1.0,
        )
        // `contains` is sampled like `items`
        val items = listOf("prefixItems", "items", "contains").map { schema.js(it) }.firstOrNull { truthy(it) }
        if (items is List<*>) length = max(length, items.size.toDouble())
        val res = ArrayList<Any?>()
        if (items == null) return res
        var i = 0
        while (i < length) {
            val itemSchema = if (items is List<*>) items.getOrNull(i).takeIf { truthy(it) } ?: emptyMap<String, Any?>() else items
            res.add(traverse(itemSchema, SampleContext(depth + 1)).value.let { if (it === Undefined) null else it })
            i++
        }
        return res
    }

    fun sampleObject(schema: Map<String, Any?>, context: SampleContext?): Map<String, Any?> {
        val res = LinkedHashMap<String, Any?>()
        val depth = depthOf(context)
        // QUIRK Q372 (fixed): `properties: null` / `additionalProperties: null` are absent, not a TypeError.
        val properties = schema.js("properties") as? Map<*, *>
        if (properties != null) {
            val required = (schema.js("required") as? List<*>).orEmpty().mapTo(HashSet()) { it.toString() }
            @Suppress("UNCHECKED_CAST")
            for ((name, propertySchema) in jsEntries(properties as Map<String, Any?>)) {
                if (options.skipNonRequired && name !in required) continue
                val sampled = traverse(propertySchema, SampleContext(depth + 1, name))
                if (options.skipReadOnly && truthy(sampled.readOnly)) continue
                if (options.skipWriteOnly && truthy(sampled.writeOnly)) continue
                if (sampled.value !== Undefined) res[name] = sampled.value
            }
        }
        val additional = schema.js("additionalProperties") as? Map<*, *>
        if (additional != null) {
            val named = additional["x-additionalPropertiesName"]
            val name = if (truthy(named)) named.toString() else "property"
            for (n in 1..2) {
                val sampled = traverse(additional, SampleContext(depth + 1)).value
                if (sampled !== Undefined) res["$name$n"] = sampled
            }
        }
        return jsOrdered(res)
    }

    private fun depthOf(context: SampleContext?): Int = context?.depth?.takeIf { it != 0 } ?: 1

    private fun pop(context: SampleContext?) {
        if (context != null) stack.removeAt(stack.lastIndex)
    }
}

/** Upstream `samplers/number.js`. */
internal fun sampleNumber(schema: Map<String, Any?>): Any {
    val minimum = schema.js("minimum")
    val maximum = schema.js("maximum")
    val exclusiveMinimum = schema.js("exclusiveMinimum")
    val exclusiveMaximum = schema.js("exclusiveMaximum")
    var res: Any = 0L
    if (exclusiveMinimum is Boolean || exclusiveMaximum is Boolean) { // JSON Schema draft 4 flags
        if (truthy(maximum) && truthy(minimum)) {
            var r: Any = if (truthy(exclusiveMinimum)) normalize(floor(num(minimum)) + 1) else minimum!!
            if ((truthy(exclusiveMaximum) && num(r) >= num(maximum)) || (!truthy(exclusiveMaximum) && num(r) > num(maximum))) {
                r = normalize((num(maximum) + num(minimum)) / 2)
            }
            return r
        }
        if (truthy(minimum)) return if (truthy(exclusiveMinimum)) normalize(floor(num(minimum)) + 1) else minimum!!
        if (truthy(maximum)) {
            return if (truthy(exclusiveMaximum)) {
                if (num(maximum) > 0) 0L else normalize(floor(num(maximum)) - 1)
            } else {
                if (num(maximum) > 0) 0L else maximum!!
            }
        }
    } else {
        if (truthy(minimum)) return minimum!!
        if (truthy(exclusiveMinimum)) {
            var r = floor(num(exclusiveMinimum)) + 1
            if (exclusiveMaximum is Number && r == num(exclusiveMaximum)) r = (r + floor(num(exclusiveMaximum)) - 1) / 2
            res = normalize(r)
        } else if (truthy(exclusiveMaximum)) {
            res = normalize(floor(num(exclusiveMaximum)) - 1)
        } else if (truthy(maximum)) {
            res = maximum!!
        }
    }
    return res
}

/** Upstream `infer.js` keyword to type table, in upstream order. */
private val KEYWORD_TYPES: List<Pair<String, String>> = listOf(
    "multipleOf" to "number", "maximum" to "number", "exclusiveMaximum" to "number",
    "minimum" to "number", "exclusiveMinimum" to "number",
    "maxLength" to "string", "minLength" to "string", "pattern" to "string",
    "items" to "array", "maxItems" to "array", "minItems" to "array", "uniqueItems" to "array", "additionalItems" to "array",
    "maxProperties" to "object", "minProperties" to "object", "required" to "object",
    "additionalProperties" to "object", "properties" to "object", "patternProperties" to "object", "dependencies" to "object",
)

/** Upstream `inferType`: declared type (first of a list), else from the keywords present, else null. */
internal fun inferType(schema: Map<String, Any?>): Any? {
    val declared = schema.js("type")
    if (declared !== Undefined) return if (declared is List<*>) declared.firstOrNull() else declared
    return KEYWORD_TYPES.firstOrNull { schema.js(it.first) !== Undefined }?.second
}

/** `const`, first `examples`, first `enum`, `default`; [Undefined] when none. */
private fun inferExample(schema: Map<String, Any?>): Any? {
    val const = schema.js("const")
    if (const !== Undefined) return const
    val examples = schema.js("examples")
    if (examples is List<*> && examples.isNotEmpty()) return examples[0]
    val enum = schema.js("enum")
    if (enum is List<*> && enum.isNotEmpty()) return enum[0]
    return schema.js("default")
}

private fun tryInferExample(schema: Map<String, Any?>): Sampled? {
    val example = inferExample(schema)
    if (example === Undefined) return null
    return Sampled(example, schema.js("readOnly"), schema.js("writeOnly"), null)
}

private fun circular(type: Any?): Sampled = Sampled(
    when (type) {
        "object" -> LinkedHashMap<String, Any?>()
        "array" -> ArrayList<Any?>()
        else -> Undefined
    },
)

/** A schema that is not a map (`true`, null) samples like `{}`. QUIRK Q372 (fixed): upstream throws on `null`. */
@Suppress("UNCHECKED_CAST")
private fun schemaMap(schema: Any?): Map<String, Any?> = schema as? Map<String, Any?> ?: emptyMap()

private fun without(schema: Map<String, Any?>, vararg keys: String): Map<String, Any?> =
    LinkedHashMap(schema).also { copy -> keys.forEach { copy.remove(it) } }

/** The selected `oneOf`/`anyOf` member, with the parent's `readOnly`/`writeOnly` as defaults. */
private fun withAnnotationsOf(parent: Map<String, Any?>, member: Any?): Map<String, Any?> {
    val out = LinkedHashMap<String, Any?>()
    for (key in listOf("readOnly", "writeOnly")) if (parent.containsKey(key)) out[key] = parent[key]
    (member as? Map<*, *>)?.forEach { (k, v) -> out[k.toString()] = v }
    return out
}

/** JS `typeof x === 'object'`: containers and null. */
private fun typeofObject(value: Any?): Boolean = value == null || isContainer(value)

/** JS `===` on types: text by value, lists by identity. */
private fun sameType(a: Any?, b: Any?): Boolean = if (a is String || b is String) a == b else a === b
