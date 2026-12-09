package com.asyncapi.kmp.generator.loader

import com.asyncapi.kmp.parser.AsyncApiDiagnosticSeverity
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalEncodingApi::class)
class TemplateSetLoaderTest {
    private val fs = MemoryFileSystem()
    private val http = FakeHttp()
    private val git = FakeGit().also { it.fs = fs }
    private fun loader(builtIns: BuiltInTemplateSets = BuiltInTemplateSets.DEFAULT, git: GitClient? = this.git) =
        TemplateSetLoader(fs, http, git, builtIns)

    private fun dirSet(root: String) {
        fs.put("$root/asyncapi-template.yaml", MANIFEST)
        fs.put("$root/a.hbs", "A\r\nB")
        fs.put("$root/z.bin", "bin")
        fs.put("$root/partials/header.hbs", "H")
        fs.put("$root/partials/sub/footer.handlebars", "F")
        fs.put("$root/helpers/up.js", "function up(s){return s}")
        fs.put("$root/helpers/_nested/x.js", "no")
        fs.put("$root/.git/config", "ignored")
    }

    @Test
    fun `sha256 vectors`() {
        assertEquals("e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855", Sha256.hex(""))
        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", Sha256.hex("abc"))
        assertEquals("16a9f7d739f26c6fbb772ebd1988ce24ac8fd245bce87d456582a46a5e5eab43", Sha256.hex("git+https://github.com/o/r.git#v1"))
    }

    @Test
    fun `loads a directory deterministically`() = runTest {
        dirSet("/sets/sdk")
        val result = loader().load("/sets/sdk")
        val set = assertNotNull(result.set, result.diagnostics.toString())
        assertEquals(TemplateSetOrigin.DIRECTORY, set.origin)
        assertEquals("sdk", set.manifest.name)
        assertEquals(
            listOf("a.hbs", "asyncapi-template.yaml", "helpers/_nested/x.js", "helpers/up.js", "partials/header.hbs", "partials/sub/footer.handlebars", "z.bin"),
            set.filePaths,
        )
        assertEquals("A\nB", set.readText("a.hbs"))
        assertContentEquals("bin".encodeToByteArray(), set.readBytes("z.bin"))
        assertEquals(listOf("header", "sub/footer"), set.partials.keys.toList())
        assertEquals(listOf("helpers/up.js"), set.helpers.map { it.path })
        assertTrue(set.helpers.single().trusted)
        assertTrue(result.diagnostics.isEmpty())
        assertFalse(set.fromCache)
    }

    @Test
    fun `directory problems are diagnostics`() = runTest {
        fs.put("/empty/readme.md", "x")
        assertEquals(TemplateSetLoader.MANIFEST_MISSING, loader().load("/empty").diagnostics.single().code)
        fs.put("/bad/asyncapi-template.yaml", "templates: 3")
        val bad = loader().load("/bad")
        assertNull(bad.set)
        assertTrue(bad.diagnostics.all { it.severity == AsyncApiDiagnosticSeverity.ERROR })
        fs.put("/nofile/asyncapi-template.yaml", MANIFEST)
        val missing = loader().load("/nofile").diagnostics.single()
        assertEquals(TemplateSetLoader.FILE_MISSING, missing.code)
        assertEquals("/templates/0/template", missing.pointer)
        assertEquals(TemplateSetLoader.NOT_FOUND, loader().load("/nope").diagnostics.single().code)
        assertEquals(TemplateSetLoader.NOT_FOUND, loader().load(" ").diagnostics.single().code)
    }

    @Test
    fun `loads a stored zip file`() = runTest {
        fs.files["/sets/sdk.zip"] = storedZip(mapOf("asyncapi-template.yaml" to MANIFEST, "a.hbs" to "A", "partials/p.hbs" to "P"))
        val set = assertNotNull(loader().load("/sets/sdk.zip").set)
        assertEquals(TemplateSetOrigin.ZIP, set.origin)
        assertEquals(listOf("p"), set.partials.keys.toList())
    }

    @Test
    fun `strips the single top-level directory of an archive`() = runTest {
        fs.files["/sdk.zip"] = storedZip(mapOf("sdk-main/asyncapi-template.yaml" to MANIFEST, "sdk-main/a.hbs" to "A"))
        val set = assertNotNull(loader().load("/sdk.zip").set)
        assertEquals(listOf("a.hbs", "asyncapi-template.yaml"), set.filePaths)
    }

    @Test
    fun `inflates a deflate-compressed zip`() = runTest {
        fs.files["/d.zip"] = Base64.decode(DEFLATED_ZIP_BASE64)
        val set = assertNotNull(loader().load("/d.zip").set)
        assertEquals("zipped", set.manifest.name)
        assertEquals(bigTemplate(), set.readText("big.hbs"))
        assertEquals("partial {{x}}\n", set.partials["p"])
        assertEquals("function up(s){return s.toUpperCase();}\n", set.helpers.single().source)
    }

    @Test
    fun `invalid zips are diagnostics`() = runTest {
        fs.files["/junk.zip"] = "not a zip at all".encodeToByteArray()
        assertEquals(TemplateSetLoader.INVALID_ARCHIVE, loader().load("/junk.zip").diagnostics.single().code)
        fs.files["/slip.zip"] = storedZip(mapOf("../evil.txt" to "x", "asyncapi-template.yaml" to MANIFEST))
        val slip = loader().load("/slip.zip").diagnostics.single()
        assertEquals(TemplateSetLoader.INVALID_ARCHIVE, slip.code)
        assertTrue("unsafe" in slip.message)
        val truncated = Base64.decode(DEFLATED_ZIP_BASE64).let { it.copyOf(it.size - 40) }
        fs.files["/t.zip"] = truncated
        assertEquals(TemplateSetLoader.INVALID_ARCHIVE, loader().load("/t.zip").diagnostics.single().code)
    }

    private val url = "https://example.com/sdk.zip"
    private val remoteZip get() = storedZip(
        mapOf("asyncapi-template.yaml" to MANIFEST, "a.hbs" to "A", "helpers/h.js" to "function h(){}"),
    )

    @Test
    fun `https zip is cached under the home hash and reused`() = runTest {
        http.responses[url] = remoteZip
        val l = loader()
        val first = l.load(url)
        val set = assertNotNull(first.set)
        assertEquals(TemplateSetOrigin.HTTPS, set.origin)
        assertFalse(set.fromCache)
        val dir = "/home/u/.asyncapi/templates/${Sha256.hex(url)}"
        assertEquals(dir, l.cacheDirectory(url))
        assertTrue(fs.exists("$dir/asyncapi-template.yaml") && fs.exists("$dir/.complete"))

        http.responses.clear()
        val second = l.load(url)
        assertTrue(assertNotNull(second.set).fromCache)
        assertEquals(1, http.calls.size)
        assertEquals(set.filePaths, second.set!!.filePaths)
    }

    @Test
    fun `no-cache bypasses and does not write the cache`() = runTest {
        http.responses[url] = remoteZip
        val l = loader()
        assertNotNull(l.load(url, LoadOptions(noCache = true)).set)
        assertFalse(fs.exists(l.cacheDirectory(url)))
        l.load(url)
        l.load(url, LoadOptions(noCache = true))
        assertEquals(3, http.calls.size)
    }

    @Test
    fun `incomplete or corrupt cache entry is refetched`() = runTest {
        http.responses[url] = remoteZip
        val l = loader()
        fs.put("${l.cacheDirectory(url)}/asyncapi-template.yaml", MANIFEST) // no .complete marker
        assertFalse(assertNotNull(l.load(url).set).fromCache)
        fs.put("${l.cacheDirectory(url)}/asyncapi-template.yaml", "templates: 3")
        assertFalse(assertNotNull(l.load(url).set).fromCache)
        assertEquals(2, http.calls.size)
    }

    @Test
    fun `remote helper scripts are untrusted unless trusted explicitly`() = runTest {
        http.responses[url] = remoteZip
        val untrusted = loader().load(url, LoadOptions(noCache = true))
        assertFalse(untrusted.set!!.helpers.single().trusted)
        assertEquals(TemplateSetLoader.SCRIPTS_UNTRUSTED, untrusted.diagnostics.single().code)
        assertEquals(AsyncApiDiagnosticSeverity.WARNING, untrusted.diagnostics.single().severity)
        val trusted = loader().load(url, LoadOptions(trustTemplateScripts = true))
        assertTrue(trusted.set!!.helpers.single().trusted)
        assertTrue(trusted.diagnostics.isEmpty())
        // the cache does not keep trust
        val cached = loader().load(url)
        assertTrue(cached.set!!.fromCache)
        assertFalse(cached.set!!.helpers.single().trusted)
    }

    @Test
    fun `http failures are diagnostics`() = runTest {
        assertEquals(TemplateSetLoader.FETCH_FAILED, loader().load(url).diagnostics.single().code)
        http.failing += url
        val failed = loader().load(url).diagnostics.single()
        assertEquals(TemplateSetLoader.FETCH_FAILED, failed.code)
        assertTrue("connection refused" in failed.message)
        assertEquals(TemplateSetLoader.INSECURE_URL, loader().load("http://example.com/x.zip").diagnostics.single().code)
    }

    @Test
    fun `auth headers are passed per URL`() = runTest {
        http.responses[url] = remoteZip
        loader().load(url, LoadOptions(noCache = true, headers = { mapOf("Authorization" to "Bearer t") }))
        assertEquals("Bearer t", http.headersSeen.single()["Authorization"])
    }

    @Test
    fun `git github uses the archive with ref and subdir`() = runTest {
        val spec = "git+https://github.com/o/r.git#v1:sets/java"
        http.responses["https://github.com/o/r/archive/v1.zip"] = storedZip(
            mapOf("r-1/README.md" to "x", "r-1/sets/java/asyncapi-template.yaml" to MANIFEST, "r-1/sets/java/a.hbs" to "A"),
        )
        val set = assertNotNull(loader().load(spec).set)
        assertEquals(TemplateSetOrigin.GIT, set.origin)
        assertEquals(listOf("a.hbs", "asyncapi-template.yaml"), set.filePaths)
        assertTrue(git.clones.isEmpty())
        assertTrue(assertNotNull(loader().load(spec).set).fromCache)
    }

    @Test
    fun `git without ref downloads HEAD`() = runTest {
        http.responses["https://github.com/o/r/archive/HEAD.zip"] = storedZip(mapOf("r-x/asyncapi-template.yaml" to MANIFEST, "r-x/a.hbs" to "A"))
        assertNotNull(loader().load("git+https://github.com/o/r").set)
        assertEquals(
            "https://gitlab.com/g/s/r/-/archive/main/r-main.zip",
            GitSpec.parse("git+https://gitlab.com/g/s/r.git#main")!!.archiveUrl(),
        )
        assertEquals("https://bitbucket.org/o/r/get/v2.zip", GitSpec.parse("git+https://bitbucket.org/o/r.git#v2")!!.archiveUrl())
    }

    @Test
    fun `git falls back to the git client for other hosts and failed downloads`() = runTest {
        val client = FakeGit(mapOf("asyncapi-template.yaml" to MANIFEST, "a.hbs" to "A", "sub/asyncapi-template.yaml" to MANIFEST, "sub/a.hbs" to "B"))
        client.fs = fs
        val spec = "git+https://git.example.com/team/sets.git#dev:sub"
        val set = assertNotNull(loader(git = client).load(spec).set, "git")
        assertEquals("B", set.readText("a.hbs"))
        assertEquals(Triple("https://git.example.com/team/sets.git", "dev", "${loader().cacheDirectory(spec)}.clone"), client.clones.single())
        assertTrue(http.calls.isEmpty())
        assertTrue(fs.files.keys.none { it.endsWith(".clone") || ".clone/" in it }, "temp clone removed")

        val gh = loader(git = client).load("git+https://github.com/o/r.git#v9")
        assertNotNull(gh.set)
        assertEquals("https://github.com/o/r/archive/v9.zip", http.calls.single())
    }

    @Test
    fun `git problems are diagnostics`() = runTest {
        assertEquals(TemplateSetLoader.INVALID_GIT_SPEC, loader().load("git+https://github.com").diagnostics.single().code)
        assertEquals(TemplateSetLoader.INVALID_GIT_SPEC, loader().load("git+ssh://github.com/o/r.git").diagnostics.single().code)
        assertEquals(TemplateSetLoader.GIT_UNAVAILABLE, loader(git = null).load("git+https://git.example.com/o/r.git").diagnostics.last().code)
        val failing = FakeGit(error = "fatal: not found").also { it.fs = fs }
        val d = loader(git = failing).load("git+https://git.example.com/o/r.git").diagnostics.last()
        assertEquals(TemplateSetLoader.GIT_FAILED, d.code)
        assertTrue("fatal: not found" in d.message)
    }

    @Test
    fun `built-in registry`() = runTest {
        val l = loader(BuiltInTemplateSets.empty().with("markdown", mapOf("asyncapi-template.yaml" to MANIFEST, "a.hbs" to "A")))
        val set = assertNotNull(l.load("markdown").set)
        assertEquals(TemplateSetOrigin.BUILT_IN, set.origin)
        assertTrue(set.helpers.isEmpty())
        // reserved but unregistered
        val html = loader().load("html")
        assertNull(html.set)
        assertEquals(TemplateSetLoader.NOT_FOUND, html.diagnostics.single().code)
        assertTrue("not available yet" in html.diagnostics.single().message)
        assertEquals(listOf("markdown"), BuiltInTemplateSets.DEFAULT.names)
        assertEquals(emptyList(), BuiltInTemplateSets.empty().names)
        assertEquals(listOf("markdown", "html"), BuiltInTemplateSets.RESERVED)
    }
}
