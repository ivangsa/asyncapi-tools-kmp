package com.asyncapi.kmp.generator.loader

/** Malformed or unsupported archive. */
internal class ZipFormatException(message: String) : Exception(message)

/**
 * Minimal ZIP reader (central directory; methods 0 = stored, 8 = deflate; no encryption, no zip64).
 * Entries come back in archive order with `/` separators; directories are skipped.
 * Entries with absolute or `..` paths (zip-slip) are rejected.
 */
internal object ZipArchive {
    const val MAX_ENTRY_BYTES: Long = 64L * 1024 * 1024

    /** Cap on the uncompressed size of all entries together (zip-bomb guard). */
    const val MAX_TOTAL_BYTES: Long = 256L * 1024 * 1024

    class Entry(val path: String, val bytes: ByteArray)

    fun read(zip: ByteArray, maxTotal: Long = MAX_TOTAL_BYTES): List<Entry> {
        val eocd = findEndOfCentralDirectory(zip)
        val count = u16(zip, eocd + 10)
        var p = u32(zip, eocd + 16)
        if (count == 0xffff || p == 0xffffffffL.toInt()) throw ZipFormatException("zip64 archives are not supported")
        val entries = ArrayList<Entry>()
        var total = 0L
        repeat(count) {
            if (p < 0 || p + 46 > zip.size || u32(zip, p) != 0x02014b50) throw ZipFormatException("bad central directory")
            val flags = u16(zip, p + 8)
            val method = u16(zip, p + 10)
            val crc = u32(zip, p + 16)
            val compSize = u32(zip, p + 20).toLong() and 0xffffffffL
            val size = u32(zip, p + 24).toLong() and 0xffffffffL
            val nameLen = u16(zip, p + 28)
            val extraLen = u16(zip, p + 30)
            val commentLen = u16(zip, p + 32)
            val local = u32(zip, p + 42)
            val name = zip.decodeToString(p + 46, p + 46 + nameLen)
            p += 46 + nameLen + extraLen + commentLen
            if (name.endsWith("/")) return@repeat
            if (flags and 1 != 0) throw ZipFormatException("encrypted entry '$name'")
            val path = safePath(name)
            if (local < 0 || local + 30 > zip.size || u32(zip, local) != 0x04034b50) throw ZipFormatException("bad local header for '$name'")
            val dataStart = local + 30 + u16(zip, local + 26) + u16(zip, local + 28)
            if (size > MAX_ENTRY_BYTES) throw ZipFormatException("entry '$name' larger than $MAX_ENTRY_BYTES bytes")
            if (total + size > maxTotal) throw ZipFormatException("archive larger than $maxTotal bytes uncompressed")
            val bytes = when (method) {
                0 -> {
                    if (dataStart + compSize > zip.size) throw ZipFormatException("truncated entry '$name'")
                    zip.copyOfRange(dataStart, dataStart + compSize.toInt())
                }
                8 -> Inflate.inflate(zip, dataStart, minOf(MAX_ENTRY_BYTES, maxTotal - total))
                else -> throw ZipFormatException("unsupported compression method $method for '$name'")
            }
            if (bytes.size.toLong() != size) throw ZipFormatException("size mismatch for '$name'")
            if (Crc32.of(bytes) != crc) throw ZipFormatException("CRC-32 mismatch for '$name'")
            total += bytes.size
            entries += Entry(path, bytes)
        }
        return entries
    }

    private fun safePath(name: String): String {
        val path = name.replace('\\', '/')
        if (path.startsWith("/") || (path.length > 1 && path[1] == ':') || path.split('/').any { it == ".." }) {
            throw ZipFormatException("unsafe entry path '$name'")
        }
        return path
    }

    private fun findEndOfCentralDirectory(zip: ByteArray): Int {
        var i = zip.size - 22
        val stop = maxOf(0, zip.size - 22 - 65535)
        while (i >= stop) {
            if (u32(zip, i) == 0x06054b50) return i
            i--
        }
        throw ZipFormatException("not a zip archive")
    }

    private fun u16(b: ByteArray, o: Int): Int = (b[o].toInt() and 0xff) or ((b[o + 1].toInt() and 0xff) shl 8)

    private fun u32(b: ByteArray, o: Int): Int = u16(b, o) or (u16(b, o + 2) shl 16)
}
