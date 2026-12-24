package com.asyncapi.kmp.generator

import com.asyncapi.kmp.generator.loader.BuiltInTemplateSets
import com.asyncapi.kmp.generator.loader.TemplateSet
import com.asyncapi.kmp.generator.loader.TemplateSetLoader
import com.asyncapi.kmp.generator.loader.TemplateSetOrigin
import com.asyncapi.kmp.generator.loader.platformTemplateFileSystem
import com.asyncapi.kmp.generator.testing.TestPaths
import com.asyncapi.kmp.generator.testing.parseAsyncApiFile
import com.asyncapi.kmp.generator.testing.parseJson
import com.asyncapi.kmp.generator.testing.readTextFileLf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.test.fail
import kotlin.time.Duration.Companion.minutes

/**
 * G.010: the built-in `markdown` set against the markdown-template 2.0.0 goldens (`testing/oracle/markdown`, D39): every
 * case of `goldens/index.json`, byte-exact after LF normalization, no exceptions.
 */
class MarkdownTemplateSetTest {
    private val oracle = "${TestPaths.REPO}/testing/oracle/markdown"

    private suspend fun markdownSet(): TemplateSet {
        val result = TemplateSetLoader(platformTemplateFileSystem(), git = null).load("markdown")
        val set = assertNotNull(result.set, result.diagnostics.toString())
        assertEquals(TemplateSetOrigin.BUILT_IN, set.origin)
        return set
    }

    @Test
    fun `markdown set matches every markdown-template golden`() = runTest(timeout = 10.minutes) {
        val index = parseJson(readTextFileLf("$oracle/goldens/index.json")) as Map<*, *>
        val cases = index["cases"] as List<*>
        assertTrue(cases.size >= 30, "cases: ${cases.size}")
        val set = markdownSet()
        val failures = mutableListOf<String>()
        for (entry in cases) {
            entry as Map<*, *>
            val name = entry["case"] as String
            val params = (entry["params"] as Map<*, *>).entries.associate { (k, v) -> k.toString() to v }.toMutableMap()
            // what the CLI does with a `file` option: read and parse it
            (params["frontMatter"] as? String)?.let { params["frontMatter"] = parseYaml(readTextFileLf("$oracle/$it"), it) }
            val options = set.manifest.resolveOptions(emptyList(), params)
            val values = assertNotNull(options.values, "$name: ${options.diagnostics}")
            val document = parseAsyncApiFile("${TestPaths.REPO}/testing/oracle/${entry["document"]}")
            val output = MemoryOutput()
            val result = TemplateGenerator().generate(document, set, values, output)
            assertEquals(emptyList(), result.diagnostics, name)
            val file = entry["file"] as String
            assertEquals(listOf(file), output.files.keys.toList(), name)
            val expected = readTextFileLf("$oracle/goldens/$name.md")
            val actual = output.readText(file)!!.replace("\r\n", "\n")
            if (expected != actual) failures += "$name:\n${firstDifference(expected, actual)}"
        }
        if (failures.isNotEmpty()) fail("${failures.size}/${cases.size} goldens differ:\n${failures.joinToString("\n")}")
    }

    @Test
    fun `markdown is registered as a built-in set`() {
        assertTrue("markdown" in BuiltInTemplateSets.DEFAULT.names)
    }

    private fun firstDifference(expected: String, actual: String): String {
        val e = expected.lines()
        val a = actual.lines()
        val i = (0 until maxOf(e.size, a.size)).first { e.getOrNull(it) != a.getOrNull(it) }
        val from = maxOf(0, i - 3)
        val ctx = { l: List<String> -> (from..minOf(i + 3, l.size - 1)).joinToString("\n") { "  ${it + 1}: ${l[it]}" } }
        return "line ${i + 1}\n expected:\n${ctx(e)}\n actual:\n${ctx(a)}"
    }
}
