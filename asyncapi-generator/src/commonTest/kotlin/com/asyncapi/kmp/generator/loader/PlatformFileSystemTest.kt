package com.asyncapi.kmp.generator.loader

import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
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
}
