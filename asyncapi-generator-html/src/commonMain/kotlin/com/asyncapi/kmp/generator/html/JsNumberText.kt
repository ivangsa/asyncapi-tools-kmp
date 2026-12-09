package com.asyncapi.kmp.generator.html

/**
 * JS `Number.prototype.toString()` (and so `JSON.stringify`) text of a finite [value]: same output on JVM and JS.
 * Small copy of Modelina's `jscompat.jsNumberToString` (internal there).
 */
internal expect fun jsNumberText(value: Double): String

/** ECMAScript Number::toString layout of |x| = 0.[digits] × 10^[n] (shortest round-trip digits). */
internal fun formatJsNumber(negative: Boolean, digits: String, n: Int): String {
    val k = digits.length
    val body = when {
        n in k..21 -> digits + "0".repeat(n - k)
        n in 1..21 -> digits.substring(0, n) + "." + digits.substring(n)
        n in -5..0 -> "0." + "0".repeat(-n) + digits
        else -> {
            val e = n - 1
            val sign = if (e < 0) "-" else "+"
            val mantissa = if (k == 1) digits else digits.substring(0, 1) + "." + digits.substring(1)
            "${mantissa}e$sign${kotlin.math.abs(e)}"
        }
    }
    return if (negative) "-$body" else body
}
