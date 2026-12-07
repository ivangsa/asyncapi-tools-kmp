package com.asyncapi.kmp.modelina.util

import com.asyncapi.kmp.modelina.testing.fileExists
import com.asyncapi.kmp.modelina.testing.readTextFile
import com.asyncapi.kmp.modelina.testing.withTempDirectory
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails
import kotlin.test.assertFalse

/** Upstream: test/helpers/FileHelpers.spec.ts (`fs` mocks -> temp directory). */
class FileHelpersTest {
    // describe FileHelper > writerToFileSystem

    @Test
    fun `should write file content to correct location`() = withTempDirectory { dir ->
        writeToFileSystem(dir, "test/output.ts", "content")
        assertEquals("content", readTextFile("$dir/test/output.ts"))
    }

    @Test
    fun `should overwrite existing files`() = withTempDirectory { dir ->
        writeToFileSystem(dir, "output.ts", "old content")
        writeToFileSystem(dir, "output.ts", "content ü")
        assertEquals("content ü", readTextFile("$dir/output.ts"))
    }

    @Test
    fun `should handle rejected promises`() = withTempDirectory { dir ->
        // The parent directory cannot be created: a file has its name.
        writeToFileSystem(dir, "test", "not a directory")
        assertFails { writeToFileSystem(dir, "test/output.ts", "content") }
        assertFalse(fileExists("$dir/test/output.ts"))
    }
}
