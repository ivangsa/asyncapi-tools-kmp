package com.asyncapi.kmp.generator.html

import java.math.BigDecimal
import java.math.MathContext
import java.math.RoundingMode

/** Shortest round-trip digits, independent of the JDK's `Double.toString` (changed in JDK 19). */
internal actual fun jsNumberText(value: Double): String {
    if (value.isNaN()) return "NaN"
    if (value == 0.0) return "0"
    if (value.isInfinite()) return if (value > 0) "Infinity" else "-Infinity"
    val abs = kotlin.math.abs(value)
    val exact = BigDecimal(abs)
    for (p in 1..17) {
        val rounded = exact.round(MathContext(p, RoundingMode.HALF_EVEN))
        val ulp = rounded.ulp()
        val best = listOf(rounded, rounded.subtract(ulp), rounded.add(ulp))
            .filter { it.signum() > 0 && it.toDouble() == abs }
            .minByOrNull { it.subtract(exact).abs() }
            ?: continue
        val stripped = best.stripTrailingZeros()
        val digits = stripped.unscaledValue().toString()
        return formatJsNumber(value < 0, digits, digits.length - stripped.scale())
    }
    error("unreachable: 17 digits always round-trip a double")
}
