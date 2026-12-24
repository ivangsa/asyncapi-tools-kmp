package com.asyncapi.kmp.generator

import com.asyncapi.kmp.generator.loader.FakeHttp
import com.asyncapi.kmp.generator.loader.LoadOptions
import com.asyncapi.kmp.generator.loader.MemoryFileSystem
import com.asyncapi.kmp.generator.loader.TemplateSet
import com.asyncapi.kmp.generator.loader.TemplateSetLoader
import com.asyncapi.kmp.generator.loader.storedZip
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/** G.012 script helpers (`.js` files in `helpers/`, D38): contract in `docs/porting/rules/generator.md`. */
class ScriptHelpersTest {
    private val manifest = "name: s\ntemplates:\n  - {slot: common, template: t.hbs, target: '{{#if html}}t.html{{else}}t.txt{{/if}}'}\n"
    private val document: Map<String, Any?> = linkedMapOf("asyncapi" to "3.0.0", "info" to linkedMapOf("title" to "Lights", "version" to "1"))

    private suspend fun set(template: String, scripts: Map<String, String>): TemplateSet {
        val fs = MemoryFileSystem()
        fs.put("/set/asyncapi-template.yaml", manifest)
        fs.put("/set/t.hbs", template)
        for ((path, text) in scripts) fs.put("/set/$path", text)
        val result = TemplateSetLoader(fs, git = null).load("/set")
        return assertNotNull(result.set, result.diagnostics.toString())
    }

    private class Run(val result: GenerationResult, val output: MemoryOutput) {
        val text: String get() = output.readText("t.txt") ?: error("no output: ${result.diagnostics}")
        val html: String get() = output.readText("t.html") ?: error("no output: ${result.diagnostics}")
        val error get() = result.diagnostics.single()
    }

    private suspend fun run(
        template: String,
        script: String,
        options: Map<String, Any?> = emptyMap(),
        generator: TemplateGenerator = TemplateGenerator(),
    ): Run = run(template, mapOf("helpers/h.js" to script), options, generator)

    private suspend fun run(
        template: String,
        scripts: Map<String, String>,
        options: Map<String, Any?> = emptyMap(),
        generator: TemplateGenerator = TemplateGenerator(),
    ): Run {
        val output = MemoryOutput()
        return Run(generator.generate(document, set(template, scripts), options, output), output)
    }

    @Test
    fun `public top-level functions become helpers of the same name`() = runTest {
        val scripts = mapOf(
            "helpers/a.js" to "function _cap(s) { return s.charAt(0).toUpperCase() + s.slice(1); }\nfunction shout(s) { return s.toUpperCase(); }",
            // one context: b.js sees a.js's private function
            "helpers/b.js" to "function title(s) { return _cap(s); }\nvar notAHelper = function () { return 'x'; };",
            // below helpers/lib: not a helper script, ignored
            "helpers/lib/c.js" to "function nested() { return 'n'; }",
        )
        assertEquals("HI Abc", run("{{shout \"hi\"}} {{title \"abc\"}}", scripts).text)
        for (name in listOf("_cap", "notAHelper", "nested")) {
            val r = run("{{$name \"x\"}}", scripts)
            assertEquals(TemplateGenerator.TEMPLATE_FAILED, r.error.code, name)
            assertTrue("Missing helper" in r.error.message && name in r.error.message, r.error.message)
        }
    }

    @Test
    fun `helpers also work in when and target`() = runTest {
        val output = MemoryOutput()
        val fs = MemoryFileSystem()
        fs.put("/set/asyncapi-template.yaml", "name: s\ntemplates:\n  - {slot: common, template: t.hbs, target: '{{file \"x\"}}', when: '{{yes}}'}\n")
        fs.put("/set/t.hbs", "T")
        fs.put("/set/helpers/h.js", "function file(n) { return n + '.txt'; }\nfunction yes() { return true; }")
        val set = assertNotNull(TemplateSetLoader(fs, git = null).load("/set").set)
        val result = TemplateGenerator().generate(document, set, emptyMap(), output)
        assertEquals(emptyList(), result.diagnostics)
        assertEquals("T", output.readText("x.txt"))
    }

    @Test
    fun `a name clash with a built-in helper is an error`() = runTest {
        val library = object : HelperLibrary {
            override fun register(handlebars: com.asyncapi.kmp.handlebars.Handlebars, semantics: AsyncApiSemantics) = Unit
            override val helperNames: Set<String> get() = setOf("embed")
        }
        for (name in listOf("pascalCase", "each", "lookup", "embed")) {
            val r = run("x", "function ok() {}\nfunction $name() { return 1; }", generator = TemplateGenerator(listOf(library)))
            assertEquals(TemplateGenerator.SCRIPT_HELPER_CLASH, r.error.code, name)
            assertEquals("helpers/h.js", r.error.source)
            assertTrue("'$name'" in r.error.message, r.error.message)
            assertTrue(r.output.files.isEmpty())
        }
        // a private function may reuse the name
        assertEquals("1", run("{{one}}", "function _pascalCase() { return 1; }\nfunction one() { return _pascalCase(); }").text)
    }

    @Test
    fun `params hash root and name`() = runTest {
        val script = """
            function show(a, b, c, options) {
              return [a, b, c, options.hash.sep, options.hash.n, options.data.root.asyncapi.info.title, options.data.root.mode, options.name].join("|");
            }
            function count(options) { return arguments.length + ":" + Object.keys(options.hash).length; }
        """.trimIndent()
        val r = run("{{show \"x\" 2 missing sep=\"-\" n=1.5}} {{count}}", script, mapOf("mode" to "fast"))
        assertEquals("x|2||-|1.5|Lights|fast|show 1:0", r.text)
    }

    @Test
    fun `strings are escaped in double and raw in triple mustaches of HTML targets only`() = runTest { // OQ27
        val r = run("{{tag}} {{{tag}}} {{echo safe}}", "function tag() { return '<b>&</b>'; }\nfunction echo(s) { return s; }", mapOf("safe" to "a<b"))
        assertEquals("<b>&</b> <b>&</b> a<b", r.text)
        val h = run("{{tag}} {{{tag}}} {{echo safe}}", "function tag() { return '<b>&</b>'; }\nfunction echo(s) { return s; }", mapOf("safe" to "a<b", "html" to true))
        assertEquals("&lt;b&gt;&amp;&lt;/b&gt; <b>&</b> a&lt;b", h.html)
    }

    @Test
    fun `other values go through JS String`() = runTest {
        val script = """
            function obj() { return { toString: function () { return "OBJ"; } }; }
            function plain() { return { a: 1 }; }
            function arr() { return [1, "two", [3]]; }
            function num() { return 1.5; }
            function big() { return 1e21; }
            function int() { return 42; }
            function yes() { return true; }
            function no() { return false; }
        """.trimIndent()
        val r = run("{{obj}}|{{plain}}|{{arr}}|{{num}}|{{big}}|{{int}}|{{yes}}|{{no}}|{{#if (yes)}}Y{{/if}}{{#if (no)}}N{{else}}n{{/if}}", script)
        assertEquals("OBJ|[object Object]|1,two,3|1.5|1e+21|42|true|false|Yn", r.text)
    }

    @Test
    fun `arrays and plain objects are template values`() = runTest {
        val script = """
            function names(ops) { var out = []; for (var i = 0; i < ops.length; i++) if (out.indexOf(ops[i].ch) < 0) out.push(ops[i].ch); return out; }
            function point() { return { x: 1, y: [2, 3], nested: { z: "z" } }; }
            function empty() { return []; }
            function dates() { return new Date(0); }
            function jsMap() { return new Map(); }
            function fn() { return function () {}; }
        """.trimIndent()
        val ops = listOf(mapOf("ch" to "a"), mapOf("ch" to "b"), mapOf("ch" to "a"))
        val r = run(
            "{{#each (names ops)}}[{{this}}{{#if @last}}.{{/if}}]{{/each}} {{names ops}} {{#with (point)}}{{x}}-{{y.[1]}}-{{nested.z}}{{/with}} " +
                "{{point}} {{lookup (names ops) 1}} {{#if (empty)}}E{{else}}e{{/if}} {{#each (point)}}{{@key}};{{/each}} " +
                "{{#if (dates)}}D{{/if}} {{jsMap}} {{#if (fn)}}F{{/if}}",
            script,
            mapOf("ops" to ops),
        )
        assertEquals("[a][b.] a,b 1-3-z [object Object] b e x;y;nested; D [object Map] F", r.text)
    }

    @Test
    fun `views passed in come back by identity`() = runTest {
        val shared = linkedMapOf<String, Any?>("name" to "s")
        val list = listOf(shared, "x")
        val seen = mutableListOf<Any?>()
        val generator = TemplateGenerator(
            listOf(
                object : HelperLibrary {
                    override fun register(handlebars: com.asyncapi.kmp.handlebars.Handlebars, semantics: AsyncApiSemantics) {
                        handlebars.registerHelper("record", com.asyncapi.kmp.handlebars.Helper { _, options -> seen += options.params[0]; "" })
                    }
                    override val helperNames: Set<String> = setOf("record")
                },
            ),
        )
        val script = """
            function same(v) { return v; }
            function first(l) { return l[0]; }
            function wrap(l) { return [l, l[0]]; }
            function pick(m) { return { m: m }; }
        """.trimIndent()
        val r = run(
            "{{record (same shared)}}{{record (same list)}}{{record (first list)}}{{#each (wrap list)}}{{record this}}{{/each}}{{#with (pick shared)}}{{record m}}{{/with}}",
            script,
            mapOf("shared" to shared, "list" to list),
            generator,
        )
        assertEquals("", r.text)
        assertEquals(6, seen.size)
        assertTrue(seen[0] === shared && seen[1] === list && seen[2] === shared && seen[3] === list && seen[4] === shared && seen[5] === shared, seen.toString())
    }

    @Test
    fun `undefined and null render empty`() = runTest {
        val r = run("[{{u}}][{{n}}][{{{n}}}]{{#if (n)}}X{{/if}}", "function u() {}\nfunction n() { return null; }")
        assertEquals("[][][]", r.text)
    }

    @Test
    fun `cyclic context values are lazy live views`() = runTest {
        val cyclic = LinkedHashMap<String, Any?>()
        cyclic["name"] = "loop"
        cyclic["self"] = cyclic
        cyclic["items"] = listOf(cyclic, "b")
        val script = """
            function walk(c) { var x = c; for (var i = 0; i < 10000; i++) x = x.self; return x.name + ":" + Object.keys(c).join(","); }
            function same(c, options) { return c === options.data.root.cyc && c.items[0] === c; }
            function str(c) { return String(c) + "/" + c.items.length; }
            function json(c) { return JSON.stringify(c); }
            function mutate(c) { c.name = "x"; return "mutated"; }
        """.trimIndent()
        val r = run("{{walk cyc}} {{same cyc}} {{str cyc}}", script, mapOf("cyc" to cyclic))
        assertEquals("loop:name,self,items true [object Object]/2", r.text)
        // JSON of a cycle is a TypeError, not a hang; views are read-only
        for (helper in listOf("json", "mutate")) {
            val failed = run("{{$helper cyc}}", script, mapOf("cyc" to cyclic))
            assertEquals(TemplateGenerator.TEMPLATE_FAILED, failed.error.code, helper)
            assertTrue("TypeError" in failed.error.message, failed.error.message)
        }
        assertEquals("loop", cyclic["name"])
    }

    @Test
    fun `scripts are sandboxed`() = runTest {
        val r = run(
            "{{globals}}",
            "function globals() { return [typeof require, typeof process, typeof setTimeout, typeof setInterval, typeof console, typeof fetch].join(','); }",
        )
        assertEquals("undefined,undefined,undefined,undefined,undefined,undefined", r.text)
        val req = run("{{load}}", "function load() { return require('fs'); }")
        assertEquals(TemplateGenerator.TEMPLATE_FAILED, req.error.code)
        assertTrue("ReferenceError" in req.error.message || "require" in req.error.message, req.error.message)
    }

    @Test
    fun `runaway scripts are stopped`() = runTest {
        val top = run("x", "while (true) {}")
        assertEquals(TemplateGenerator.SCRIPT_FAILED, top.error.code)
        assertEquals("helpers/h.js", top.error.source)
        assertTrue("budget" in top.error.message, top.error.message)

        val call = run("{{spin}}", "function spin() { for (;;) {} }")
        assertEquals(TemplateGenerator.TEMPLATE_FAILED, call.error.code)
        assertTrue("budget" in call.error.message, call.error.message)

        val deep = run("{{rec 1}}", "function rec(n) { return rec(n + 1); }")
        assertEquals(TemplateGenerator.TEMPLATE_FAILED, deep.error.code)
    }

    @Test
    fun `script errors are diagnostics with the script path`() = runTest {
        val syntax = run("x", mapOf("helpers/a.js" to "function ok() {}", "helpers/b.js" to "function (broken {"))
        assertEquals(TemplateGenerator.SCRIPT_FAILED, syntax.error.code)
        assertEquals("helpers/b.js", syntax.error.source)
        assertTrue(syntax.output.files.isEmpty())

        val thrown = run("x", "throw new Error('nope');")
        assertEquals(TemplateGenerator.SCRIPT_FAILED, thrown.error.code)
        assertTrue("nope" in thrown.error.message, thrown.error.message)

        val inHelper = run("line1\n{{fail}}", "function fail() { throw new Error('bad helper'); }")
        assertEquals(TemplateGenerator.TEMPLATE_FAILED, inHelper.error.code)
        assertEquals("t.hbs", inHelper.error.source)
        assertTrue("bad helper" in inHelper.error.message, inHelper.error.message)
    }

    @Test
    fun `block use of a script helper is an error`() = runTest {
        val r = run("{{#h}}body{{/h}}", "function h() { return 'x'; }")
        assertEquals(TemplateGenerator.TEMPLATE_FAILED, r.error.code)
        assertTrue("block helper" in r.error.message, r.error.message)
    }

    @Test
    fun `scripts of a remote set run only when trusted`() = runTest {
        val url = "https://example.com/set.zip"
        val zip = storedZip(mapOf("asyncapi-template.yaml" to manifest, "t.hbs" to "{{hi}}", "helpers/h.js" to "function hi() { return 'hi'; }"))
        suspend fun load(trust: Boolean): TemplateSet {
            val loader = TemplateSetLoader(MemoryFileSystem(), FakeHttp(mutableMapOf(url to zip)), git = null)
            return assertNotNull(loader.load(url, LoadOptions(noCache = true, trustTemplateScripts = trust)).set)
        }
        val untrusted = MemoryOutput()
        val refused = TemplateGenerator().generate(document, load(false), emptyMap(), untrusted)
        assertEquals(TemplateSetLoader.SCRIPTS_UNTRUSTED, refused.diagnostics.single().code)
        assertTrue("--trust-template-scripts" in refused.diagnostics.single().message)
        assertTrue(untrusted.files.isEmpty())

        val trusted = MemoryOutput()
        assertTrue(TemplateGenerator().generate(document, load(true), emptyMap(), trusted).isSuccess)
        assertEquals("hi", trusted.readText("t.txt"))
    }
}
