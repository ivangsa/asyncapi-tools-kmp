package com.asyncapi.kmp.handlebars.runtime

import com.asyncapi.kmp.handlebars.BlockOptions
import com.asyncapi.kmp.handlebars.CompileOptions
import com.asyncapi.kmp.handlebars.DataFrame
import com.asyncapi.kmp.handlebars.Handlebars
import com.asyncapi.kmp.handlebars.Helper
import com.asyncapi.kmp.handlebars.RuntimeOptions
import kotlin.test.Test
import kotlin.test.assertEquals

/** Upstream: `spec/data.js`. */
class DataRuntimeTest {
    @Test
    fun `passing in data to a compiled function that expects data - works with helpers`() {
        val hello = Helper { context, options ->
            val adjective = options.data?.get("adjective")
            val noun = (context as Map<*, *>)["noun"]
            "$adjective $noun"
        }
        val data = DataFrame.create(null)
        data["adjective"] = "happy"
        assertEquals(
            "happy cat",
            render(
                "{{hello}}",
                mapOf("noun" to "cat"),
                helpers = mapOf("hello" to hello),
                options = CompileOptions(data = true),
                runtime = RuntimeOptions(data = data),
            ),
        )
    }

    @Test
    fun `deep @foo triggers automatic top-level data`() {
        val let = Helper { context, options ->
            val frame = Handlebars.createFrame(options.data)
            for ((key, value) in options.hash) frame[key] = value
            options.fn!!.apply(context, BlockOptions(data = frame))
        }
        assertEquals(
            "Hello world",
            render(
                "{{#let world=\"world\"}}{{#if foo}}{{#if foo}}Hello {{@world}}{{/if}}{{/if}}{{/let}}",
                mapOf("foo" to true),
                helpers = mapOf("let" to let),
            ),
        )
    }

    @Test
    fun `data can be looked up via @foo`() {
        val data = DataFrame.create(null)
        data["hello"] = "hello"
        assertEquals("hello", render("{{@hello}}", runtime = RuntimeOptions(data = data)))
    }

    @Test
    fun `parameter data can be looked up via @foo`() {
        val hello = Helper { _, options -> "Hello ${options.params[0]}" }
        val data = DataFrame.create(null)
        data["world"] = "world"
        assertEquals("Hello world", render("{{hello @world}}", helpers = mapOf("hello" to hello), runtime = RuntimeOptions(data = data)))
    }

    @Test
    fun `hash values can be looked up via @foo`() {
        val hello = Helper { _, options -> "Hello ${options.hash["noun"]}" }
        val data = DataFrame.create(null)
        data["world"] = "world"
        assertEquals(
            "Hello world",
            render("{{hello noun=@world}}", helpers = mapOf("hello" to hello), runtime = RuntimeOptions(data = data)),
        )
    }

    @Test
    fun `nested parameter data can be looked up via @foo_bar`() {
        val hello = Helper { _, options -> "Hello ${options.params[0]}" }
        val data = DataFrame.create(null)
        data["world"] = mapOf("bar" to "world")
        assertEquals(
            "Hello world",
            render("{{hello @world.bar}}", helpers = mapOf("hello" to hello), runtime = RuntimeOptions(data = data)),
        )
    }

    @Test
    fun `nested parameter data does not fail with @world_bar`() {
        val hello = Helper { _, options -> "Hello ${options.params[0]}" }
        val data = DataFrame.create(null)
        data["foo"] = mapOf("bar" to "world")
        assertEquals(
            "Hello undefined",
            render("{{hello @world.bar}}", helpers = mapOf("hello" to hello), runtime = RuntimeOptions(data = data)),
        )
    }

    @Test
    fun `parameter data throws when using complex scope references`() {
        assertMessage("Invalid path") { render("{{#goodbyes}}{{text}} cruel {{@foo/../name}}! {{/goodbyes}}") }
    }

    @Test
    fun `data can be functions`() {
        val data = DataFrame.create(null)
        data["hello"] = Helper { _, _ -> "hello" }
        assertEquals("hello", render("{{@hello}}", runtime = RuntimeOptions(data = data)))
    }

    @Test
    fun `data can be functions with params`() {
        val data = DataFrame.create(null)
        data["hello"] = Helper { _, options -> options.params[0] }
        assertEquals("hello", render("{{@hello \"hello\"}}", runtime = RuntimeOptions(data = data)))
    }

    @Test
    fun `data is inherited downstream`() {
        val let = Helper { context, options ->
            val frame = Handlebars.createFrame(options.data)
            for ((key, value) in options.hash) frame[key] = value
            options.fn!!.apply(context, BlockOptions(data = frame))
        }
        assertEquals(
            "2hello world1",
            render(
                "{{#let foo=1 bar=2}}{{#let foo=bar.baz}}{{@bar}}{{@foo}}{{/let}}{{@foo}}{{/let}}",
                mapOf("bar" to mapOf("baz" to "hello world")),
                helpers = mapOf("let" to let),
                options = CompileOptions(data = true),
                runtime = RuntimeOptions(data = DataFrame.create(null)),
            ),
        )
    }

    @Test
    fun `you can override inherited data when invoking a helper`() {
        val let = Helper { context, options ->
            val frame = Handlebars.createFrame(options.data)
            frame["foo"] = "replaced"
            options.fn!!.apply(context, BlockOptions(data = frame))
        }
        val data = DataFrame.create(null)
        data["foo"] = "root"
        assertEquals(
            "replaced",
            render("{{#let}}{{@foo}}{{/let}}", helpers = mapOf("let" to let), runtime = RuntimeOptions(data = data)),
        )
    }

    @Test
    fun `the root context can be looked up via @root`() {
        assertEquals("hello", render("{{@root.foo}}", mapOf("foo" to "hello")))
        val data = DataFrame.create(null)
        data["root"] = mapOf("foo" to "passed")
        assertEquals("passed", render("{{@root.foo}}", mapOf("foo" to "hello"), runtime = RuntimeOptions(data = data)))
    }

    @Test
    fun `data frame depth`() {
        val helper = Helper { context, options ->
            val frame = Handlebars.createFrame(options.data)
            val depth = options.data?.get("depth")
            frame["depth"] = if (depth is Number) depth.toInt() + 1 else 1
            options.fn!!.apply(context, BlockOptions(data = frame))
        }
        val data = DataFrame.create(null)
        data["depth"] = 0
        assertEquals(
            "1 0",
            render(
                "{{#helper}}{{@./depth}} {{@../depth}}{{/helper}}",
                helpers = mapOf("helper" to helper),
                runtime = RuntimeOptions(data = data),
            ),
        )
    }
}
