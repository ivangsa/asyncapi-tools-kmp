package com.asyncapi.kmp.handlebars.runtime

import com.asyncapi.kmp.handlebars.BlockOptions
import com.asyncapi.kmp.handlebars.CompileOptions
import com.asyncapi.kmp.handlebars.Helper
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Upstream: `spec/blocks.js`. User-registered decorators stay out of scope (D37 / H.004).
 */
class BlocksRuntimeTest {
    @Test
    fun `empty block`() {
        assertEquals("", render("{{#people}}{{name}}{{/people}}"))
        assertEquals("", render("{{#people}}{{name}}{{/people}}", mapOf("people" to emptyList<Any?>())))
        assertEquals("Ada", render("{{#people}}{{name}}{{/people}}", mapOf("people" to mapOf("name" to "Ada"))))
        val bare = "{{#goodbyes}}{{/goodbyes}}cruel {{world}}!"
        val world = mapOf("world" to "world")
        assertEquals(
            "cruel world!",
            render(
                bare,
                mapOf(
                    "goodbyes" to listOf(mapOf("text" to "goodbye"), mapOf("text" to "Goodbye"), mapOf("text" to "GOODBYE")),
                    "world" to "world",
                ),
            ),
        )
        assertEquals("cruel world!", render(bare, world + mapOf("goodbyes" to emptyList<Any?>())))
    }

    @Test
    fun array() {
        val string = "{{#goodbyes}}{{text}}! {{/goodbyes}}cruel {{world}}!"
        val full = mapOf(
            "goodbyes" to listOf(
                mapOf("text" to "goodbye"),
                mapOf("text" to "Goodbye"),
                mapOf("text" to "GOODBYE"),
            ),
            "world" to "world",
        )
        assertEquals("goodbye! Goodbye! GOODBYE! cruel world!", render(string, full))
        assertEquals("cruel world!", render(string, mapOf("goodbyes" to emptyList<Any?>(), "world" to "world")))
    }

    @Test
    fun `array without data`() {
        assertEquals(
            "goodbyeGoodbyeGOODBYE goodbyeGoodbyeGOODBYE",
            render(
                "{{#goodbyes}}{{text}}{{/goodbyes}} {{#goodbyes}}{{text}}{{/goodbyes}}",
                mapOf(
                    "goodbyes" to listOf(
                        mapOf("text" to "goodbye"),
                        mapOf("text" to "Goodbye"),
                        mapOf("text" to "GOODBYE"),
                    ),
                    "world" to "world",
                ),
                options = CompileOptions(compat = false),
            ),
        )
    }

    @Test
    fun `array with @index`() {
        assertEquals(
            "0. goodbye! 1. Goodbye! 2. GOODBYE! cruel world!",
            render(
                "{{#goodbyes}}{{@index}}. {{text}}! {{/goodbyes}}cruel {{world}}!",
                mapOf(
                    "goodbyes" to listOf(
                        mapOf("text" to "goodbye"),
                        mapOf("text" to "Goodbye"),
                        mapOf("text" to "GOODBYE"),
                    ),
                    "world" to "world",
                ),
            ),
        )
    }

    @Test
    fun `block with complex lookup`() {
        assertEquals(
            "goodbye cruel Alan! Goodbye cruel Alan! GOODBYE cruel Alan! ",
            render(
                "{{#goodbyes}}{{text}} cruel {{../name}}! {{/goodbyes}}",
                mapOf(
                    "name" to "Alan",
                    "goodbyes" to listOf(
                        mapOf("text" to "goodbye"),
                        mapOf("text" to "Goodbye"),
                        mapOf("text" to "GOODBYE"),
                    ),
                ),
            ),
        )
    }

    @Test
    fun `multiple blocks with complex lookup`() {
        assertEquals(
            "AlanAlanAlanAlanAlanAlan",
            render(
                "{{#goodbyes}}{{../name}}{{../name}}{{/goodbyes}}",
                mapOf(
                    "name" to "Alan",
                    "goodbyes" to listOf(
                        mapOf("text" to "goodbye"),
                        mapOf("text" to "Goodbye"),
                        mapOf("text" to "GOODBYE"),
                    ),
                ),
            ),
        )
    }

    @Test
    fun `block with complex lookup using nested context`() {
        assertMessage("Invalid path: foo/..") { render("{{#goodbyes}}{{text}} cruel {{foo/../name}}! {{/goodbyes}}") }
    }

    @Test
    fun `block with deep nested complex lookup`() {
        assertEquals(
            "Goodbye cruel sad OMG!",
            render(
                "{{#outer}}Goodbye {{#inner}}cruel {{../sibling}} {{../../omg}}{{/inner}}{{/outer}}",
                mapOf(
                    "omg" to "OMG!",
                    "outer" to listOf(mapOf("sibling" to "sad", "inner" to listOf(mapOf("text" to "goodbye")))),
                ),
            ),
        )
    }

    @Test
    fun `works with cached blocks`() {
        assertEquals(
            "Alan JohnsonAlan Johnson",
            render(
                "{{#each person}}{{#with .}}{{first}} {{last}}{{/with}}{{/each}}",
                mapOf(
                    "person" to listOf(
                        mapOf("first" to "Alan", "last" to "Johnson"),
                        mapOf("first" to "Alan", "last" to "Johnson"),
                    ),
                ),
                options = CompileOptions(data = false),
            ),
        )
    }

    @Test
    fun `inverted sections with unset value`() {
        assertEquals(
            "Right On!",
            render("{{#goodbyes}}{{this}}{{/goodbyes}}{{^goodbyes}}Right On!{{/goodbyes}}"),
        )
    }

    @Test
    fun `inverted section with false value`() {
        assertEquals(
            "Right On!",
            render(
                "{{#goodbyes}}{{this}}{{/goodbyes}}{{^goodbyes}}Right On!{{/goodbyes}}",
                mapOf("goodbyes" to false),
            ),
        )
    }

    @Test
    fun `inverted section with empty set`() {
        assertEquals(
            "Right On!",
            render(
                "{{#goodbyes}}{{this}}{{/goodbyes}}{{^goodbyes}}Right On!{{/goodbyes}}",
                mapOf("goodbyes" to emptyList<Any?>()),
            ),
        )
    }

    @Test
    fun `block inverted sections`() {
        assertEquals(
            "No people",
            render("{{#people}}{{name}}{{^}}{{none}}{{/people}}", mapOf("none" to "No people")),
        )
    }

    @Test
    fun `chained inverted sections`() {
        assertEquals(
            "No people",
            render("{{#people}}{{name}}{{else if none}}{{none}}{{/people}}", mapOf("none" to "No people")),
        )
        assertEquals(
            "No people",
            render(
                "{{#people}}{{name}}{{else if nothere}}fail{{else unless nothere}}{{none}}{{/people}}",
                mapOf("none" to "No people"),
            ),
        )
        assertEquals(
            "No people",
            render(
                "{{#people}}{{name}}{{else if none}}{{none}}{{else}}fail{{/people}}",
                mapOf("none" to "No people"),
            ),
        )
    }

    @Test
    fun `chained inverted sections with mismatch`() {
        assertFailsMessage("doesn't match") {
            render("{{#people}}{{name}}{{else if none}}{{none}}{{/if}}")
        }
    }

    @Test
    fun `block inverted sections with empty arrays`() {
        assertEquals(
            "No people",
            render(
                "{{#people}}{{name}}{{^}}{{none}}{{/people}}",
                mapOf("none" to "No people", "people" to emptyList<Any?>()),
            ),
        )
    }

    @Test
    fun `block standalone else sections`() {
        val template = "{{#people}}\n{{name}}\n{{^}}\n{{none}}\n{{/people}}\n"
        assertEquals("No people\n", render(template, mapOf("none" to "No people")))
        assertEquals(
            "No people\n",
            render("{{#none}}\n{{.}}\n{{^}}\n{{none}}\n{{/none}}\n", mapOf("none" to "No people")),
        )
    }

    @Test
    fun `block standalone else sections can be disabled`() {
        assertEquals(
            "\nNo people\n\n",
            render(
                "{{#people}}\n{{name}}\n{{^}}\n{{none}}\n{{/people}}\n",
                mapOf("none" to "No people"),
                options = CompileOptions(ignoreStandalone = true),
            ),
        )
        assertEquals(
            "\nNo people\n\n",
            render(
                "{{#none}}\n{{.}}\n{{^}}\nFail\n{{/none}}\n",
                mapOf("none" to "No people"),
                options = CompileOptions(ignoreStandalone = true),
            ),
        )
    }

    @Test
    fun `block standalone chained else sections`() {
        assertEquals(
            "No people\n",
            render(
                "{{#people}}\n{{name}}\n{{else if none}}\n{{none}}\n{{/people}}\n",
                mapOf("none" to "No people"),
            ),
        )
        assertEquals(
            "No people\n",
            render(
                "{{#people}}\n{{name}}\n{{else if none}}\n{{none}}\n{{^}}\n{{/people}}\n",
                mapOf("none" to "No people"),
            ),
        )
    }

    @Test
    fun `should handle nesting`() {
        assertEquals(
            "1\n3\n5\nOK.",
            render(
                "{{#data}}\n{{#if true}}\n{{.}}\n{{/if}}\n{{/data}}\nOK.",
                mapOf("data" to listOf(1, 3, 5)),
            ),
        )
    }

    @Test
    fun `compat walks parent objects`() {
        val ctx = mapOf(
            "name" to "Ada",
            "root" to "yes",
            "person" to mapOf("name" to "Ada"),
        )
        assertEquals("Ada yes", render("{{#person}}{{name}} {{root}}{{/person}}", ctx, options = CompileOptions(compat = true)))
        assertEquals("Ada ", render("{{#person}}{{name}} {{root}}{{/person}}", ctx))
        val missed = mapOf(
            "omg" to mapOf("no" to "OMG!"),
            "outer" to mapOf("inner" to mapOf("yes" to "no")),
        )
        assertEquals(
            "Goodbye cruel ",
            render(
                "{{#outer}}Goodbye {{#inner}}cruel {{omg.yes}}{{/inner}}{{/outer}}",
                missed,
                options = CompileOptions(compat = true),
            ),
        )
    }

    @Test
    fun `block with deep recursive lookup lookup`() {
        assertEquals(
            "Goodbye cruel OMG!",
            render(
                "{{#outer}}Goodbye {{#inner}}cruel {{omg}}{{/inner}}{{/outer}}",
                mapOf("omg" to "OMG!", "outer" to listOf(mapOf("inner" to listOf(mapOf("text" to "goodbye"))))),
                options = CompileOptions(compat = true),
            ),
        )
    }

    @Test
    fun `block with deep recursive pathed lookup`() {
        assertEquals(
            "Goodbye cruel OMG!",
            render(
                "{{#outer}}Goodbye {{#inner}}cruel {{omg.yes}}{{/inner}}{{/outer}}",
                mapOf(
                    "omg" to mapOf("yes" to "OMG!"),
                    "outer" to listOf(mapOf("inner" to listOf(mapOf("yes" to "no", "text" to "goodbye")))),
                ),
                options = CompileOptions(compat = true),
            ),
        )
    }

    @Test
    fun `block with missed recursive lookup`() {
        assertEquals(
            "Goodbye cruel ",
            render(
                "{{#outer}}Goodbye {{#inner}}cruel {{omg.yes}}{{/inner}}{{/outer}}",
                mapOf(
                    "omg" to mapOf("no" to "OMG!"),
                    "outer" to listOf(mapOf("inner" to listOf(mapOf("yes" to "no", "text" to "goodbye")))),
                ),
                options = CompileOptions(compat = true),
            ),
        )
    }

    @Test
    fun `block params`() {
        val h = Helper { _, options ->
            options.fn!!.apply(options.params[0], BlockOptions(blockParams = listOf("VAL")))
        }
        assertEquals("VAL", render("{{#h ctx as |me|}}{{me}}{{/h}}", mapOf("ctx" to "x"), helpers = mapOf("h" to h)))
    }

    @Test
    fun `decorators`() {
        assertMessage("Missing decorator: \"decorator\"") {
            render("{{#helper}}{{*decorator}}{{/helper}}", helpers = mapOf("helper" to Helper { c, o -> o.fn!!.apply(c, null) }))
        }
    }
}

private fun assertFailsMessage(fragment: String, block: () -> Unit) = assertMessage(fragment, block)
