package com.asyncapi.kmp.generator.loader

/** CRC-32 (IEEE 802.3, as in ZIP). Common code: no `java.util.zip`. */
internal object Crc32 {
    private val table = IntArray(256) { n ->
        var c = n
        repeat(8) { c = if (c and 1 != 0) (c ushr 1) xor 0xEDB88320.toInt() else c ushr 1 }
        c
    }

    fun of(bytes: ByteArray): Int {
        var c = -1
        for (b in bytes) c = table[(c xor b.toInt()) and 0xff] xor (c ushr 8)
        return c.inv()
    }
}
