package com.asyncapi.kmp.generator.html

import com.asyncapi.kmp.generator.AsyncApiHelpers
import com.asyncapi.kmp.generator.MemoryOutput
import com.asyncapi.kmp.generator.TemplateGenerator
import com.asyncapi.kmp.generator.TemplateSetManifest
import com.asyncapi.kmp.generator.html.testing.CORPUS
import com.asyncapi.kmp.generator.html.testing.parseAsyncApiFile
import com.asyncapi.kmp.generator.loader.BuiltInTemplateSets
import com.asyncapi.kmp.generator.loader.TemplateSet
import com.asyncapi.kmp.generator.loader.TemplateSetLoader
import com.asyncapi.kmp.generator.loader.TemplateSetOrigin
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

/**
 * G.011: smoke tests of the built-in `html` set (D39): shell + embedded document + vendored react-component standalone
 * bundle. No browser: the output is checked structurally.
 */
class HtmlTemplateSetTest {
    private val documents = listOf("streetlights-kafka.yml", "simple.yml", "kraken-websocket-request-reply-multiple-channels.yml")

    private val generator = TemplateGenerator(listOf(HtmlTemplateSet.HELPERS))

    private fun parseJson(text: String): Any? = MiniJson.parse(text)

    private suspend fun htmlSet(): TemplateSet {
        val result = TemplateSetLoader(git = null, builtIns = HtmlTemplateSet.register(BuiltInTemplateSets.DEFAULT)).load("html")
        return assertNotNull(result.set, result.diagnostics.toString())
    }

    private suspend fun render(doc: String, vararg params: String, set: TemplateSet? = null): MemoryOutput {
        val s = set ?: htmlSet()
        val options = s.manifest.resolveOptions(params.toList())
        val output = MemoryOutput()
        val result = generator.generate(parseAsyncApiFile("$CORPUS/$doc"), s, assertNotNull(options.values, options.diagnostics.toString()), output)
        assertEquals(emptyList(), result.diagnostics, doc)
        return output
    }

    private fun script(html: String, id: String): String {
        val open = "<script id=\"$id\" type=\"application/json\">"
        val start = html.indexOf(open)
        assertTrue(start >= 0, "script $id")
        return html.substring(start + open.length, html.indexOf("</script>", start))
    }

    /** Key order kept (maps become entry lists); JSON numbers read as Long/Double, the document holds Int/Long/Double. */
    private fun normalize(v: Any?): Any? = when (v) {
        is Map<*, *> -> v.entries.map { it.key.toString() to normalize(it.value) }
        is List<*> -> v.map { normalize(it) }
        is Number -> v.toDouble()
        else -> v
    }

    @Test
    fun `built-in html set is registered`() = runTest(timeout = 3.minutes) {
        val set = htmlSet()
        assertEquals(TemplateSetOrigin.BUILT_IN, set.origin)
        assertEquals(
            setOf("baseHref", "singleFile", "outFilename", "favicon", "config", "version", "sidebarOrganization"),
            set.manifest.options.map { it.name }.toSet(),
        )
        assertTrue(set.helpers.isEmpty())
    }

    @Test
    fun `index html embeds the document and references the bundle`() = runTest(timeout = 3.minutes) {
        for (doc in documents) {
            val out = render(doc)
            assertEquals(
                listOf("css/asyncapi.min.css", "css/global.min.css", "index.html", "js/app.js", "js/asyncapi-ui.min.js"),
                out.files.keys.toList(),
                doc,
            )
            val html = out.readText("index.html")!!
            assertTrue(html.startsWith("<!DOCTYPE html>"), doc)
            assertContains(html, "<script src=\"js/asyncapi-ui.min.js\"")
            assertContains(html, "<script src=\"js/app.js\"")
            assertContains(html, "<link href=\"css/asyncapi.min.css\"")
            assertContains(html, "<div id=\"root\"></div>")
            assertContains(html, "href=\"data:image/x-icon;base64,")
            assertEquals(normalize(parseAsyncApiFile("$CORPUS/$doc")), normalize(parseJson(script(html, "asyncapi-document"))), doc)
            val config = parseJson(script(html, "asyncapi-config"))
            assertEquals(mapOf("show" to mapOf("sidebar" to true), "sidebar" to mapOf("showOperations" to "byDefault")), config)
            // the bundle is the vendored standalone one
            val bundle = out.readText("js/asyncapi-ui.min.js")!!
            assertTrue(bundle.length > 2_000_000, "bundle size ${bundle.length}")
            assertContains(bundle, "AsyncApiStandalone")
            assertContains(out.readText("js/app.js")!!, "AsyncApiStandalone.render")
            assertTrue(out.readText("css/asyncapi.min.css")!!.isNotEmpty())
        }
    }

    @Test
    fun `params are applied`() = runTest(timeout = 3.minutes) {
        val out = render(
            "streetlights-kafka.yml",
            "baseHref=/docs/", "outFilename=api.html", "favicon=https://example.com/f.ico", "version=9.9.9",
            "sidebarOrganization=byTags", """config={"show":{"sidebar":false,"info":true},"extra":1}""",
        )
        val html = out.readText("api.html")!!
        assertFalse("index.html" in out.files)
        assertContains(html, "<base href=\"/docs/\">")
        assertContains(html, "href=\"https://example.com/f.ico\"")
        assertFalse("data:image/x-icon" in html)
        assertContains(html, " 9.9.9 documentation</title>")
        val document = parseJson(script(html, "asyncapi-document")) as Map<*, *>
        assertEquals("9.9.9", (document["info"] as Map<*, *>)["version"])
        assertEquals(
            mapOf("show" to mapOf("sidebar" to false, "info" to true), "sidebar" to mapOf("showOperations" to "bySpecTags"), "extra" to 1L),
            parseJson(script(html, "asyncapi-config")),
        )
        val noRoot = render("simple.yml", "sidebarOrganization=byTagsNoRoot").readText("index.html")!!
        assertContains(script(noRoot, "asyncapi-config"), "\"showOperations\":\"byOperationsTags\"")
    }

    @Test
    fun `singleFile inlines scripts, styles and favicon`() = runTest(timeout = 3.minutes) {
        val out = render("streetlights-kafka.yml", "singleFile=true")
        assertEquals(listOf("index.html"), out.files.keys.toList())
        val html = out.readText("index.html")!!
        assertFalse("src=\"js/" in html)
        assertFalse("href=\"css/" in html)
        assertContains(html, "<style type=\"text/css\">")
        assertContains(html, "AsyncApiStandalone")
        assertContains(html, "AsyncApiStandalone.render")
        assertTrue(html.length > 2_900_000, "inlined size ${html.length}")
        // inlined code cannot close its script tag
        // document + config + two inline scripts: nothing in the inlined code closes a script tag
        assertEquals(4, Regex("</script", RegexOption.IGNORE_CASE).findAll(html).count())
        assertFalse("<!--" in html)
        assertFalse("</style" in html.substringBefore("</style>").substringAfter("<style type=\"text/css\">"))
        assertEquals(normalize(parseAsyncApiFile("$CORPUS/streetlights-kafka.yml")), normalize(parseJson(script(html, "asyncapi-document"))))
    }

    @Test
    fun `document text cannot break out of the script tag`() = runTest(timeout = 3.minutes) {
        val set = htmlSet()
        val doc = mapOf<String, Any?>(
            "asyncapi" to "3.0.0",
            "info" to mapOf("title" to "</script><script>alert(1)</script> <!-- & \u2028", "version" to "1"),
        )
        val output = MemoryOutput()
        val result = generator.generate(doc, set, assertNotNull(set.manifest.resolveOptions(emptyList()).values), output)
        assertEquals(emptyList(), result.diagnostics)
        val html = output.readText("index.html")!!
        assertFalse("<script>alert" in html)
        assertTrue("&lt;/script&gt;" in html, "title is HTML-escaped")
        assertEquals(normalize(doc), normalize(parseJson(script(html, "asyncapi-document"))))
    }

    @Test
    fun `cyclic document values are written as refs`() = runTest(timeout = 3.minutes) {
        val set = htmlSet()
        val a = linkedMapOf<String, Any?>("name" to "a")
        a["self"] = a
        val doc = mapOf<String, Any?>("asyncapi" to "3.0.0", "info" to mapOf("title" to "t", "version" to "1"), "components" to mapOf("schemas" to mapOf("A" to a)))
        val output = MemoryOutput()
        val result = generator.generate(doc, set, assertNotNull(set.manifest.resolveOptions(emptyList()).values), output)
        assertEquals(emptyList(), result.diagnostics)
        val schemas = ((parseJson(script(output.readText("index.html")!!, "asyncapi-document")) as Map<*, *>)["components"] as Map<*, *>)["schemas"] as Map<*, *>
        assertEquals(mapOf("name" to "a", "self" to mapOf("\$ref" to "#/components/schemas/A")), schemas["A"])
    }

    @Test
    fun `invalid params are diagnostics`() = runTest(timeout = 3.minutes) {
        val set = htmlSet()
        assertFalse(set.manifest.resolveOptions(listOf("sidebarOrganization=nope")).isValid)
        assertFalse(set.manifest.resolveOptions(listOf("singleFile=maybe")).isValid)
        val options = assertNotNull(set.manifest.resolveOptions(listOf("config=[1]")).values)
        val result = generator.generate(parseAsyncApiFile("$CORPUS/simple.yml"), set, options, MemoryOutput())
        assertFalse(result.isSuccess)
        assertContains(result.diagnostics.first().message, "must be a JSON object")
    }

    @Test
    fun `script and style escapes keep the text and its case`() {
        assertEquals("a<\\/script>b<\\/SCRIPT x<\\/Script", EmbedHelpers.escapeScript("a</script>b</SCRIPT x</Script"))
        // `<!--` → `<\x21--`: valid in u-flag regexes and strings; a `\` before `<` keeps its meaning
        assertEquals("/<\\x21--/u; \"<\\x21--\"; '\\<\\x21--'", EmbedHelpers.escapeScript("/<!--/u; \"<!--\"; '\\<!--'"))
        assertEquals("x<\\/style><\\/STYLE", EmbedHelpers.escapeStyle("x</style></STYLE"))
        assertEquals("no change <script> <!- ->", EmbedHelpers.escapeScript("no change <script> <!- ->"))
    }

    @Test
    fun `numbers are written as JS JSON stringify does`() {
        val sb = StringBuilder()
        MiniJson.write(sb, listOf(1, 2L, 100.0, 0.1, 1.5e-7, 1e21, 123456789012345680000.0, -0.0, 1.0 / 3, 2.5f, Double.NaN), null)
        assertEquals("[1,2,100,0.1,1.5e-7,1e+21,123456789012345680000,0,0.3333333333333333,2.5,null]", sb.toString())
    }

    @Test
    fun `html helper names are disjoint from the built-in library`() {
        // AsyncApiHelpers.NAMES includes the markdown set's md* helpers (G.010)
        assertEquals(emptySet(), HtmlTemplateSet.HELPER_NAMES intersect AsyncApiHelpers.NAMES)
        assertEquals(emptySet(), HtmlTemplateSet.HELPER_NAMES intersect TemplateSetManifest.RESERVED_OPTION_NAMES)
        assertEquals(emptySet(), AsyncApiHelpers.NAMES intersect TemplateSetManifest.RESERVED_OPTION_NAMES)
        assertTrue(AsyncApiHelpers.NAMES.any { it.startsWith("md") })
        assertEquals(AsyncApiHelpers.NAMES + HtmlTemplateSet.HELPER_NAMES, generator.builtInHelperNames)
    }
}
