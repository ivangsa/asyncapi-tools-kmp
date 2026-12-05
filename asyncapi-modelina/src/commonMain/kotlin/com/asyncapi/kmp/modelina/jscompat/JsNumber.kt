package com.asyncapi.kmp.modelina.jscompat

/**
 * JS `Number.prototype.toString()` / `String(n)` / template-literal formatting of a number (D15).
 * All numbers go through Double, like JS (Long values beyond 2^53 lose precision exactly as in JS).
 */
internal fun jsNumberToString(value: Number): String = jsDoubleToString(value.toDouble())

internal expect fun jsDoubleToString(value: Double): String

/**
 * ECMAScript Number::toString(x) layout, given the shortest round-trip decimal digits of |x|
 * and exponent n such that |x| = 0.digits × 10^n. Shared by platforms that compute digits themselves.
 */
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
