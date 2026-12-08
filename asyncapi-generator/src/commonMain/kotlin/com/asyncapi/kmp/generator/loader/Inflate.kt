package com.asyncapi.kmp.generator.loader

/** Raw DEFLATE decoder (RFC 1951), common code (no `java.util.zip` / Node `zlib`: same on every target). */
internal class Inflate private constructor(private val src: ByteArray, private var pos: Int, private val maxSize: Long) {
    private var bitBuf = 0
    private var bitCnt = 0
    private var out = ByteArray(1024)
    private var outLen = 0

    private class Huffman(val counts: IntArray, val symbols: IntArray)

    private fun bits(n: Int): Int {
        var v = bitBuf
        while (bitCnt < n) {
            if (pos >= src.size) throw ZipFormatException("unexpected end of deflate data")
            v = v or ((src[pos++].toInt() and 0xff) shl bitCnt)
            bitCnt += 8
        }
        bitBuf = v ushr n
        bitCnt -= n
        return v and ((1 shl n) - 1)
    }

    private fun put(b: Int) {
        if (outLen == out.size) {
            if (outLen >= maxSize) throw ZipFormatException("entry larger than $maxSize bytes")
            out = out.copyOf(out.size * 2)
        }
        out[outLen++] = b.toByte()
    }

    /**
     * Canonical Huffman table. Over-subscribed codes are always rejected; incomplete ones too ([STRICT]), except
     * (as zlib, [ZLIB]) no codes at all or a single 1-bit code in a literal/length or distance table, and the
     * fixed distance table ([FIXED]).
     */
    private fun build(lengths: IntArray, n: Int, incomplete: Int = STRICT): Huffman {
        val counts = IntArray(16)
        for (i in 0 until n) counts[lengths[i]]++
        var left = 1
        var max = 0
        for (len in 1..15) {
            left = (left shl 1) - counts[len]
            if (left < 0) throw ZipFormatException("over-subscribed huffman code")
            if (counts[len] != 0) max = len
        }
        val allowed = when (incomplete) {
            FIXED -> true
            ZLIB -> max == 1
            else -> false
        }
        if (left > 0 && max != 0 && !allowed) throw ZipFormatException("incomplete huffman code")
        val offs = IntArray(16)
        for (i in 1 until 15) offs[i + 1] = offs[i] + counts[i]
        val symbols = IntArray(n)
        for (i in 0 until n) if (lengths[i] != 0) symbols[offs[lengths[i]]++] = i
        return Huffman(counts, symbols)
    }

    private fun decode(h: Huffman): Int {
        var code = 0
        var first = 0
        var index = 0
        for (len in 1..15) {
            code = code or bits(1)
            val count = h.counts[len]
            if (code - count < first) return h.symbols[index + (code - first)]
            index += count
            first += count
            first = first shl 1
            code = code shl 1
        }
        throw ZipFormatException("invalid huffman code")
    }

    private fun run(): ByteArray {
        do {
            val last = bits(1)
            when (bits(2)) {
                0 -> stored()
                1 -> codes(FIXED_LIT, FIXED_DIST)
                2 -> dynamic()
                else -> throw ZipFormatException("invalid deflate block type")
            }
        } while (last == 0)
        return out.copyOf(outLen)
    }

    private fun stored() {
        bitBuf = 0
        bitCnt = 0
        if (pos + 4 > src.size) throw ZipFormatException("unexpected end of deflate data")
        val len = (src[pos].toInt() and 0xff) or ((src[pos + 1].toInt() and 0xff) shl 8)
        val nlen = (src[pos + 2].toInt() and 0xff) or ((src[pos + 3].toInt() and 0xff) shl 8)
        if (len != nlen.inv() and 0xffff) throw ZipFormatException("corrupt stored block")
        pos += 4
        if (pos + len > src.size) throw ZipFormatException("unexpected end of deflate data")
        for (i in 0 until len) put(src[pos + i].toInt())
        pos += len
    }

    private fun dynamic() {
        val nlen = bits(5) + 257
        val ndist = bits(5) + 1
        val ncode = bits(4) + 4
        if (nlen > 286 || ndist > 30) throw ZipFormatException("bad dynamic block counts")
        val lengths = IntArray(320)
        for (i in 0 until ncode) lengths[ORDER[i]] = bits(3)
        val lencode = build(lengths, 19)
        if (lencode.counts[0] == 19) throw ZipFormatException("empty code length code")
        var idx = 0
        val all = IntArray(320)
        while (idx < nlen + ndist) {
            var sym = decode(lencode)
            if (sym < 16) {
                all[idx++] = sym
            } else {
                var prev = 0
                val rep: Int
                when (sym) {
                    16 -> {
                        if (idx == 0) throw ZipFormatException("bad repeat")
                        prev = all[idx - 1]
                        rep = 3 + bits(2)
                    }
                    17 -> rep = 3 + bits(3)
                    else -> rep = 11 + bits(7)
                }
                if (idx + rep > nlen + ndist) throw ZipFormatException("bad repeat")
                repeat(rep) { all[idx++] = prev }
            }
        }
        if (all[256] == 0) throw ZipFormatException("missing end-of-block code")
        val lit = build(all.copyOfRange(0, nlen).copyOf(320), nlen, incomplete = ZLIB)
        val dist = build(all.copyOfRange(nlen, nlen + ndist).copyOf(320), ndist, incomplete = ZLIB)
        codes(lit, dist)
    }

    private fun codes(lit: Huffman, dist: Huffman) {
        while (true) {
            var sym = decode(lit)
            if (sym < 256) {
                put(sym)
            } else if (sym == 256) {
                return
            } else {
                sym -= 257
                if (sym >= 29) throw ZipFormatException("invalid length symbol")
                val len = LEN_BASE[sym] + bits(LEN_EXTRA[sym])
                val ds = decode(dist)
                if (ds >= 30) throw ZipFormatException("invalid distance symbol")
                val d = DIST_BASE[ds] + bits(DIST_EXTRA[ds])
                if (d > outLen) throw ZipFormatException("distance too far back")
                repeat(len) { put(out[outLen - d].toInt()) }
            }
        }
    }

    companion object {
        private const val STRICT = 0
        private const val ZLIB = 1
        private const val FIXED = 2

        private val ORDER = intArrayOf(16, 17, 18, 0, 8, 7, 9, 6, 10, 5, 11, 4, 12, 3, 13, 2, 14, 1, 15)
        private val LEN_BASE = intArrayOf(3, 4, 5, 6, 7, 8, 9, 10, 11, 13, 15, 17, 19, 23, 27, 31, 35, 43, 51, 59, 67, 83, 99, 115, 131, 163, 195, 227, 258)
        private val LEN_EXTRA = intArrayOf(0, 0, 0, 0, 0, 0, 0, 0, 1, 1, 1, 1, 2, 2, 2, 2, 3, 3, 3, 3, 4, 4, 4, 4, 5, 5, 5, 5, 0)
        private val DIST_BASE = intArrayOf(1, 2, 3, 4, 5, 7, 9, 13, 17, 25, 33, 49, 65, 97, 129, 193, 257, 385, 513, 769, 1025, 1537, 2049, 3073, 4097, 6145, 8193, 12289, 16385, 24577)
        private val DIST_EXTRA = intArrayOf(0, 0, 0, 0, 1, 1, 2, 2, 3, 3, 4, 4, 5, 5, 6, 6, 7, 7, 8, 8, 9, 9, 10, 10, 11, 11, 12, 12, 13, 13)

        private val FIXED_LIT: Huffman
        private val FIXED_DIST: Huffman

        init {
            val l = IntArray(288)
            for (i in 0 until 144) l[i] = 8
            for (i in 144 until 256) l[i] = 9
            for (i in 256 until 280) l[i] = 7
            for (i in 280 until 288) l[i] = 8
            val tmp = Inflate(ByteArray(0), 0, 0)
            FIXED_LIT = tmp.build(l, 288)
            // 30 of 32 five-bit codes (RFC 1951 3.2.6): incomplete by definition
            FIXED_DIST = tmp.build(IntArray(30) { 5 }, 30, incomplete = FIXED)
        }

        /** Inflates raw deflate data starting at [offset]; fails when the result exceeds [maxSize] bytes. */
        fun inflate(src: ByteArray, offset: Int, maxSize: Long): ByteArray = Inflate(src, offset, maxSize).run()
    }
}
