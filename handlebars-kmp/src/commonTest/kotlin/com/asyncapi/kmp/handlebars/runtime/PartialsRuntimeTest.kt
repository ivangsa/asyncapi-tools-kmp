package com.asyncapi.kmp.handlebars.runtime

import com.asyncapi.kmp.handlebars.CompileOptions
import com.asyncapi.kmp.handlebars.Handlebars
import com.asyncapi.kmp.handlebars.Helper
import com.asyncapi.kmp.handlebars.Partial
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails

/** Upstream: `spec/partials.js`. */
class PartialsRuntimeTest {
    @Test
    fun `dynamic partials`() {
        val partial = Helper { _, _ -> "dude" }
        assertEquals(
            "ok",
            render("{{> (partial)}}", mapOf("partial" to partial), partials = mapOf("dude" to "ok")),
        )
    }

    @Test
    fun `failing dynamic partials`() {
        assertMessage("The partial missing could not be found") {
            render("{{> (partial)}}", helpers = mapOf("partial" to Helper { _, _ -> "missing" }))
        }
    }

    @Test
    fun `partials with string context`() {
        assertEquals("Dudes: dudes", render("Dudes: {{>dude \"dudes\"}}", partials = mapOf("dude" to "{{.}}")))
    }

    @Test
    fun `partials with undefined context`() {
        assertEquals("Dudes:  Empty", render("Dudes: {{>dude dudes}}", partials = mapOf("dude" to "{{foo}} Empty")))
    }

    @Test
    fun `partials with duplicate parameters`() {
        assertMessage("Unsupported number of partial arguments: 2 - 1:7") {
            render("Dudes: {{>dude dudes foo bar=baz}}")
        }
    }

    @Test
    fun `partial in a partial`() {
        assertEquals(
            "Yehuda <a href=\"http://yehuda\">http://yehuda</a>",
            render(
                "{{>dude}}",
                mapOf("name" to "Yehuda", "url" to "http://yehuda"),
                partials = mapOf("dude" to "{{name}} {{> url}}", "url" to "<a href=\"{{url}}\">{{url}}</a>"),
            ),
        )
    }

    @Test
    fun `rendering undefined partial throws an exception`() {
        assertMessage("The partial whatever could not be found") { render("{{> whatever}}") }
    }

    @Test
    fun `registering undefined partial throws an exception`() {
        assertMessage("Attempting to register a partial called \"undefined_test\" as undefined") {
            Handlebars.create().registerPartial("undefined_test", null as String?)
        }
    }

    @Test
    fun `rendering template partial in vm mode throws an exception`() {
        assertMessage("The partial whatever could not be found") { render("{{> whatever}}") }
    }

    @Test
    fun `rendering function partial in vm mode`() {
        val dude = Partial { context ->
            val map = context as Map<*, *>
            "${map["name"]} (${map["url"]}) "
        }
        assertEquals(
            "Dudes: Yehuda (http://yehuda) ",
            render("Dudes: {{> dude}}", mapOf("name" to "Yehuda", "url" to "http://yehuda"), partialFns = mapOf("dude" to dude)),
        )
    }

    @Test
    fun `GH-14 a partial preceding a selector`() {
        assertEquals(
            "Dudes: Jeepers Creepers",
            render(
                "Dudes: {{>dude}} {{anotherDude}}",
                mapOf("name" to "Jeepers", "anotherDude" to "Creepers"),
                partials = mapOf("dude" to "{{name}}"),
            ),
        )
    }

    @Test
    fun `Partials with slash paths`() {
        assertEquals(
            "Dudes: Jeepers",
            render("Dudes: {{> shared/dude}}", mapOf("name" to "Jeepers"), partials = mapOf("shared/dude" to "{{name}}")),
        )
    }

    @Test
    fun `Partials with slash and point paths`() {
        assertEquals(
            "Dudes: Jeepers",
            render(
                "Dudes: {{> shared/dude.thing}}",
                mapOf("name" to "Jeepers"),
                partials = mapOf("shared/dude.thing" to "{{name}}"),
            ),
        )
    }

    @Test
    fun `Global Partials`() {
        val env = Handlebars.create()
        env.registerPartial("globalTest", "{{anotherDude}}")
        env.registerPartial("shared/dude", "{{name}}")
        val out = env.compile("Dudes: {{> shared/dude}} {{> globalTest}}")
            .apply(mapOf("name" to "Jeepers", "anotherDude" to "Creepers"))
        assertEquals("Dudes: Jeepers Creepers", out)
        env.unregisterPartial("globalTest")
        assertFails { env.compile("{{> globalTest}}").apply(emptyMap<String, Any?>()) }
    }

    @Test
    fun `Multiple partial registration`() {
        val env = Handlebars.create()
        env.registerPartials(mapOf("shared/dude" to "{{name}}", "globalTest" to "{{anotherDude}}"))
        assertEquals(
            "Dudes: Jeepers Creepers",
            env.compile("Dudes: {{> shared/dude}} {{> globalTest}}").apply(mapOf("name" to "Jeepers", "anotherDude" to "Creepers")),
        )
    }

    @Test
    fun `Partials with integer path`() {
        assertEquals("Dudes: Jeepers", render("Dudes: {{> 404}}", mapOf("name" to "Jeepers"), partials = mapOf("404" to "{{name}}")))
    }

    @Test
    fun `Partials with complex path`() {
        assertEquals(
            "Dudes: Jeepers",
            render("Dudes: {{> 404/asdf?.bar}}", mapOf("name" to "Jeepers"), partials = mapOf("404/asdf?.bar" to "{{name}}")),
        )
    }

    @Test
    fun `Partials with escaped`() {
        assertEquals(
            "Dudes: Jeepers",
            render("Dudes: {{> [+404/asdf?.bar]}}", mapOf("name" to "Jeepers"), partials = mapOf("+404/asdf?.bar" to "{{name}}")),
        )
    }

    @Test
    fun `Partials with string`() {
        assertEquals(
            "Dudes: Jeepers",
            render("Dudes: {{> '+404/asdf?.bar'}}", mapOf("name" to "Jeepers"), partials = mapOf("+404/asdf?.bar" to "{{name}}")),
        )
    }

    @Test
    fun `should handle empty partial`() {
        assertEquals("Dudes: ", render("Dudes: {{> dude}}", partials = mapOf("dude" to "")))
    }

    @Test
    fun `throws on a function partial that returns no output`() {
        assertMessage("The partial dude returned no output: partials must return a string") {
            render("{{> dude}}", partialFns = mapOf("dude" to Partial { _ -> null }))
        }
    }

    @Test
    fun `should render partial block as default`() {
        assertEquals("success", render("{{#> dude}}success{{/dude}}"))
    }

    @Test
    fun `should execute default block with proper context`() {
        assertEquals(
            "success",
            render("{{#> dude context}}{{value}}{{/dude}}", mapOf("context" to mapOf("value" to "success"))),
        )
    }

    @Test
    fun `should not use partial block if partial exists`() {
        assertEquals("success", render("{{#> dude}}fail{{/dude}}", partials = mapOf("dude" to "success")))
    }

    @Test
    fun `should render block from partial`() {
        assertEquals(
            "success",
            render("{{#> dude}}success{{/dude}}", partials = mapOf("dude" to "{{> @partial-block }}")),
        )
    }

    @Test
    fun `should be able to render the partial-block twice`() {
        assertEquals(
            "success success",
            render(
                "{{#> dude}}success{{/dude}}",
                partials = mapOf("dude" to "{{> @partial-block }} {{> @partial-block }}"),
            ),
        )
    }

    @Test
    fun `should be able to access the @data frame from a partial-block`() {
        assertEquals(
            "<code>before-block: success in-block: success</code>",
            render(
                "{{#> dude}}in-block: {{@root/value}}{{/dude}}",
                mapOf("value" to "success"),
                partials = mapOf("dude" to "<code>before-block: {{@root/value}} {{>   @partial-block }}</code>"),
            ),
        )
    }

    @Test
    fun `should render nested partial blocks`() {
        assertEquals(
            "<template><outer><nested><outer-block>success</outer-block></nested></outer></template>",
            render(
                "<template>{{#> outer}}{{value}}{{/outer}}</template>",
                mapOf("value" to "success"),
                partials = mapOf(
                    "outer" to "<outer>{{#> nested}}<outer-block>{{> @partial-block}}</outer-block>{{/nested}}</outer>",
                    "nested" to "<nested>{{> @partial-block}}</nested>",
                ),
            ),
        )
    }

    @Test
    fun `should render nested partial blocks at different nesting levels`() {
        assertEquals(
            "<template><outer><nested><outer-block>success</outer-block></nested>success</outer></template>",
            render(
                "<template>{{#> outer}}{{value}}{{/outer}}</template>",
                mapOf("value" to "success"),
                partials = mapOf(
                    "outer" to "<outer>{{#> nested}}<outer-block>{{> @partial-block}}</outer-block>{{/nested}}{{> @partial-block}}</outer>",
                    "nested" to "<nested>{{> @partial-block}}</nested>",
                ),
            ),
        )
    }

    @Test
    fun `hash merge and explicit partial context`() {
        assertEquals(
            "foo u",
            render("{{> dude name=\"foo\"}}", mapOf("name" to "old", "url" to "u"), partials = mapOf("dude" to "{{name}} {{url}}")),
        )
        assertEquals(
            "[]",
            render(
                "{{> dude}}",
                mapOf("name" to "old"),
                partials = mapOf("dude" to "[{{name}}]"),
                options = CompileOptions(explicitPartialContext = true),
            ),
        )
        assertEquals(
            "foo ()",
            render(
                "{{> dude name=\"foo\"}}",
                mapOf("name" to "old", "url" to "u"),
                partials = mapOf("dude" to "{{name}} ({{url}})"),
                options = CompileOptions(explicitPartialContext = true),
            ),
        )
    }

    @Test
    fun `noEscape is inherited by partials`() {
        assertEquals(
            "< <",
            render("{{a}} {{> p}}", mapOf("a" to "<"), partials = mapOf("p" to "{{a}}"), options = CompileOptions(noEscape = true)),
        )
    }

    @Test
    fun `should propagate block parameters to default block`() {
        assertEquals(
            "success",
            render(
                "{{#with context as |me|}}{{#> dude}}{{me.value}}{{/dude}}{{/with}}",
                mapOf("context" to mapOf("value" to "success")),
            ),
        )
    }

    @Test
    fun `should render block from partial with context`() {
        assertEquals(
            "success",
            render(
                "{{#> dude}}{{value}}{{/dude}}",
                mapOf("context" to mapOf("value" to "success")),
                partials = mapOf("dude" to "{{#with context}}{{> @partial-block }}{{/with}}"),
            ),
        )
        assertEquals(
            "success",
            render(
                "{{#> dude}}{{../context/value}}{{/dude}}",
                mapOf("context" to mapOf("value" to "success")),
                partials = mapOf("dude" to "{{#with context}}{{> @partial-block }}{{/with}}"),
            ),
        )
    }

    @Test
    fun `should allow the #each-helper to be used along with partial-blocks`() {
        assertEquals(
            "<template><list><item>value = a</item><item>value = b</item><item>value = c</item></list></template>",
            render(
                "<template>{{#> list value}}value = {{.}}{{/list}}</template>",
                mapOf("value" to listOf("a", "b", "c")),
                partials = mapOf("list" to "<list>{{#each .}}<item>{{> @partial-block}}</item>{{/each}}</list>"),
            ),
        )
    }

    @Test
    fun `should render block from partial with context (twice)`() {
        assertEquals(
            "success success",
            render(
                "{{#> dude}}{{value}}{{/dude}}",
                mapOf("context" to mapOf("value" to "success")),
                partials = mapOf("dude" to "{{#with context}}{{> @partial-block }} {{> @partial-block }}{{/with}}"),
            ),
        )
    }

    @Test
    fun `should render block from partial with block params`() {
        assertEquals(
            "success",
            render(
                "{{#with context as |me|}}{{#> dude}}{{me.value}}{{/dude}}{{/with}}",
                mapOf("context" to mapOf("value" to "success")),
                partials = mapOf("dude" to "{{> @partial-block }}"),
            ),
        )
    }

    @Test
    fun `should render nested partial blocks at different nesting levels (twice)`() {
        assertEquals(
            "<template><outer><nested><outer-block>success success</outer-block></nested>success+success</outer></template>",
            render(
                "<template>{{#> outer}}{{value}}{{/outer}}</template>",
                mapOf("value" to "success"),
                partials = mapOf(
                    "outer" to "<outer>{{#> nested}}<outer-block>{{> @partial-block}} {{> @partial-block}}</outer-block>{{/nested}}{{> @partial-block}}+{{> @partial-block}}</outer>",
                    "nested" to "<nested>{{> @partial-block}}</nested>",
                ),
            ),
        )
    }

    @Test
    fun `should render nested partial blocks (twice at each level)`() {
        assertEquals(
            "<template><outer><nested><outer-block>success success</outer-block><outer-block>success success</outer-block></nested></outer></template>",
            render(
                "<template>{{#> outer}}{{value}}{{/outer}}</template>",
                mapOf("value" to "success"),
                partials = mapOf(
                    "outer" to "<outer>{{#> nested}}<outer-block>{{> @partial-block}} {{> @partial-block}}</outer-block>{{/nested}}</outer>",
                    "nested" to "<nested>{{> @partial-block}}{{> @partial-block}}</nested>",
                ),
            ),
        )
    }

    @Test
    fun `should define inline partials for template`() {
        assertEquals("success", render("{{#*inline \"myPartial\"}}success{{/inline}}{{> myPartial}}"))
    }

    @Test
    fun `should support recursively invoked inline partials`() {
        val node = mapOf(
            "name" to "root",
            "children" to listOf(
                mapOf("name" to "child", "children" to listOf(mapOf("name" to "leaf"))),
            ),
        )
        assertEquals(
            "root<child<leaf>>",
            render(
                "{{#*inline \"node\"}}{{name}}{{#if children}}<{{#each children}}{{> node}}{{/each}}>{{/if}}{{/inline}}{{> node}}",
                node,
            ),
        )
    }

    @Test
    fun `should overwrite multiple partials in the same template`() {
        assertEquals(
            "success",
            render("{{#*inline \"myPartial\"}}fail{{/inline}}{{#*inline \"myPartial\"}}success{{/inline}}{{> myPartial}}"),
        )
    }

    @Test
    fun `should define inline partials for block`() {
        assertEquals(
            "success",
            render("{{#with .}}{{#*inline \"myPartial\"}}success{{/inline}}{{> myPartial}}{{/with}}"),
        )
        assertMessage("myPartial could not") {
            render("{{#with .}}{{#*inline \"myPartial\"}}success{{/inline}}{{/with}}{{> myPartial}}")
        }
    }

    @Test
    fun `should override global partials`() {
        assertEquals(
            "success",
            render(
                "{{#*inline \"myPartial\"}}success{{/inline}}{{> myPartial}}",
                partialFns = mapOf("myPartial" to Partial { "fail" }),
            ),
        )
    }

    @Test
    fun `should override template partials`() {
        assertEquals(
            "success",
            render(
                "{{#*inline \"myPartial\"}}fail{{/inline}}{{#with .}}{{#*inline \"myPartial\"}}success{{/inline}}{{> myPartial}}{{/with}}",
            ),
        )
    }

    @Test
    fun `should override partials down the entire stack`() {
        assertEquals(
            "success",
            render(
                "{{#with .}}{{#*inline \"myPartial\"}}success{{/inline}}{{#with .}}{{#with .}}{{> myPartial}}{{/with}}{{/with}}{{/with}}",
            ),
        )
    }

    @Test
    fun `should define inline partials for partial call`() {
        assertEquals(
            "success",
            render(
                "{{#*inline \"myPartial\"}}success{{/inline}}{{> dude}}",
                partials = mapOf("dude" to "{{> myPartial }}"),
            ),
        )
    }

    @Test
    fun `should define inline partials in partial block call`() {
        assertEquals(
            "success",
            render(
                "{{#> dude}}{{#*inline \"myPartial\"}}success{{/inline}}{{/dude}}",
                partials = mapOf("dude" to "{{> myPartial }}"),
            ),
        )
    }

    @Test
    fun `should render nested inline partials`() {
        val template = "{{#*inline \"outer\"}}{{#>inner}}<outer-block>{{>@partial-block}}</outer-block>{{/inner}}{{/inline}}" +
            "{{#*inline \"inner\"}}<inner>{{>@partial-block}}</inner>{{/inline}}" +
            "{{#>outer}}{{value}}{{/outer}}"
        assertEquals(
            "<inner><outer-block>success</outer-block></inner>",
            render(template, mapOf("value" to "success")),
        )
    }

    @Test
    fun `should render nested inline partials with partial-blocks on different nesting levels`() {
        val template = "{{#*inline \"outer\"}}{{#>inner}}<outer-block>{{>@partial-block}}</outer-block>{{/inner}}{{>@partial-block}}{{/inline}}" +
            "{{#*inline \"inner\"}}<inner>{{>@partial-block}}</inner>{{/inline}}" +
            "{{#>outer}}{{value}}{{/outer}}"
        assertEquals(
            "<inner><outer-block>success</outer-block></inner>success",
            render(template, mapOf("value" to "success")),
        )
    }

    @Test
    fun `should render nested inline partials (twice at each level)`() {
        val template = "{{#*inline \"outer\"}}{{#>inner}}<outer-block>{{>@partial-block}} {{>@partial-block}}</outer-block>{{/inner}}{{/inline}}" +
            "{{#*inline \"inner\"}}<inner>{{>@partial-block}}{{>@partial-block}}</inner>{{/inline}}" +
            "{{#>outer}}{{value}}{{/outer}}"
        assertEquals(
            "<inner><outer-block>success success</outer-block><outer-block>success success</outer-block></inner>",
            render(template, mapOf("value" to "success")),
        )
    }

    @Test
    fun `indented partials`() {
        val dudes = mapOf(
            "dudes" to listOf(
                mapOf("name" to "Yehuda", "url" to "http://yehuda"),
                mapOf("name" to "Alan", "url" to "http://alan"),
            ),
        )
        assertEquals(
            "Dudes:\n  Yehuda\n  Alan\n",
            render("Dudes:\n{{#dudes}}\n  {{>dude}}\n{{/dudes}}", dudes, partials = mapOf("dude" to "{{name}}\n")),
        )
    }

    @Test
    fun `nested indented partials`() {
        val dudes = mapOf(
            "dudes" to listOf(
                mapOf("name" to "Yehuda", "url" to "http://yehuda"),
                mapOf("name" to "Alan", "url" to "http://alan"),
            ),
        )
        assertEquals(
            "Dudes:\n  Yehuda\n   http://yehuda!\n  Alan\n   http://alan!\n",
            render(
                "Dudes:\n{{#dudes}}\n  {{>dude}}\n{{/dudes}}",
                dudes,
                partials = mapOf("dude" to "{{name}}\n {{> url}}", "url" to "{{url}}!\n"),
            ),
        )
    }

    @Test
    fun `prevent nested indented partials`() {
        val dudes = mapOf(
            "dudes" to listOf(
                mapOf("name" to "Yehuda", "url" to "http://yehuda"),
                mapOf("name" to "Alan", "url" to "http://alan"),
            ),
        )
        assertEquals(
            "Dudes:\n  Yehuda\n http://yehuda!\n  Alan\n http://alan!\n",
            render(
                "Dudes:\n{{#dudes}}\n  {{>dude}}\n{{/dudes}}",
                dudes,
                partials = mapOf("dude" to "{{name}}\n {{> url}}", "url" to "{{url}}!\n"),
                options = CompileOptions(preventIndent = true),
            ),
        )
    }

    @Test
    fun `partials can access parents`() {
        val ctx = mapOf(
            "root" to "yes",
            "dudes" to listOf(
                mapOf("name" to "Yehuda", "url" to "http://yehuda"),
                mapOf("name" to "Alan", "url" to "http://alan"),
            ),
        )
        assertEquals(
            "Dudes: Yehuda (http://yehuda) yes Alan (http://alan) yes ",
            render(
                "Dudes: {{#dudes}}{{> dude}}{{/dudes}}",
                ctx,
                partials = mapOf("dude" to "{{name}} ({{url}}) {{root}} "),
                options = CompileOptions(compat = true),
            ),
        )
    }

    @Test
    fun `partials can access parents with custom context`() {
        val ctx = mapOf(
            "root" to "yes",
            "dudes" to listOf(
                mapOf("name" to "Yehuda", "url" to "http://yehuda"),
                mapOf("name" to "Alan", "url" to "http://alan"),
            ),
        )
        assertEquals(
            "Dudes: Yehuda (http://yehuda) yes Alan (http://alan) yes ",
            render(
                "Dudes: {{#dudes}}{{> dude \"test\"}}{{/dudes}}",
                ctx,
                partials = mapOf("dude" to "{{name}} ({{url}}) {{root}} "),
                options = CompileOptions(compat = true),
            ),
        )
    }

    @Test
    fun `partials can access parents without data`() {
        val ctx = mapOf(
            "root" to "yes",
            "dudes" to listOf(
                mapOf("name" to "Yehuda", "url" to "http://yehuda"),
                mapOf("name" to "Alan", "url" to "http://alan"),
            ),
        )
        assertEquals(
            "Dudes: Yehuda (http://yehuda) yes Alan (http://alan) yes ",
            render(
                "Dudes: {{#dudes}}{{> dude}}{{/dudes}}",
                ctx,
                partials = mapOf("dude" to "{{name}} ({{url}}) {{root}} "),
                options = CompileOptions(data = false, compat = true),
            ),
        )
    }

    @Test
    fun `partials inherit compat`() {
        val ctx = mapOf(
            "root" to "yes",
            "dudes" to listOf(
                mapOf("name" to "Yehuda", "url" to "http://yehuda"),
                mapOf("name" to "Alan", "url" to "http://alan"),
            ),
        )
        assertEquals(
            "Dudes: Yehuda (http://yehuda) yes Alan (http://alan) yes ",
            render(
                "Dudes: {{> dude}}",
                ctx,
                partials = mapOf("dude" to "{{#dudes}}{{name}} ({{url}}) {{root}} {{/dudes}}"),
                options = CompileOptions(compat = true),
            ),
        )
    }
}
