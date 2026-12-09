package com.asyncapi.kmp.generator.sampler


/**
 * String samples by `format` (deterministic: fixed date, hashed uuid).
 *
 * Upstream: `src/samplers/string.js`, `src/utils.js` (`ensureMinLength`, `uuid`). The upstream `console.warn` for
 * `minLength`/`maxLength` on date formats is not emitted.
 */
internal object StringSamples {
    private const val PASSWORD_SYMBOLS = "qwerty!@#\$%^123456"
    private const val DATE = "2019-08-24"
    private const val TIME = "14:15:22Z"

    // QUIRK Q370 (fixed): a plain map, so `format: constructor` / `toString` is the default sample.
    private val formats: Map<String, (Int, Any?, String?) -> String> = mapOf(
        "email" to { _, _, _ -> "user@example.com" },
        "idn-email" to { _, _, _ -> "пошта@укр.нет" },
        "password" to { min, _, _ -> password(min) },
        "date-time" to { _, _, _ -> "${DATE}T$TIME" },
        "date" to { _, _, _ -> DATE },
        "time" to { _, _, _ -> TIME },
        "ipv4" to { _, _, _ -> "192.168.0.1" },
        "ipv6" to { _, _, _ -> "2001:0db8:85a3:0000:0000:8a2e:0370:7334" },
        "hostname" to { _, _, _ -> "example.com" },
        "idn-hostname" to { _, _, _ -> "приклад.укр" },
        "iri" to { _, _, _ -> "http://example.com/entity/1" },
        "iri-reference" to { _, _, _ -> "/entity/1" },
        "uri" to { _, _, _ -> "http://example.com" },
        "uri-reference" to { _, _, _ -> "../dictionary" },
        "uri-template" to { _, _, _ -> "http://example.com/{endpoint}" },
        "uuid" to { _, _, name -> uuid(if (name.isNullOrEmpty()) "id" else name) },
        "default" to { min, max, _ -> default(min, max) },
        "json-pointer" to { _, _, _ -> "/json/pointer" },
        "relative-json-pointer" to { _, _, _ -> "1/relative/json/pointer" },
        "regex" to { _, _, _ -> "/regex/" },
    )

    /** `sampleString`: [propertyName] is the object property being sampled (uuid seed). */
    fun sample(schema: Map<String, Any?>, propertyName: String?): String {
        val format = (schema.js("format") as? String)?.takeIf { it.isNotEmpty() } ?: "default"
        val sampler = formats[format] ?: formats.getValue("default")
        return sampler(toInt32(schema.js("minLength")), schema.js("maxLength"), propertyName)
    }

    private fun default(min: Int, maxLength: Any?): String {
        var res = ensureMinLength("string", min)
        if (truthy(maxLength) && res.length > num(maxLength)) {
            val end = num(maxLength).let { if (it.isNaN()) 0 else it.toLong().coerceIn(0, res.length.toLong()).toInt() }
            res = res.substring(0, end)
        }
        return res
    }

    private fun password(min: Int): String {
        var res = "pa\$\$word"
        if (min > res.length) {
            res += "_"
            res += ensureMinLength(PASSWORD_SYMBOLS, min - res.length).substring(0, min - res.length)
        }
        return res
    }

    private fun ensureMinLength(sample: String, min: Int): String =
        if (min > sample.length) sample.repeat(min / sample.length + 1).substring(0, min) else sample

    /** Deterministic uuid seeded by [seed] (Java-style string hash, jsf32 generator). */
    internal fun uuid(seed: String): String {
        var hash = 0
        for (c in seed) hash = (hash shl 5) - hash + c.code
        var a = hash
        var b = hash
        var c = hash
        var d = hash
        fun random(): Double {
            val t = a - ((b shl 27) or (b ushr 5))
            a = b xor ((c shl 17) or (c ushr 15))
            b = c + d
            c = d + t
            d = a + t
            return (d.toLong() and 0xFFFFFFFFL).toDouble() / 4294967296.0
        }
        val out = StringBuilder()
        for (ch in "xxxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx") {
            if (ch != 'x' && ch != 'y') {
                out.append(ch)
                continue
            }
            val r = ((random() * 16) % 16).toInt()
            out.append(((if (ch == 'x') r else (r and 0x3) or 0x8)).toString(16))
        }
        return out.toString()
    }
}

