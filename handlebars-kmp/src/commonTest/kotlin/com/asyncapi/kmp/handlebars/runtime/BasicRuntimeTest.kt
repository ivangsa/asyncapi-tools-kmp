package com.asyncapi.kmp.handlebars.runtime

import com.asyncapi.kmp.handlebars.Helper
import com.asyncapi.kmp.handlebars.SafeString
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Upstream: `spec/basic.js`.
 */
class BasicRuntimeTest {
    @Test
    fun `most basic`() {
        assertEquals("foo", render("{{foo}}", mapOf("foo" to "foo")))
    }

    @Test
    fun escaping() {
        assertEquals("{{foo}}", render("\\{{foo}}", mapOf("foo" to "food")))
        assertEquals("content {{foo}}", render("content \\{{foo}}", mapOf("foo" to "food")))
        assertEquals("\\food", render("\\\\{{foo}}", mapOf("foo" to "food")))
        assertEquals("content \\food", render("content \\\\{{foo}}", mapOf("foo" to "food")))
        assertEquals("\\\\ food", render("\\\\ {{foo}}", mapOf("foo" to "food")))
    }

    @Test
    fun `compiling with a basic context`() {
        assertEquals(
            "Goodbye\ncruel\nworld!",
            render("Goodbye\n{{cruel}}\n{{world}}!", mapOf("cruel" to "cruel", "world" to "world")),
        )
    }

    @Test
    fun `compiling with a string context`() {
        assertEquals("bye3", render("{{.}}{{length}}", "bye"))
    }

    @Test
    fun `compiling with an undefined context`() {
        assertEquals("Goodbye\n\n!", render("Goodbye\n{{cruel}}\n{{world.bar}}!", null))
        assertEquals("Goodbye", render("{{#unless foo}}Goodbye{{../test}}{{test2}}{{/unless}}", null))
    }

    @Test
    fun comments() {
        assertEquals(
            "Goodbye\ncruel\nworld!",
            render("{{! Goodbye}}Goodbye\n{{cruel}}\n{{world}}!", mapOf("cruel" to "cruel", "world" to "world")),
        )
        assertEquals("blah", render("    {{~! comment ~}}      blah"))
        assertEquals("blah", render("    {{~!-- long-comment --~}}      blah"))
        assertEquals("    blah", render("    {{! comment ~}}      blah"))
        assertEquals("    blah", render("    {{!-- long-comment --~}}      blah"))
        assertEquals("      blah", render("    {{~! comment}}      blah"))
        assertEquals("      blah", render("    {{~!-- long-comment --}}      blah"))
    }

    @Test
    fun boolean() {
        val template = "{{#goodbye}}GOODBYE {{/goodbye}}cruel {{world}}!"
        assertEquals("GOODBYE cruel world!", render(template, mapOf("goodbye" to true, "world" to "world")))
        assertEquals("cruel world!", render(template, mapOf("goodbye" to false, "world" to "world")))
    }

    @Test
    fun zeros() {
        assertEquals("num1: 42, num2: 0", render("num1: {{num1}}, num2: {{num2}}", mapOf("num1" to 42, "num2" to 0)))
        assertEquals("num: 0", render("num: {{.}}", 0))
        assertEquals("num: 0", render("num: {{num1/num2}}", mapOf("num1" to mapOf("num2" to 0))))
    }

    @Test
    fun `false`() {
        assertEquals("val1: false, val2: false", render("val1: {{val1}}, val2: {{val2}}", mapOf("val1" to false, "val2" to false)))
        assertEquals("val: false", render("val: {{.}}", false))
        assertEquals("val: false", render("val: {{val1/val2}}", mapOf("val1" to mapOf("val2" to false))))
        assertEquals("val1: false, val2: false", render("val1: {{{val1}}}, val2: {{{val2}}}", mapOf("val1" to false, "val2" to false)))
        assertEquals("val: false", render("val: {{{val1/val2}}}", mapOf("val1" to mapOf("val2" to false))))
    }

    @Test
    fun `should handle undefined and null`() {
        val awesome = Helper { _, options ->
            val undef = options.params[0] === Undefined
            val nul = options.params[1] == null
            "$undef $nul object"
        }
        assertEquals(
            "true true object",
            render("{{awesome undefined null}}", mapOf("awesome" to awesome)),
        )
        assertEquals("undefined!", render("{{undefined}}", mapOf("undefined" to Helper { _, _ -> "undefined!" })))
        assertEquals("null!", render("{{null}}", mapOf("null" to Helper { _, _ -> "null!" })))
    }

    @Test
    fun newlines() {
        assertEquals("Alan's\nTest", render("Alan's\nTest"))
        assertEquals("Alan's\rTest", render("Alan's\rTest"))
    }

    @Test
    fun `escaping text`() {
        assertEquals("Awesome's", render("Awesome's"))
        assertEquals("Awesome\\", render("Awesome\\"))
        assertEquals("Awesome\\\\ foo", render("Awesome\\\\ foo"))
        assertEquals("Awesome \\", render("Awesome {{foo}}", mapOf("foo" to "\\")))
        assertEquals(" ' ' ", render(" ' ' "))
    }

    @Test
    fun `escaping expressions`() {
        assertEquals("&'\\<>", render("{{{awesome}}}", mapOf("awesome" to "&'\\<>")))
        assertEquals("&'\\<>", render("{{&awesome}}", mapOf("awesome" to "&'\\<>")))
        assertEquals("&amp;&quot;&#x27;&#x60;\\&lt;&gt;", render("{{awesome}}", mapOf("awesome" to "&\"'`\\<>")))
        assertEquals(
            "Escaped, &lt;b&gt; looks like: &amp;lt;b&amp;gt;",
            render("{{awesome}}", mapOf("awesome" to "Escaped, <b> looks like: &lt;b&gt;")),
        )
    }

    @Test
    fun `functions returning safestrings shouldn't be escaped`() {
        assertEquals(
            "&'\\<>",
            render("{{awesome}}", mapOf("awesome" to Helper { _, _ -> SafeString("&'\\<>") })),
        )
    }

    @Test
    fun functions() {
        assertEquals("Awesome", render("{{awesome}}", mapOf("awesome" to Helper { _, _ -> "Awesome" })))
        val ctx = mapOf<String, Any?>(
            "more" to "More awesome",
            "awesome" to Helper { context, _ -> (context as Map<*, *>)["more"] },
        )
        assertEquals("More awesome", render("{{awesome}}", ctx))
    }

    @Test
    fun `functions with context argument`() {
        val ctx = mapOf<String, Any?>(
            "frank" to "Frank",
            "awesome" to Helper { _, options -> options.params[0] },
        )
        assertEquals("Frank", render("{{awesome frank}}", ctx))
    }

    @Test
    fun `pathed functions with context argument`() {
        val ctx = mapOf<String, Any?>(
            "frank" to "Frank",
            "bar" to mapOf("awesome" to Helper { _, options -> options.params[0] }),
        )
        assertEquals("Frank", render("{{bar.awesome frank}}", ctx))
    }

    @Test
    fun `depthed functions with context argument`() {
        val ctx = mapOf<String, Any?>(
            "frank" to "Frank",
            "awesome" to Helper { _, options -> options.params[0] },
        )
        assertEquals("Frank", render("{{#with frank}}{{../awesome .}}{{/with}}", ctx))
    }

    @Test
    fun `block functions with context argument`() {
        val ctx = mapOf<String, Any?>(
            "awesome" to Helper { _, options -> options.fn!!.apply(options.params[0], null) },
        )
        assertEquals("inner 1", render("{{#awesome 1}}inner {{.}}{{/awesome}}", ctx))
    }

    @Test
    fun `depthed block functions with context argument`() {
        val ctx = mapOf<String, Any?>(
            "value" to true,
            "awesome" to Helper { _, options -> options.fn!!.apply(options.params[0], null) },
        )
        assertEquals("inner 1", render("{{#with value}}{{#../awesome 1}}inner {{.}}{{/../awesome}}{{/with}}", ctx))
    }

    @Test
    fun `block functions without context argument`() {
        val ctx = mapOf<String, Any?>(
            "awesome" to Helper { context, options -> options.fn!!.apply(context, null) },
        )
        assertEquals("inner", render("{{#awesome}}inner{{/awesome}}", ctx))
    }

    @Test
    fun `pathed block functions without context argument`() {
        val ctx = mapOf<String, Any?>(
            "foo" to mapOf("awesome" to Helper { context, _ -> context }),
        )
        assertEquals("inner", render("{{#foo.awesome}}inner{{/foo.awesome}}", ctx))
    }

    @Test
    fun `depthed block functions without context argument`() {
        val ctx = mapOf<String, Any?>(
            "value" to true,
            "awesome" to Helper { context, _ -> context },
        )
        assertEquals("inner", render("{{#with value}}{{#../awesome}}inner{{/../awesome}}{{/with}}", ctx))
    }

    @Test
    fun `paths with hyphens`() {
        assertEquals("baz", render("{{foo-bar}}", mapOf("foo-bar" to "baz")))
        assertEquals("baz", render("{{foo.foo-bar}}", mapOf("foo" to mapOf("foo-bar" to "baz"))))
        assertEquals("baz", render("{{foo/foo-bar}}", mapOf("foo" to mapOf("foo-bar" to "baz"))))
    }

    @Test
    fun `nested paths`() {
        assertEquals(
            "Goodbye beautiful world!",
            render("Goodbye {{alan/expression}} world!", mapOf("alan" to mapOf("expression" to "beautiful"))),
        )
    }

    @Test
    fun `nested paths with empty string value`() {
        assertEquals(
            "Goodbye  world!",
            render("Goodbye {{alan/expression}} world!", mapOf("alan" to mapOf("expression" to ""))),
        )
    }

    @Test
    fun `literal paths`() {
        assertEquals(
            "Goodbye beautiful world!",
            render("Goodbye {{[@alan]/expression}} world!", mapOf("@alan" to mapOf("expression" to "beautiful"))),
        )
        assertEquals(
            "Goodbye beautiful world!",
            render("Goodbye {{[foo bar]/expression}} world!", mapOf("foo bar" to mapOf("expression" to "beautiful"))),
        )
    }

    @Test
    fun `literal references`() {
        assertEquals("Goodbye beautiful world!", render("Goodbye {{[foo bar]}} world!", mapOf("foo bar" to "beautiful")))
        assertEquals("Goodbye beautiful world!", render("Goodbye {{\"foo bar\"}} world!", mapOf("foo bar" to "beautiful")))
        assertEquals("Goodbye beautiful world!", render("Goodbye {{'foo bar'}} world!", mapOf("foo bar" to "beautiful")))
        assertEquals("Goodbye beautiful world!", render("Goodbye {{\"foo[bar\"}} world!", mapOf("foo[bar" to "beautiful")))
        assertEquals("Goodbye beautiful world!", render("Goodbye {{\"foo'bar\"}} world!", mapOf("foo'bar" to "beautiful")))
        assertEquals("Goodbye beautiful world!", render("Goodbye {{'foo\"bar'}} world!", mapOf("foo\"bar" to "beautiful")))
    }

    @Test
    fun `that current context path ({{dot}}) doesn't hit helpers`() {
        assertEquals("test: ", render("test: {{.}}", null, helpers = mapOf("helper" to Helper { _, _ -> "awesome" })))
    }

    @Test
    fun `complex but empty paths`() {
        assertEquals("", render("{{person/name}}", mapOf("person" to mapOf("name" to null))))
        assertEquals("", render("{{person/name}}", mapOf("person" to emptyMap<String, Any?>())))
    }

    @Test
    fun `this keyword nested inside path`() {
        assertMessage("Invalid path: text/this - 1:13") { render("{{#hellos}}{{text/this/foo}}{{/hellos}}") }
        assertEquals("bar", render("{{[this]}}", mapOf("this" to "bar")))
        assertEquals("bar", render("{{text/[this]}}", mapOf("text" to mapOf("this" to "bar"))))
    }

    @Test
    fun `this keyword nested inside helpers param`() {
        assertMessage("Invalid path: text/this - 1:17") { render("{{#hellos}}{{foo text/this/foo}}{{/hellos}}") }
        val foo = Helper { _, options -> options.params[0] }
        assertEquals("bar", render("{{foo [this]}}", mapOf("foo" to foo, "this" to "bar")))
        assertEquals("bar", render("{{foo text/[this]}}", mapOf("foo" to foo, "text" to mapOf("this" to "bar"))))
    }

    @Test
    fun `pass string literals`() {
        assertEquals("", render("{{\"foo\"}}"))
        assertEquals("bar", render("{{\"foo\"}}", mapOf("foo" to "bar")))
    }

    @Test
    fun `pass number literals`() {
        assertEquals("", render("{{12}}"))
        assertEquals("bar", render("{{12}}", mapOf("12" to "bar")))
        assertEquals("", render("{{12.34}}"))
        assertEquals("bar", render("{{12.34}}", mapOf("12.34" to "bar")))
        val ctx = mapOf<String, Any?>(
            "12.34" to Helper { _, options -> "bar" + jsText(options.params[0]) },
        )
        assertEquals("bar1", render("{{12.34 1}}", ctx))
    }

    @Test
    fun `pass boolean literals`() {
        assertEquals("", render("{{true}}"))
        assertEquals("", render("{{true}}", mapOf("" to "foo")))
        assertEquals("foo", render("{{false}}", mapOf("false" to "foo")))
    }

    @Test
    fun `should handle literals in subexpression`() {
        assertEquals(
            "bar",
            render(
                "{{foo (false)}}",
                mapOf("false" to Helper { _, _ -> "bar" }),
                helpers = mapOf("foo" to Helper { _, options -> options.params[0] }),
            ),
        )
    }

    @Test
    fun `object and array mustaches`() {
        assertEquals("[object Object]", render("{{.}}", mapOf("a" to 1)))
        assertEquals("1,2,3", render("{{.}}", listOf(1, 2, 3)))
        val cycle = mutableListOf<Any?>()
        cycle.add(cycle)
        assertEquals("", render("{{.}}", cycle))
    }

    @Test
    fun `lambda this is the current template context`() {
        val root = mutableMapOf<String, Any?>("person" to mutableMapOf<String, Any?>("extra" to "E"))
        val person = root["person"] as MutableMap<String, Any?>
        person["name"] = Helper { context, _ ->
            val here = context as Map<*, *>
            (here["person"] as Map<*, *>)["extra"]
        }
        assertEquals("E", render("{{person.name}}", root))
    }

    @Test
    fun `parent depth and scoped paths`() {
        val ctx = mapOf(
            "name" to "N",
            "root" to "R",
            "person" to mapOf("name" to "Ada"),
        )
        assertEquals("Ada R", render("{{#person}}{{name}} {{../root}}{{/person}}", ctx))
        assertEquals("Ada Ada", render("{{#person}}{{this.name}} {{./name}}{{/person}}", ctx))
    }

    @Test
    fun `nested object depth`() {
        val ctx = mapOf(
            "omg" to "OMG",
            "outer" to mapOf("sibling" to "sad", "inner" to mapOf("x" to 1)),
        )
        assertEquals(
            "sad OMG",
            render("{{#outer}}{{#inner}}{{../sibling}} {{../../omg}}{{/inner}}{{/outer}}", ctx),
        )
    }

    @Test
    fun `block string and empty string`() {
        assertEquals("[No people]", render("{{#none}}[{{.}}]{{else}}N{{/none}}", mapOf("none" to "No people")))
        assertEquals("[]", render("{{#none}}[{{.}}]{{else}}N{{/none}}", mapOf("none" to "")))
        assertEquals("Y", render("{{#x}}Y{{else}}N{{/x}}", mapOf("x" to 0)))
    }

    @Test
    fun `helper returns false`() {
        assertEquals("false", render("{{h}}", helpers = mapOf("h" to Helper { _, _ -> false })))
    }

    @Test
    fun `block helper return is not escaped`() {
        val awesome = Helper { context, options -> options.fn!!.apply(context, null) }
        assertEquals("<", render("{{#awesome}}<{{/awesome}}", mapOf("awesome" to awesome)))
    }

    @Test
    fun `hash keys keep source order`() {
        val h = Helper { _, options -> options.hash.keys.joinToString(",") }
        assertEquals("a,b,c", render("{{h a=1 b=2 c=3}}", helpers = mapOf("h" to h)))
    }
}

private fun jsText(value: Any?): String = when (value) {
    is Number -> com.asyncapi.kmp.handlebars.parser.jsNumberToString(value.toDouble())
    null -> "null"
    else -> value.toString()
}
