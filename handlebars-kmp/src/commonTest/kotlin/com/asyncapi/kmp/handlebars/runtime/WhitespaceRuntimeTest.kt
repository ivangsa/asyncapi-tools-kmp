package com.asyncapi.kmp.handlebars.runtime

import kotlin.test.Test
import kotlin.test.assertEquals

/** Upstream: `spec/whitespace-control.js`. */
class WhitespaceRuntimeTest {
    @Test
    fun `should strip whitespace around mustache calls`() {
        val hash = mapOf("foo" to "bar<")
        assertEquals("bar&lt;", render(" {{~foo~}} ", hash))
        assertEquals("bar&lt; ", render(" {{~foo}} ", hash))
        assertEquals(" bar&lt;", render(" {{foo~}} ", hash))
        assertEquals("bar<", render(" {{~&foo~}} ", hash))
        assertEquals("bar<", render(" {{~{foo}~}} ", hash))
        assertEquals("1\n23\n4", render("1\n{{foo~}} \n\n 23\n{{bar}}4"))
    }

    @Test
    fun `should strip whitespace around simple block calls`() {
        val hash = mapOf("foo" to "bar<")
        assertEquals("bar", render(" {{~#if foo~}} bar {{~/if~}} ", hash))
        assertEquals(" bar ", render(" {{#if foo~}} bar {{/if~}} ", hash))
        assertEquals(" bar ", render(" {{~#if foo}} bar {{~/if}} ", hash))
        assertEquals("  bar  ", render(" {{#if foo}} bar {{/if}} ", hash))
        assertEquals("bar", render(" \n\n{{~#if foo~}} \n\nbar \n\n{{~/if~}}\n\n ", hash))
        assertEquals(" abara ", render(" a\n\n{{~#if foo~}} \n\nbar \n\n{{~/if~}}\n\na ", hash))
    }

    @Test
    fun `should strip whitespace around inverse block calls`() {
        assertEquals("bar", render(" {{~^if foo~}} bar {{~/if~}} "))
        assertEquals(" bar ", render(" {{^if foo~}} bar {{/if~}} "))
        assertEquals(" bar ", render(" {{~^if foo}} bar {{~/if}} "))
        assertEquals("  bar  ", render(" {{^if foo}} bar {{/if}} "))
        assertEquals("bar", render(" \n\n{{~^if foo~}} \n\nbar \n\n{{~/if~}}\n\n "))
    }

    @Test
    fun `should strip whitespace around complex block calls`() {
        val hash = mapOf("foo" to "bar<")
        assertEquals("bar", render("{{#if foo~}} bar {{~^~}} baz {{~/if}}", hash))
        assertEquals("bar ", render("{{#if foo~}} bar {{^~}} baz {{/if}}", hash))
        assertEquals(" bar", render("{{#if foo}} bar {{~^~}} baz {{~/if}}", hash))
        assertEquals(" bar ", render("{{#if foo}} bar {{^~}} baz {{/if}}", hash))
        assertEquals("bar", render("{{#if foo~}} bar {{~else~}} baz {{~/if}}", hash))
        assertEquals("bar", render("\n\n{{~#if foo~}} \n\nbar \n\n{{~^~}} \n\nbaz \n\n{{~/if~}}\n\n", hash))
        assertEquals("bar<", render("\n\n{{~#if foo~}} \n\n{{{foo}}} \n\n{{~^~}} \n\nbaz \n\n{{~/if~}}\n\n", hash))
        assertEquals("baz", render("{{#if foo~}} bar {{~^~}} baz {{~/if}}"))
        assertEquals("baz ", render("{{#if foo}} bar {{~^~}} baz {{/if}}"))
        assertEquals(" baz", render("{{#if foo~}} bar {{~^}} baz {{~/if}}"))
        assertEquals(" baz ", render("{{#if foo~}} bar {{~^}} baz {{/if}}"))
        assertEquals("baz", render("{{#if foo~}} bar {{~else~}} baz {{~/if}}"))
        assertEquals("baz", render("\n\n{{~#if foo~}} \n\nbar \n\n{{~^~}} \n\nbaz \n\n{{~/if~}}\n\n"))
    }

    @Test
    fun `should strip whitespace around partials`() {
        assertEquals("foobar", render("foo {{~> dude~}} ", partials = mapOf("dude" to "bar")))
        assertEquals("foo bar", render("foo {{> dude~}} ", partials = mapOf("dude" to "bar")))
        assertEquals("foo bar ", render("foo {{> dude}} ", partials = mapOf("dude" to "bar")))
        assertEquals("foobar", render("foo\n {{~> dude}} ", partials = mapOf("dude" to "bar")))
        assertEquals("foo\n bar", render("foo\n {{> dude}} ", partials = mapOf("dude" to "bar")))
    }

    @Test
    fun `should only strip whitespace once`() {
        assertEquals("barbar bar ", render(" {{~foo~}} {{foo}} {{foo}} ", mapOf("foo" to "bar")))
    }

    @Test
    fun `should strip whitespace in linear time`() {
        val spaces = " ".repeat(100000)
        assertEquals(spaces + "xbar", render(spaces + "x" + spaces + "{{~foo}}", mapOf("foo" to "bar")))
    }

    @Test
    fun `should detect standalone lines in linear time`() {
        val newlines = "\n".repeat(100000)
        assertEquals(newlines + "xbar", render(newlines + "x{{foo}}", mapOf("foo" to "bar")))
        assertEquals("bar" + newlines + "xbar", render("{{foo}}" + newlines + "x{{foo}}", mapOf("foo" to "bar")))
    }

    @Test
    fun `should find partial indentation in linear time`() {
        val spaces = " ".repeat(100000)
        assertEquals(
            spaces + "x\n  bar\n",
            render(spaces + "x\n  {{> dude}}\n", partials = mapOf("dude" to "bar\n")),
        )
    }
}
