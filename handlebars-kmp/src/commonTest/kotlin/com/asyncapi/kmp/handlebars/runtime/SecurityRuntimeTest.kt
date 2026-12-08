package com.asyncapi.kmp.handlebars.runtime

import com.asyncapi.kmp.handlebars.CompileOptions
import com.asyncapi.kmp.handlebars.Handlebars
import com.asyncapi.kmp.handlebars.Helper
import com.asyncapi.kmp.handlebars.RuntimeOptions
import kotlin.test.Test
import kotlin.test.assertEquals

/** Upstream: `spec/security.js`. Prototype-method and precompiler cases do not apply to this runtime. */
class SecurityRuntimeTest {
    @Test
    fun `should allow the constructor property to be accessed if it is an own property`() {
        val ctx = mapOf("constructor" to mapOf("name" to "here"))
        assertEquals("here", render("{{constructor.name}}", ctx))
    }

    @Test
    fun `should not allow constructors to be accessed`() {
        assertEquals("", render("{{constructor.name}}"))
        assertEquals("", render("{{__proto__.name}}"))
    }

    @Test
    fun `should throw an exception when calling helperMissing`() {
        assertMessage("Missing helper") { render("{{helperMissing}}") }
    }

    @Test
    fun `should throw an exception when calling a helperMissing block`() {
        assertMessage("Missing helper") { render("{{#helperMissing}}{{/helperMissing}}") }
    }

    @Test
    fun `should throw an exception when calling blockHelperMissing`() {
        var calls = 0
        val ctx = mapOf("fn" to Helper { _, _ -> calls += 1; "called" })
        assertMessage("Missing helper") { render("{{blockHelperMissing \"abc\" .}}", ctx) }
        assertEquals(0, calls)
    }

    @Test
    fun `should throw an exception when calling a blockHelperMissing block`() {
        assertMessage("Missing helper") { render("{{#blockHelperMissing .}}{{/blockHelperMissing}}") }
    }

    @Test
    fun `should not throw an exception when calling helperMissing`() {
        assertEquals(
            "",
            render("{{helperMissing}}", runtime = RuntimeOptions(allowCallsToHelperMissing = true)),
        )
    }

    @Test
    fun `should not throw an exception when calling a helperMissing block`() {
        assertEquals(
            "",
            render("{{#helperMissing}}{{/helperMissing}}", runtime = RuntimeOptions(allowCallsToHelperMissing = true)),
        )
    }

    @Test
    fun `should not throw an exception when calling blockHelperMissing`() {
        // QUIRK Q252 (fixed): upstream calls the context `fn` once. The port does not.
        var calls = 0
        val ctx = mapOf("fn" to Helper { _, _ -> calls += 1; "called" })
        assertEquals(
            "",
            render(
                "{{blockHelperMissing \"abc\" .}}",
                ctx,
                runtime = RuntimeOptions(allowCallsToHelperMissing = true),
            ),
        )
        assertEquals(0, calls)
    }

    @Test
    fun `should not throw an exception when calling a blockHelperMissing block`() {
        assertEquals(
            "sdads",
            render(
                "{{#blockHelperMissing true}}sdads{{/blockHelperMissing}}",
                runtime = RuntimeOptions(allowCallsToHelperMissing = true),
            ),
        )
    }

    @Test
    fun `should not allow to access constructor after overriding via __defineGetter__`() {
        assertMessage("Missing helper") { render("{{__defineGetter__ \"undefined\" valueOf}}") }
        assertEquals("", render("{{__defineGetter__}}"))
    }

    @Test
    fun `in compat mode`() {
        assertEquals("c", render("{{'a\\b'}}", mapOf("a\\b" to "c"), options = CompileOptions(compat = true)))
    }

    @Test
    fun `in default mode`() {
        assertEquals("c", render("{{'a\\b'}}", mapOf("a\\b" to "c")))
        assertEquals("c", render("{{'a\\b'}}", mapOf("a\\b" to "c"), options = CompileOptions(strict = true)))
    }

    @Test
    fun `should not resolve partial names from Object_prototype`() {
        assertMessage("could not be found") { render("<div>{{> widget}}</div>") }
    }

    @Test
    fun `should throw a controlled error for unknown decorators`() {
        val template = Handlebars.create().compile("{{*notRegistered}}")
        assertMessage("Missing decorator") { template.apply(emptyMap<String, Any?>()) }
    }

    @Test
    fun `should still render legitimate @partial-block content`() {
        assertEquals(
            "ok",
            render("{{#> dude}}ok{{/dude}}", partials = mapOf("dude" to "{{> @partial-block}}")),
        )
    }
}
