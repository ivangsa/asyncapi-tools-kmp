package com.asyncapi.kmp.cli.testing

/** Zip archive of [entries] (path → UTF-8 text), stored (method 0): a remote template set for [FakeTransport]. */
internal fun storedZip(entries: Map<String, String>): ByteArray {
    val out = ArrayList<Byte>()
    val central = ArrayList<Byte>()
    fun le(v: Long, n: Int, to: MutableList<Byte>) { for (i in 0 until n) to.add((v ushr (8 * i)).toByte()) }
    for ((name, text) in entries) {
        val nameB = name.encodeToByteArray()
        val data = text.encodeToByteArray()
        val offset = out.size.toLong()
        val crc = crc32(data)
        le(0x04034b50, 4, out); le(20, 2, out); le(0, 2, out); le(0, 2, out); le(0, 4, out); le(crc, 4, out)
        le(data.size.toLong(), 4, out); le(data.size.toLong(), 4, out); le(nameB.size.toLong(), 2, out); le(0, 2, out)
        out.addAll(nameB.toList()); out.addAll(data.toList())
        le(0x02014b50, 4, central); le(20, 2, central); le(20, 2, central); le(0, 2, central); le(0, 2, central)
        le(0, 4, central); le(crc, 4, central); le(data.size.toLong(), 4, central); le(data.size.toLong(), 4, central)
        le(nameB.size.toLong(), 2, central); le(0, 2, central); le(0, 2, central); le(0, 2, central); le(0, 2, central)
        le(0, 4, central); le(offset, 4, central); central.addAll(nameB.toList())
    }
    val cdOffset = out.size.toLong()
    out.addAll(central)
    le(0x06054b50, 4, out); le(0, 2, out); le(0, 2, out)
    le(entries.size.toLong(), 2, out); le(entries.size.toLong(), 2, out)
    le(central.size.toLong(), 4, out); le(cdOffset, 4, out); le(0, 2, out)
    return out.toByteArray()
}

private fun crc32(data: ByteArray): Long {
    var crc = 0xffffffffL
    for (b in data) {
        crc = crc xor (b.toLong() and 0xff)
        repeat(8) { crc = if (crc and 1L != 0L) (crc ushr 1) xor 0xedb88320L else crc ushr 1 }
    }
    return crc xor 0xffffffffL
}
