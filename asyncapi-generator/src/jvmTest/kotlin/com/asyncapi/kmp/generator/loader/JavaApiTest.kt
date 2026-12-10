package com.asyncapi.kmp.generator.loader

import java.io.File
import java.nio.file.Files
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Java-facing API (D9): blocking facades, blocking SAM adapters, `HeaderProvider` lambdas, symlink-safe walk. */
class JavaApiTest {
    private val manifest = "name: sdk\ntemplates:\n  - {slot: common, template: a.hbs, target: a.txt}\n"

    @Test
    fun `blocking manifest parse`() {
        val result = JavaTemplateSetManifest.parse(manifest)
        assertTrue(result.isValid)
        assertEquals("sdk", result.manifest!!.name)
        assertFalse(JavaTemplateSetManifest.parse("::: not yaml [", "x.yaml").isValid)
    }

    @Test
    fun `blocking loader with blocking http and git adapters and header lambda`() {
        val seen = mutableListOf<Map<String, String>>()
        val zip = storedZip(mapOf("asyncapi-template.yaml" to manifest, "a.hbs" to "A"))
        val http = BlockingTemplateHttp { url, headers ->
            seen += headers
            if (url == "https://example.com/set.zip") HttpResponse(200, zip) else HttpResponse(404, ByteArray(0))
        }
        val dir = Files.createTempDirectory("loader-java").toFile()
        try {
            val loader = JavaTemplateSetLoader(null, http, BlockingGitClient { _, _, _ -> "no git" }, File(dir, "cache").path)
            val options = LoadOptions(true, false, HeaderProvider { mapOf("Authorization" to "Bearer t") })
            val result = loader.load("https://example.com/set.zip", options)
            assertTrue(result.isValid, result.diagnostics.toString())
            assertEquals(listOf(mapOf("Authorization" to "Bearer t")), seen)
            assertTrue(File(dir, "cache").exists(), "noCache refreshes the cache entry (OQ28)")
            val missing = loader.load("https://example.com/other.zip")
            assertEquals(listOf(TemplateSetLoader.HTTP_STATUS), missing.diagnostics.map { it.code })
        } finally {
            dir.deleteRecursively()
        }
    }

    @Test
    fun `listFiles does not follow symlinked directories`() {
        val root = Files.createTempDirectory("loader-walk").toFile()
        try {
            File(root, "a.txt").writeText("a")
            try {
                Files.createSymbolicLink(File(root, "loop").toPath(), root.toPath())
            } catch (e: Exception) {
                return // symlinks not permitted on this machine
            }
            assertEquals(listOf("a.txt"), platformTemplateFileSystem().listFiles(root.path))
        } finally {
            root.deleteRecursively()
        }
    }
}
