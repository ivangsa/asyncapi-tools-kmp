package com.asyncapi.kmp.generator.sampler

import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** `sample` with defaults; [spec] resolves `$ref`s. */
internal fun sample(schema: Any?, options: SamplerOptions = SamplerOptions(), spec: Any? = null): Any? =
    OpenApiSampler.sample(schema, options, spec)

/**
 * Value equality like chai `deep.equal` on JSON (numbers by value). [ordered]: maps must also list their keys in the
 * same order (goldens).
 */
internal fun assertSameValue(expected: Any?, actual: Any?, path: String = "$", ordered: Boolean = false) {
    when {
        expected is Map<*, *> -> {
            assertTrue(actual is Map<*, *>, "$path: expected an object, got $actual")
            if (ordered) assertEquals(expected.keys.toList(), actual.keys.toList(), "$path: keys") else assertEquals(expected.keys, actual.keys, "$path: keys")
            for ((k, v) in expected) assertSameValue(v, actual[k], "$path.$k", ordered)
        }
        expected is List<*> -> {
            assertTrue(actual is List<*>, "$path: expected an array, got $actual")
            assertEquals(expected.size, actual.size, "$path: size")
            expected.indices.forEach { assertSameValue(expected[it], actual[it], "$path[$it]", ordered) }
        }
        expected is Number && actual is Number -> assertEquals(expected.toDouble(), actual.toDouble(), "$path: number")
        else -> assertEquals(expected, actual, path)
    }
}
