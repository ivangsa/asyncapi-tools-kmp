package com.asyncapi.kmp.generator.loader

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Real platform file system (JVM `java.io`, Node `fs`) in a relative scratch directory (never the real `~`). */
class PlatformFileSystemTest {
    @Test
    fun `write list read delete`() {
        val fs = platformTemplateFileSystem()
        val dir = "loader-smoke-tmp"
        fs.deleteRecursively(dir)
        val bytes = byteArrayOf(0, 1, -1, 127, -128)
        fs.writeBytes("$dir/b/z.bin", bytes)
        fs.writeBytes("$dir/a.txt", "hi".encodeToByteArray())
        try {
            assertTrue(fs.isDirectory(dir) && fs.exists("$dir/a.txt") && !fs.isDirectory("$dir/a.txt"))
            assertEquals(listOf("a.txt", "b/z.bin"), fs.listFiles(dir))
            assertContentEquals(bytes, fs.readBytes("$dir/b/z.bin"))
            assertTrue(fs.home.isNotEmpty())
        } finally {
            fs.deleteRecursively(dir)
        }
        assertFalse(fs.exists(dir))
    }

    // Node throws plain JS Errors: they must surface as Kotlin exceptions (H1) so loader catch blocks see them.
    @Test
    fun `file system failures are Kotlin exceptions`() {
        val fs = platformTemplateFileSystem()
        assertFailsWith<Exception> { fs.readBytes("loader-smoke-missing/none.txt") }
        assertFailsWith<Exception> { fs.listFiles("loader-smoke-missing") }
    }

    @Test
    fun `fs failure while caching is a warning diagnostic, not a throw`() = kotlinx.coroutines.test.runTest {
        val fs = platformTemplateFileSystem()
        val dir = "loader-smoke-tmp-cache"
        fs.deleteRecursively(dir)
        fs.writeBytes("$dir/blocker", "file".encodeToByteArray())
        try {
            val http = FakeHttp()
            http.responses["https://example.com/set.zip"] = storedZip(mapOf("asyncapi-template.yaml" to MANIFEST, "a.hbs" to "A"))
            // cache root below a regular file: mkdir/write fail with a Node Error / IOException
            val result = TemplateSetLoader(fs, http, null, cacheRoot = "$dir/blocker/cache").load("https://example.com/set.zip")
            assertTrue(result.isValid)
            assertEquals(listOf(TemplateSetLoader.CACHE_WRITE_FAILED), result.diagnostics.map { it.code })
        } finally {
            fs.deleteRecursively(dir)
        }
    }

    @Test
    fun `unreadable zip is a diagnostic, not a throw`() = kotlinx.coroutines.test.runTest {
        val fs = platformTemplateFileSystem()
        val dir = "loader-smoke-tmp-zip"
        fs.deleteRecursively(dir)
        fs.writeBytes("$dir/sub.zip/placeholder", ByteArray(1))
        try {
            // a directory named *.zip is a (manifest-less) directory set: reported, not thrown
            val result = TemplateSetLoader(fs, FakeHttp(), null).load("$dir/sub.zip")
            assertEquals(listOf(TemplateSetLoader.MANIFEST_MISSING), result.diagnostics.map { it.code })
            val gone = TemplateSetLoader(fs, FakeHttp(), null).load("$dir/gone")
            assertEquals(listOf(TemplateSetLoader.NOT_FOUND), gone.diagnostics.map { it.code })
        } finally {
            fs.deleteRecursively(dir)
        }
    }
}
