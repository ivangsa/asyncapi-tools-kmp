package com.asyncapi.kmp.handlebars.runtime

import com.asyncapi.kmp.handlebars.BlockOptions
import com.asyncapi.kmp.handlebars.CompileOptions
import com.asyncapi.kmp.handlebars.Helper
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Upstream: `spec/blocks.js`. Array sections, `else if`/`unless`, `with`, and decorators that
 * need registered decorators wait for later tasks. Empty arrays still take the inverse.
 */
class BlocksRuntimeTest {
    @Test
    fun `empty block`() {
        assertEquals("", render("{{#people}}{{name}}{{/people}}"))
        assertEquals("", render("{{#people}}{{name}}{{/people}}", mapOf("people" to emptyList<Any?>())))
        assertEquals("Ada", render("{{#people}}{{name}}{{/people}}", mapOf("people" to mapOf("name" to "Ada"))))
    }

    @Test
    fun `block with complex lookup`() {
        assertMessage("Invalid path: foo/..") { render("{{#goodbyes}}{{foo/../name}}{{/goodbyes}}") }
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
