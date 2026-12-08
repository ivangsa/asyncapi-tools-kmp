package com.asyncapi.kmp.handlebars.runtime

import com.asyncapi.kmp.handlebars.CompileOptions
import com.asyncapi.kmp.handlebars.Helper
import com.asyncapi.kmp.handlebars.HelperOptions
import com.asyncapi.kmp.handlebars.SafeString
import com.asyncapi.kmp.handlebars.parser.jsNumberToString
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

/** Upstream: `spec/subexpressions.js`. Rewritten with Kotlin [Helper]s. */
class SubexpressionsRuntimeTest {
    @Test
    fun `arg-less helper`() {
        val helpers = mapOf(
            "foo" to Helper { _, options -> "${options.params[0]}${options.params[0]}" },
            "bar" to Helper { _, _ -> "LOL" },
        )
        assertEquals("LOLLOL!", render("{{foo (bar)}}!", helpers = helpers))
    }

    @Test
    fun `helper w args`() {
        val helpers = mapOf(
            "blog" to Helper { _, options -> "val is ${options.params[0]}" },
            "equal" to Helper { _, options -> options.params[0] == options.params[1] },
        )
        assertEquals("val is true", render("{{blog (equal a b)}}", mapOf("bar" to "LOL"), helpers = helpers))
    }

    @Test
    fun `mixed paths and helpers`() {
        val helpers = mapOf(
            "blog" to Helper { _, options ->
                "val is ${options.params[0]}, ${options.params[1]} and ${options.params[2]}"
            },
            "equal" to Helper { _, options -> options.params[0] == options.params[1] },
        )
        val ctx = mapOf("bar" to "LOL", "baz" to mapOf("bat" to "foo!", "bar" to "bar!"))
        assertEquals("val is foo!, true and bar!", render("{{blog baz.bat (equal a b) baz.bar}}", ctx, helpers = helpers))
    }

    @Test
    fun `supports much nesting`() {
        val helpers = mapOf(
            "blog" to Helper { _, options -> "val is ${options.params[0]}" },
            "equal" to Helper { _, options -> options.params[0] == options.params[1] },
        )
        assertEquals("val is true", render("{{blog (equal (equal true true) true)}}", helpers = helpers))
    }

    @Test
    fun `GH-800 - Complex subexpressions`() {
        val context = mapOf("a" to "a", "b" to "b", "c" to mapOf("c" to "c"), "d" to "d", "e" to mapOf("e" to "e"))
        val helpers = mapOf(
            "dash" to Helper { _, options -> "${options.params[0]}-${options.params[1]}" },
            "concat" to Helper { _, options -> "${options.params[0]}${options.params[1]}" },
        )
        assertEquals("abc-ab", render("{{dash 'abc' (concat a b)}}", context, helpers = helpers))
        assertEquals("d-ab", render("{{dash d (concat a b)}}", context, helpers = helpers))
        assertEquals("c-ab", render("{{dash c.c (concat a b)}}", context, helpers = helpers))
        assertEquals("ab-c", render("{{dash (concat a b) c.c}}", context, helpers = helpers))
        assertEquals("ae-c", render("{{dash (concat a e.e) c.c}}", context, helpers = helpers))
    }

    @Test
    fun `provides each nested helper invocation its own options hash`() {
        var last: HelperOptions? = null
        val equal = Helper { _, options ->
            if (options === last) error("options hash was reused")
            last = options
            options.params[0] == options.params[1]
        }
        assertEquals("true", render("{{equal (equal true true) true}}", helpers = mapOf("equal" to equal)))
        assertSame(last, last)
    }

    @Test
    fun `with hashes`() {
        val helpers = mapOf(
            "blog" to Helper { _, options -> "val is ${options.params[0]}" },
            "equal" to Helper { _, options -> options.params[0] == options.params[1] },
        )
        assertEquals("val is true", render("{{blog (equal (equal true true) true fun='yes')}}", helpers = helpers))
    }

    @Test
    fun `as hashes`() {
        val helpers = mapOf(
            "blog" to Helper { _, options -> "val is ${jsText(options.hash["fun"])}" },
            "equal" to Helper { _, options -> options.params[0] == options.params[1] },
        )
        assertEquals("val is true", render("{{blog fun=(equal (blog fun=1) 'val is 1')}}", helpers = helpers))
    }

    @Test
    fun `multiple subexpressions in a hash`() {
        val helpers = mapOf(
            "t" to Helper { _, options -> SafeString(options.params[0].toString()) },
            "input" to Helper { _, options ->
                val aria = escapeExpression(options.hash["aria-label"])
                val placeholder = escapeExpression(options.hash["placeholder"])
                SafeString("<input aria-label=\"$aria\" placeholder=\"$placeholder\" />")
            },
        )
        assertEquals(
            "<input aria-label=\"Name\" placeholder=\"Example User\" />",
            render("{{input aria-label=(t \"Name\") placeholder=(t \"Example User\")}}", helpers = helpers),
        )
    }

    @Test
    fun `multiple subexpressions in a hash with context`() {
        val helpers = mapOf(
            "t" to Helper { _, options -> SafeString(options.params[0].toString()) },
            "input" to Helper { _, options ->
                val aria = escapeExpression(options.hash["aria-label"])
                val placeholder = escapeExpression(options.hash["placeholder"])
                SafeString("<input aria-label=\"$aria\" placeholder=\"$placeholder\" />")
            },
        )
        val ctx = mapOf("item" to mapOf("field" to "Name", "placeholder" to "Example User"))
        assertEquals(
            "<input aria-label=\"Name\" placeholder=\"Example User\" />",
            render("{{input aria-label=(t item.field) placeholder=(t item.placeholder)}}", ctx, helpers = helpers),
        )
    }

    @Test
    fun `in string params mode,`() {
        val snog = Helper { _, options ->
            assertEquals("foo", options.params[0])
            assertEquals(listOf("SubExpression", "PathExpression"), options.types)
            "${options.params[0]}${options.params[1]}"
        }
        val blorg = Helper { _, options ->
            assertEquals(listOf("PathExpression"), options.types)
            options.params[0]
        }
        assertEquals(
            "fooyeah",
            render(
                "{{snog (blorg foo x=y) yeah a=b}}",
                mapOf("foo" to emptyMap<String, Any?>(), "yeah" to emptyMap<String, Any?>()),
                helpers = mapOf("snog" to snog, "blorg" to blorg),
                options = CompileOptions(stringParams = true),
            ),
        )
    }

    @Test
    fun `as hashes in string params mode`() {
        val blog = Helper { _, options ->
            assertEquals("SubExpression", options.hashTypes?.get("fun"))
            "val is ${options.hash["fun"]}"
        }
        val bork = Helper { _, _ -> "BORK" }
        assertEquals(
            "val is BORK",
            render("{{blog fun=(bork)}}", helpers = mapOf("blog" to blog, "bork" to bork), options = CompileOptions(stringParams = true)),
        )
    }

    @Test
    fun `subexpression functions on the context`() {
        val ctx = mapOf<String, Any?>("bar" to Helper { _, _ -> "LOL" })
        val helpers = mapOf("foo" to Helper { _, options -> "${options.params[0]}${options.params[0]}" })
        assertEquals("LOLLOL!", render("{{foo (bar)}}!", ctx, helpers = helpers))
    }

    @Test
    fun `subexpressions can't just be property lookups`() {
        assertMessage(".call is not a function") {
            render(
                "{{foo (bar)}}!",
                mapOf("bar" to "LOL"),
                helpers = mapOf("foo" to Helper { _, options -> "${options.params[0]}${options.params[0]}" }),
            )
        }
    }

    @Test
    fun `string params normalize paths`() {
        val h = Helper { _, options -> "${options.params[0]}:${options.types?.get(0)}" }
        assertEquals(
            "foo.bar:PathExpression",
            render("{{h ../foo/bar}}", helpers = mapOf("h" to h), options = CompileOptions(stringParams = true)),
        )
    }
}

private fun jsText(value: Any?): String = when (value) {
    is Number -> jsNumberToString(value.toDouble())
    is Boolean -> if (value) "true" else "false"
    null -> "null"
    else -> value.toString()
}
