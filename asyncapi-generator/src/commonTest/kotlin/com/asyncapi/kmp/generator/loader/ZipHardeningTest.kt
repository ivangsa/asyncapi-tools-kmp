package com.asyncapi.kmp.generator.loader

import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

/**
 * Zip/inflate hardening. Fixtures made with Python `zlib`/`zipfile`-style writers (see the generating script in the
 * commit): stored block inside deflate, fixed Huffman (`Z_FIXED`), `'a' * 1000` (distance 1, length 258), a wrong CRC,
 * and two hand-built corrupt dynamic blocks.
 */
@OptIn(ExperimentalEncodingApi::class)
class ZipHardeningTest {
    private fun read(b64: String, maxTotal: Long = ZipArchive.MAX_TOTAL_BYTES) = ZipArchive.read(Base64.decode(b64), maxTotal)

    private fun failure(b64: String): String = assertFailsWith<ZipFormatException> { read(b64) }.message.orEmpty()

    @Test
    fun `stored block inside deflate`() {
        val e = read(STORED_ZIP_BASE64).single()
        assertEquals("s.txt", e.path)
        assertEquals(("stored block inside deflate " + "\u0000\u0001\u00ff").repeat(4), e.bytes.map { (it.toInt() and 0xff).toChar() }.joinToString(""))
    }

    @Test
    fun `fixed huffman block`() {
        assertEquals("fixed huffman block text, hello hello hello world\n".repeat(3), read(FIXED_ZIP_BASE64).single().bytes.decodeToString())
    }

    @Test
    fun `overlapping back reference (distance 1, length 258)`() {
        assertEquals("a".repeat(1000), read(OVERLAP_ZIP_BASE64).single().bytes.decodeToString())
    }

    @Test
    fun `CRC mismatch is rejected`() {
        assertTrue("CRC-32 mismatch" in failure(CRC_ZIP_BASE64))
    }

    @Test
    fun `over-subscribed huffman code is rejected`() {
        assertTrue("over-subscribed" in failure(OVERSUB_ZIP_BASE64))
    }

    @Test
    fun `zero-length end-of-block symbol is rejected`() {
        assertTrue("end-of-block" in failure(NOEOB_ZIP_BASE64))
    }

    @Test
    fun `total uncompressed size is capped`() {
        val zip = storedZip(mapOf("a" to "x".repeat(60), "b" to "y".repeat(60)))
        assertEquals(2, ZipArchive.read(zip, 120).size)
        assertTrue("uncompressed" in assertFailsWith<ZipFormatException> { ZipArchive.read(zip, 119) }.message.orEmpty())
        assertEquals(256L * 1024 * 1024, ZipArchive.MAX_TOTAL_BYTES)
    }

    @Test
    fun `bad archives become diagnostics, not exceptions`() = kotlinx.coroutines.test.runTest {
        val fs = MemoryFileSystem()
        fs.files["/bad.zip"] = Base64.decode(CRC_ZIP_BASE64)
        val result = TemplateSetLoader(fs, FakeHttp(), null).load("/bad.zip")
        assertEquals(listOf(TemplateSetLoader.INVALID_ARCHIVE), result.diagnostics.map { it.code })
    }
}

internal const val STORED_ZIP_BASE64: String =
    "UEsDBBQAAAAIAAAAAACYAY1cgQAAAHwAAAAFAAAAcy50eHQBfACD/3N0b3JlZCBibG9jayBpbnNpZGUgZGVmbGF0ZSAAAf9zdG9y" +
    "ZWQgYmxvY2sgaW5zaWRlIGRlZmxhdGUgAAH/c3RvcmVkIGJsb2NrIGluc2lkZSBkZWZsYXRlIAAB/3N0b3JlZCBibG9jayBpbnNp" +
    "ZGUgZGVmbGF0ZSAAAf9QSwECFAAUAAAACAAAAAAAmAGNXIEAAAB8AAAABQAAAAAAAAAAAAAAAAAAAAAAcy50eHRQSwUGAAAAAAEA" +
    "AQAzAAAApAAAAAAA"

internal const val FIXED_ZIP_BASE64: String =
    "UEsDBBQAAAAIAAAAAABrfiOULAAAAJYAAAAFAAAAZi50eHRLy6xITVHIKE1Ly03MU0jKyU/OVihJrSjRUchIzcnJRyHL84tyUrjS" +
    "6KADAFBLAQIUABQAAAAIAAAAAABrfiOULAAAAJYAAAAFAAAAAAAAAAAAAAAAAAAAAABmLnR4dFBLBQYAAAAAAQABADMAAABPAAAA" +
    "AAA="

internal const val OVERLAP_ZIP_BASE64: String =
    "UEsDBBQAAAAIAAAAAAAD2jiaCwAAAOgDAAAFAAAAby50eHRLTBwFo2AUDHcAAFBLAQIUABQAAAAIAAAAAAAD2jiaCwAAAOgDAAAF" +
    "AAAAAAAAAAAAAAAAAAAAAABvLnR4dFBLBQYAAAAAAQABADMAAAAuAAAAAAA="

internal const val CRC_ZIP_BASE64: String =
    "UEsDBBQAAAAIAAAAAABqfiOULAAAAJYAAAAFAAAAYy50eHRLy6xITVHIKE1Ly03MU0jKyU/OVihJrSjRUchIzcnJRyHL84tyUrjS" +
    "6KADAFBLAQIUABQAAAAIAAAAAABqfiOULAAAAJYAAAAFAAAAAAAAAAAAAAAAAAAAAABjLnR4dFBLBQYAAAAAAQABADMAAABPAAAA" +
    "AAA="

internal const val OVERSUB_ZIP_BASE64: String =
    "UEsDBBQAAAAIAAAAAACDFtyMBAAAAAEAAAAFAAAAeC50eHQFAJIEUEsBAhQAFAAAAAgAAAAAAIMW3IwEAAAAAQAAAAUAAAAAAAAA" +
    "AAAAAAAAAAAAAHgudHh0UEsFBgAAAAABAAEAMwAAACcAAAAAAA=="

internal const val NOEOB_ZIP_BASE64: String =
    "UEsDBBQAAAAIAAAAAACDFtyMJgAAAAEAAAAFAAAAeC50eHQFIAAkAwAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAFBL" +
    "AQIUABQAAAAIAAAAAACDFtyMJgAAAAEAAAAFAAAAAAAAAAAAAAAAAAAAAAB4LnR4dFBLBQYAAAAAAQABADMAAABJAAAAAAA="

