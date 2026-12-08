package com.asyncapi.kmp.handlebars.runtime

import com.asyncapi.kmp.handlebars.CompileOptions
import com.asyncapi.kmp.handlebars.DataFrame
import com.asyncapi.kmp.handlebars.FilteringHandlebarsLogger
import com.asyncapi.kmp.handlebars.HandlebarsLogSink
import com.asyncapi.kmp.handlebars.HandlebarsLogger
import com.asyncapi.kmp.handlebars.Helper
import com.asyncapi.kmp.handlebars.RuntimeOptions
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Upstream: `spec/builtins.js`. Iterable / Symbol.iterator cases are not ported (no JS iterators). */
class BuiltinsRuntimeTest {
    private val goodbyes = listOf(
        mapOf("text" to "goodbye"),
        mapOf("text" to "Goodbye"),
        mapOf("text" to "GOODBYE"),
    )

    @Test
    fun `if`() {
        val string = "{{#if goodbye}}GOODBYE {{/if}}cruel {{world}}!"
        fun check(goodbye: Any?, expected: String) {
            val input = mutableMapOf<String, Any?>("world" to "world")
            if (goodbye !== Undefined) input["goodbye"] = goodbye
            assertEquals(expected, render(string, input))
        }
        check(true, "GOODBYE cruel world!")
        check("dummy", "GOODBYE cruel world!")
        check(false, "cruel world!")
        check(Undefined, "cruel world!")
        check(listOf("foo"), "GOODBYE cruel world!")
        check(emptyList<Any?>(), "cruel world!")
        check(0, "cruel world!")
        assertEquals(
            "GOODBYE cruel world!",
            render(
                "{{#if goodbye includeZero=true}}GOODBYE {{/if}}cruel {{world}}!",
                mapOf("goodbye" to 0, "world" to "world"),
            ),
        )
    }

    @Test
    fun `if with function argument`() {
        val string = "{{#if goodbye}}GOODBYE {{/if}}cruel {{world}}!"
        assertEquals(
            "GOODBYE cruel world!",
            render(string, mapOf("goodbye" to Helper { _, _ -> true }, "world" to "world")),
        )
        assertEquals(
            "GOODBYE cruel world!",
            render(string, mapOf("goodbye" to Helper { ctx, _ -> (ctx as Map<*, *>)["world"] }, "world" to "world")),
        )
        assertEquals(
            "cruel world!",
            render(string, mapOf("goodbye" to Helper { _, _ -> false }, "world" to "world")),
        )
        assertEquals(
            "cruel world!",
            render(string, mapOf("goodbye" to Helper { ctx, _ -> (ctx as Map<*, *>)["foo"] }, "world" to "world")),
        )
    }

    @Test
    fun `should not change the depth list`() {
        assertEquals(
            "GOODBYE cruel world!",
            render(
                "{{#with foo}}{{#if goodbye}}GOODBYE cruel {{../world}}!{{/if}}{{/with}}",
                mapOf("foo" to mapOf("goodbye" to true), "world" to "world"),
            ),
        )
    }

    @Test
    fun `with`() {
        assertEquals(
            "Alan Johnson",
            render(
                "{{#with person}}{{first}} {{last}}{{/with}}",
                mapOf("person" to mapOf("first" to "Alan", "last" to "Johnson")),
            ),
        )
    }

    @Test
    fun `with with function argument`() {
        assertEquals(
            "Alan Johnson",
            render(
                "{{#with person}}{{first}} {{last}}{{/with}}",
                mapOf("person" to Helper { _, _ -> mapOf("first" to "Alan", "last" to "Johnson") }),
            ),
        )
    }

    @Test
    fun `with with else`() {
        assertEquals(
            "Person is not present",
            render("{{#with person}}Person is present{{else}}Person is not present{{/with}}"),
        )
    }

    @Test
    fun `with provides block parameter`() {
        assertEquals(
            "Alan Johnson",
            render(
                "{{#with person as |foo|}}{{foo.first}} {{last}}{{/with}}",
                mapOf("person" to mapOf("first" to "Alan", "last" to "Johnson")),
            ),
        )
    }

    @Test
    fun `works when data is disabled`() {
        assertEquals(
            "Alan Johnson",
            render(
                "{{#with person as |foo|}}{{foo.first}} {{last}}{{/with}}",
                mapOf("person" to mapOf("first" to "Alan", "last" to "Johnson")),
                options = CompileOptions(data = false),
            ),
        )
    }

    @Test
    fun each() {
        val string = "{{#each goodbyes}}{{text}}! {{/each}}cruel {{world}}!"
        assertEquals(
            "goodbye! Goodbye! GOODBYE! cruel world!",
            render(string, mapOf("goodbyes" to goodbyes, "world" to "world")),
        )
        assertEquals(
            "cruel world!",
            render(string, mapOf("goodbyes" to emptyList<Any?>(), "world" to "world")),
        )
    }

    @Test
    fun `each without data`() {
        assertEquals(
            "goodbye! Goodbye! GOODBYE! cruel world!",
            render(
                "{{#each goodbyes}}{{text}}! {{/each}}cruel {{world}}!",
                mapOf("goodbyes" to goodbyes, "world" to "world"),
                options = CompileOptions(data = false),
            ),
        )
        assertEquals(
            "cruelworld",
            render(
                "{{#each .}}{{.}}{{/each}}",
                mapOf("goodbyes" to "cruel", "world" to "world"),
                options = CompileOptions(data = false),
            ),
        )
    }

    @Test
    fun `each without context`() {
        assertEquals("cruel !", render("{{#each goodbyes}}{{text}}! {{/each}}cruel {{world}}!", null))
    }

    @Test
    fun `each with an object and @key`() {
        val goodbyes = linkedMapOf(
            "<b>#1</b>" to mapOf("text" to "goodbye"),
            "2" to mapOf("text" to "GOODBYE"),
        )
        assertEquals(
            "&lt;b&gt;#1&lt;/b&gt;. goodbye! 2. GOODBYE! cruel world!",
            render(
                "{{#each goodbyes}}{{@key}}. {{text}}! {{/each}}cruel {{world}}!",
                mapOf("goodbyes" to goodbyes, "world" to "world"),
            ),
        )
        assertEquals(
            "cruel world!",
            render(
                "{{#each goodbyes}}{{@key}}. {{text}}! {{/each}}cruel {{world}}!",
                mapOf("goodbyes" to emptyMap<String, Any?>(), "world" to "world"),
            ),
        )
    }

    @Test
    fun `each with @index`() {
        assertEquals(
            "0. goodbye! 1. Goodbye! 2. GOODBYE! cruel world!",
            render(
                "{{#each goodbyes}}{{@index}}. {{text}}! {{/each}}cruel {{world}}!",
                mapOf("goodbyes" to goodbyes, "world" to "world"),
            ),
        )
    }

    @Test
    fun `each with nested @index`() {
        assertEquals(
            "0. goodbye! 0 1 2 After 0 1. Goodbye! 0 1 2 After 1 2. GOODBYE! 0 1 2 After 2 cruel world!",
            render(
                "{{#each goodbyes}}{{@index}}. {{text}}! {{#each ../goodbyes}}{{@index}} {{/each}}After {{@index}} {{/each}}{{@index}}cruel {{world}}!",
                mapOf("goodbyes" to goodbyes, "world" to "world"),
            ),
        )
    }

    @Test
    fun `each with block params`() {
        assertEquals(
            "0. goodbye!  0 0 0 1 After 0 1. Goodbye!  1 0 1 1 After 1 cruel world!",
            render(
                "{{#each goodbyes as |value index|}}{{index}}. {{value.text}}! {{#each ../goodbyes as |childValue childIndex|}} {{index}} {{childIndex}}{{/each}} After {{index}} {{/each}}{{index}}cruel {{world}}!",
                mapOf(
                    "goodbyes" to listOf(mapOf("text" to "goodbye"), mapOf("text" to "Goodbye")),
                    "world" to "world",
                ),
            ),
        )
    }

    @Test
    fun `each with block params and strict compilation`() {
        assertEquals(
            "0. goodbye!1. Goodbye!",
            render(
                "{{#each goodbyes as |value index|}}{{index}}. {{value.text}}!{{/each}}",
                mapOf("goodbyes" to listOf(mapOf("text" to "goodbye"), mapOf("text" to "Goodbye"))),
                options = CompileOptions(strict = true),
            ),
        )
    }

    @Test
    fun `each object with @index`() {
        assertEquals(
            "0. goodbye! 1. Goodbye! 2. GOODBYE! cruel world!",
            render(
                "{{#each goodbyes}}{{@index}}. {{text}}! {{/each}}cruel {{world}}!",
                mapOf(
                    "goodbyes" to linkedMapOf(
                        "a" to mapOf("text" to "goodbye"),
                        "b" to mapOf("text" to "Goodbye"),
                        "c" to mapOf("text" to "GOODBYE"),
                    ),
                    "world" to "world",
                ),
            ),
        )
    }

    @Test
    fun `each with @first`() {
        assertEquals(
            "goodbye! cruel world!",
            render(
                "{{#each goodbyes}}{{#if @first}}{{text}}! {{/if}}{{/each}}cruel {{world}}!",
                mapOf("goodbyes" to goodbyes, "world" to "world"),
            ),
        )
    }

    @Test
    fun `each with nested @first`() {
        assertEquals(
            "(goodbye! goodbye! goodbye!) (goodbye!) (goodbye!) cruel world!",
            render(
                "{{#each goodbyes}}({{#if @first}}{{text}}! {{/if}}{{#each ../goodbyes}}{{#if @first}}{{text}}!{{/if}}{{/each}}{{#if @first}} {{text}}!{{/if}}) {{/each}}cruel {{world}}!",
                mapOf("goodbyes" to goodbyes, "world" to "world"),
            ),
        )
    }

    @Test
    fun `each object with @first`() {
        assertEquals(
            "goodbye! cruel world!",
            render(
                "{{#each goodbyes}}{{#if @first}}{{text}}! {{/if}}{{/each}}cruel {{world}}!",
                mapOf(
                    "goodbyes" to linkedMapOf("foo" to mapOf("text" to "goodbye"), "bar" to mapOf("text" to "Goodbye")),
                    "world" to "world",
                ),
            ),
        )
    }

    @Test
    fun `each with @last`() {
        assertEquals(
            "GOODBYE! cruel world!",
            render(
                "{{#each goodbyes}}{{#if @last}}{{text}}! {{/if}}{{/each}}cruel {{world}}!",
                mapOf("goodbyes" to goodbyes, "world" to "world"),
            ),
        )
    }

    @Test
    fun `each object with @last`() {
        assertEquals(
            "Goodbye! cruel world!",
            render(
                "{{#each goodbyes}}{{#if @last}}{{text}}! {{/if}}{{/each}}cruel {{world}}!",
                mapOf(
                    "goodbyes" to linkedMapOf("foo" to mapOf("text" to "goodbye"), "bar" to mapOf("text" to "Goodbye")),
                    "world" to "world",
                ),
            ),
        )
    }

    @Test
    fun `each with nested @last`() {
        assertEquals(
            "(GOODBYE!) (GOODBYE!) (GOODBYE! GOODBYE! GOODBYE!) cruel world!",
            render(
                "{{#each goodbyes}}({{#if @last}}{{text}}! {{/if}}{{#each ../goodbyes}}{{#if @last}}{{text}}!{{/if}}{{/each}}{{#if @last}} {{text}}!{{/if}}) {{/each}}cruel {{world}}!",
                mapOf("goodbyes" to goodbyes, "world" to "world"),
            ),
        )
    }

    @Test
    fun `each with function argument`() {
        val string = "{{#each goodbyes}}{{text}}! {{/each}}cruel {{world}}!"
        assertEquals(
            "goodbye! Goodbye! GOODBYE! cruel world!",
            render(string, mapOf("goodbyes" to Helper { _, _ -> goodbyes }, "world" to "world")),
        )
        assertEquals(
            "cruel world!",
            render(string, mapOf("goodbyes" to emptyList<Any?>(), "world" to "world")),
        )
    }

    @Test
    fun `each object when last key is an empty string`() {
        assertEquals(
            "0. goodbye! 1. Goodbye! 2. GOODBYE! cruel world!",
            render(
                "{{#each goodbyes}}{{@index}}. {{text}}! {{/each}}cruel {{world}}!",
                mapOf(
                    "goodbyes" to linkedMapOf(
                        "a" to mapOf("text" to "goodbye"),
                        "b" to mapOf("text" to "Goodbye"),
                        "" to mapOf("text" to "GOODBYE"),
                    ),
                    "world" to "world",
                ),
            ),
        )
    }

    @Test
    fun `data passed to helpers`() {
        val data = DataFrame.create(null)
        data["exclaim"] = "!"
        val detect = Helper { _, options -> options.data?.get("exclaim") ?: "" }
        assertEquals(
            "a!b!c!",
            render(
                "{{#each letters}}{{this}}{{detectDataInsideEach}}{{/each}}",
                mapOf("letters" to listOf("a", "b", "c")),
                helpers = mapOf("detectDataInsideEach" to detect),
                runtime = RuntimeOptions(data = data),
            ),
        )
    }

    @Test
    fun `each on implicit context`() {
        assertMessage("Must pass iterator to #each") { render("{{#each}}{{text}}! {{/each}}cruel world!") }
    }

    @Test
    fun `each keeps the runtime options when extra arguments are passed`() {
        assertEquals(
            "ab",
            render("{{#each items extra}}{{.}}{{/each}}", mapOf("items" to listOf("a", "b"), "extra" to "nope")),
        )
    }

    @Test
    fun `each on a cyclic list`() {
        val list = mutableListOf<Any?>()
        list.add(list)
        assertEquals("", render("{{#each list}}{{.}}{{/each}}", mapOf("list" to list)))
        val map = linkedMapOf<String, Any?>()
        map["self"] = map
        assertEquals("[object Object]", render("{{#each .}}{{.}}{{/each}}", map))
    }

    @Test
    fun `should call logger at default level`() {
        val logger = MemLogger()
        assertEquals("", render("{{log blah}}", mapOf("blah" to "whee"), logger = logger))
        assertEquals(1, logger.level)
        assertEquals(listOf("whee"), logger.messages)
    }

    @Test
    fun `should call logger at data level`() {
        val logger = MemLogger()
        val data = DataFrame.create(null)
        data["level"] = "03"
        assertEquals(
            "",
            render(
                "{{log blah}}",
                mapOf("blah" to "whee"),
                runtime = RuntimeOptions(data = data),
                logger = logger,
            ),
        )
        assertEquals("03", logger.level)
        assertEquals(listOf("whee"), logger.messages)
    }

    @Test
    fun `should output to info`() {
        val seen = mutableListOf<Pair<String, List<Any?>>>()
        val logger = FilteringHandlebarsLogger(sink = HandlebarsLogSink { method, messages -> seen.add(method to messages) })
        assertEquals("", render("{{log blah}}", mapOf("blah" to "whee"), logger = logger))
        assertEquals(listOf("info" to listOf<Any?>("whee")), seen)
    }

    @Test
    fun `should log at data level`() {
        val seen = mutableListOf<String>()
        val logger = FilteringHandlebarsLogger(sink = HandlebarsLogSink { method, _ -> seen.add(method) })
        val data = DataFrame.create(null)
        data["level"] = "03"
        render("{{log blah}}", mapOf("blah" to "whee"), runtime = RuntimeOptions(data = data), logger = logger)
        assertEquals(listOf("error"), seen)
    }

    @Test
    fun `should handle missing logger`() {
        val seen = mutableListOf<String>()
        val logger = FilteringHandlebarsLogger(
            sink = HandlebarsLogSink { method, messages ->
                seen.add(method)
                assertEquals(listOf("whee"), messages)
            },
            missingMethods = setOf("error"),
        )
        val data = DataFrame.create(null)
        data["level"] = "03"
        render("{{log blah}}", mapOf("blah" to "whee"), runtime = RuntimeOptions(data = data), logger = logger)
        assertEquals(listOf("log"), seen)
    }

    @Test
    fun `should handle string log levels`() {
        val seen = mutableListOf<String>()
        val logger = FilteringHandlebarsLogger(sink = HandlebarsLogSink { method, _ -> seen.add(method) })
        val error = DataFrame.create(null)
        error["level"] = "error"
        render("{{log blah}}", mapOf("blah" to "whee"), runtime = RuntimeOptions(data = error), logger = logger)
        val upper = DataFrame.create(null)
        upper["level"] = "ERROR"
        render("{{log blah}}", mapOf("blah" to "whee"), runtime = RuntimeOptions(data = upper), logger = logger)
        assertEquals(listOf("error", "error"), seen)
    }

    @Test
    fun `should handle hash log levels`() {
        val seen = mutableListOf<String>()
        val logger = FilteringHandlebarsLogger(sink = HandlebarsLogSink { method, _ -> seen.add(method) })
        render("{{log blah level=\"error\"}}", mapOf("blah" to "whee"), logger = logger)
        assertEquals(listOf("error"), seen)
        seen.clear()
        render("{{log blah level=\"debug\"}}", mapOf("blah" to "whee"), logger = logger)
        assertEquals(emptyList<String>(), seen)
    }

    @Test
    fun `should pass multiple log arguments`() {
        val seen = mutableListOf<List<Any?>>()
        val logger = FilteringHandlebarsLogger(sink = HandlebarsLogSink { _, messages -> seen.add(messages) })
        assertEquals("", render("{{log blah \"foo\" 1}}", mapOf("blah" to "whee"), logger = logger))
        assertEquals(listOf(listOf<Any?>("whee", "foo", 1.0)), seen)
    }

    @Test
    fun `should pass zero log arguments`() {
        var called = false
        val logger = FilteringHandlebarsLogger(sink = HandlebarsLogSink { _, messages ->
            called = true
            assertEquals(emptyList(), messages)
        })
        assertEquals("", render("{{log}}", mapOf("blah" to "whee"), logger = logger))
        assertTrue(called)
    }

    @Test
    fun `should lookup arbitrary content`() {
        assertEquals(
            "foobar",
            render("{{#each goodbyes}}{{lookup ../data .}}{{/each}}", mapOf("goodbyes" to listOf(0, 1), "data" to listOf("foo", "bar"))),
        )
    }

    @Test
    fun `should not fail on undefined value`() {
        assertEquals(
            "",
            render("{{#each goodbyes}}{{lookup ../bar .}}{{/each}}", mapOf("goodbyes" to listOf(0, 1), "data" to listOf("foo", "bar"))),
        )
    }

    @Test
    fun `lookup reads properties of falsy values`() {
        assertEquals("", render("{{lookup zero \"nope\"}}", mapOf("zero" to 0)))
        assertEquals("", render("{{lookup flag \"nope\"}}", mapOf("flag" to false)))
        assertEquals("0", render("{{lookup empty \"length\"}}", mapOf("empty" to "")))
    }

    @Test
    fun `unless passes data to if`() {
        var seen = false
        val customIf = Helper { _, options ->
            seen = options.data?.get("marker") == "yes"
            options.inverse!!.apply(null, null)
        }
        val data = DataFrame.create(null)
        data["marker"] = "yes"
        assertEquals(
            "ok",
            render(
                "{{#unless flag}}ok{{/unless}}",
                mapOf("flag" to false),
                helpers = mapOf("if" to customIf),
                runtime = RuntimeOptions(data = data),
            ),
        )
        assertTrue(seen)
        assertFalse(false)
    }
}

private class MemLogger : HandlebarsLogger {
    var level: Any? = null
    var messages: List<Any?> = emptyList()

    override fun log(level: Any?, messages: List<Any?>) {
        this.level = level
        this.messages = messages
    }
}
