package com.asyncapi.kmp.handlebars.runtime

import com.asyncapi.kmp.handlebars.CompileOptions
import com.asyncapi.kmp.handlebars.DataFrame
import com.asyncapi.kmp.handlebars.Helper
import com.asyncapi.kmp.handlebars.RuntimeOptions
import kotlin.test.Test
import kotlin.test.assertEquals

/** Upstream: `spec/strict.js`. `unless` and compiler-context location fields wait. */
class StrictRuntimeTest {
    private val strict = CompileOptions(strict = true)

    @Test
    fun `should error on missing property lookup`() {
        assertMessage("\"hello\" not defined in") { render("{{hello}}", options = strict) }
    }

    @Test
    fun `should error on missing child`() {
        assertEquals("foo", render("{{hello.bar}}", mapOf("hello" to mapOf("bar" to "foo")), options = strict))
        assertMessage("\"bar\" not defined in") { render("{{hello.bar}}", mapOf("hello" to emptyMap<String, Any?>()), options = strict) }
    }

    @Test
    fun `should handle explicit undefined`() {
        val hello = mutableMapOf<String, Any?>("bar" to null)
        assertEquals("", render("{{hello.bar}}", mapOf("hello" to hello), options = strict))
    }

    @Test
    fun `should error on missing property lookup in known helpers mode`() {
        assertMessage("\"hello\" not defined in") {
            render("{{hello}}", options = CompileOptions(strict = true, knownHelpersOnly = true))
        }
    }

    @Test
    fun `should error on missing context`() {
        assertMessage("not defined") { render("{{hello}}", options = strict) }
    }

    @Test
    fun `should error on missing data lookup`() {
        assertMessage("not defined") { render("{{@hello}}", options = strict) }
        val data = DataFrame.create(null)
        data["hello"] = "foo"
        assertEquals("foo", render("{{@hello}}", options = strict, runtime = RuntimeOptions(data = data)))
    }

    @Test
    fun `should not run helperMissing for helper calls`() {
        assertMessage("\"hello\" not defined in") { render("{{hello foo}}", mapOf("foo" to true), options = strict) }
        assertMessage("\"hello\" not defined in") { render("{{#hello foo}}{{/hello}}", mapOf("foo" to true), options = strict) }
    }

    @Test
    fun `should throw on ambiguous blocks`() {
        assertMessage("\"hello\" not defined in") { render("{{#hello}}{{/hello}}", options = strict) }
        assertMessage("\"hello\" not defined in") { render("{{^hello}}{{/hello}}", options = strict) }
        assertMessage("\"bar\" not defined in") {
            render("{{#hello.bar}}{{/hello.bar}}", mapOf("hello" to emptyMap<String, Any?>()), options = strict)
        }
    }

    @Test
    fun `should allow undefined hash when passed to helpers`() {
        val helper = Helper { _, options ->
            if (!options.hash.containsKey("value")) error("missing key")
            if (options.hash["value"] !== Undefined) error("value ${options.hash["value"]}")
            "success"
        }
        assertEquals("success", render("{{helper value=@foo}}", helpers = mapOf("helper" to helper), options = strict))
    }

    @Test
    fun `should show error location on missing property lookup`() {
        assertMessage("\"hello\" not defined in [object Object] - 4:5") {
            render("\n\n\n   {{hello}}", options = strict)
        }
    }

    @Test
    fun `strict registered helper escapes and skips context lookup`() {
        val helper = Helper { _, options -> "value=${options.hash["value"]}" }
        val data = DataFrame.create(null)
        data["foo"] = "x"
        assertEquals(
            "value&#x3D;x",
            render("{{helper value=@foo}}", helpers = mapOf("helper" to helper), options = strict, runtime = RuntimeOptions(data = data)),
        )
    }

}

/** Upstream: `spec/strict.js` describe `assume objects`. */
class AssumeObjectsRuntimeTest {
    private val assume = CompileOptions(assumeObjects = true)

    @Test
    fun `should ignore missing property`() {
        assertEquals("", render("{{hello}}", options = assume))
    }

    @Test
    fun `should ignore missing child`() {
        assertEquals("", render("{{hello.bar}}", mapOf("hello" to emptyMap<String, Any?>()), options = assume))
    }

    @Test
    fun `should error on missing object`() {
        assertMessage("Cannot read properties of undefined") { render("{{hello.bar}}", options = assume) }
    }

    @Test
    fun `should error on missing context`() {
        assertMessage("Cannot read properties of undefined") { render("{{hello}}", null, options = assume) }
    }

    @Test
    fun `should error on missing data lookup`() {
        assertMessage("Cannot read properties of undefined") { render("{{@hello.bar}}", null, options = assume) }
    }

    @Test
    fun `should execute blockHelperMissing`() {
        assertEquals("foo", render("{{^hello}}foo{{/hello}}", options = assume))
    }
}
