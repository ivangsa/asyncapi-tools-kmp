package com.asyncapi.kmp.handlebars.runtime

import com.asyncapi.kmp.handlebars.BlockOptions
import com.asyncapi.kmp.handlebars.CompileOptions
import com.asyncapi.kmp.handlebars.Handlebars
import com.asyncapi.kmp.handlebars.Helper
import com.asyncapi.kmp.handlebars.HelperOptions
import com.asyncapi.kmp.handlebars.RuntimeOptions
import com.asyncapi.kmp.handlebars.SafeString
import com.asyncapi.kmp.handlebars.parser.jsNumberToString
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFails

/**
 * Upstream: `spec/helpers.js`.
 * Dropped: xit "helper for nested raw block works if nested raw blocks are broken";
 * "fails with multiple and args" (`registerHelper(map, extra)` is a JS overload).
 */
class HelpersRuntimeTest {
    @Test
    fun `helper with complex lookup$`() {
        assertEquals(
            "<a href=\"/root/goodbye\">Goodbye</a>",
            render(
                "{{#goodbyes}}{{{link ../prefix}}}{{/goodbyes}}",
                mapOf("prefix" to "/root", "goodbyes" to listOf(mapOf("text" to "Goodbye", "url" to "goodbye"))),
                mapOf("link" to Helper { ctx, options ->
                    val row = ctx as Map<*, *>
                    "<a href=\"${options.params[0]}/${row["url"]}\">${row["text"]}</a>"
                }),
            ),
        )
    }

    @Test
    fun `helper for raw block gets raw content`() {
        assertEquals(
            " {{test}} ",
            render(
                "{{{{raw}}}} {{test}} {{{{/raw}}}}",
                mapOf("test" to "hello"),
                mapOf("raw" to Helper { _, options -> options.fn!!.apply(null, null) }),
            ),
        )
    }

    @Test
    fun `helper for raw block gets parameters`() {
        assertEquals(
            " {{test}} 123",
            render(
                "{{{{raw 1 2 3}}}} {{test}} {{{{/raw}}}}",
                mapOf("test" to "hello"),
                mapOf("raw" to Helper { _, options ->
                    options.fn!!.apply(null, null) +
                        num(options.params[0]) + num(options.params[1]) + num(options.params[2])
                }),
            ),
        )
    }

    @Test
    fun `helper for nested raw block gets raw content`() {
        assertEquals(
            " {{{{b}}}} {{{{/b}}}} ",
            render(
                "{{{{identity}}}} {{{{b}}}} {{{{/b}}}} {{{{/identity}}}}",
                helpers = identity,
            ),
        )
    }

    @Test
    fun `helper for nested raw block works with empty content`() {
        assertEquals("", render("{{{{identity}}}}{{{{/identity}}}}", helpers = identity))
    }

    @Test
    fun `helper for nested raw block closes after first matching close`() {
        assertEquals(
            "abc abc",
            render(
                "{{{{identity}}}}abc{{{{/identity}}}} {{{{identity}}}}abc{{{{/identity}}}}",
                helpers = identity,
            ),
        )
    }

    @Test
    fun `helper for nested raw block throw exception when with missing closing braces`() {
        assertFails { render("{{{{a}}}} {{{{/a") }
    }

    @Test
    fun `helper block with identical context`() {
        val byes = listOf("Goodbye", "goodbye", "GOODBYE")
        assertEquals(
            "Goodbye Alan! goodbye Alan! GOODBYE Alan! ",
            render(
                "{{#goodbyes}}{{name}}{{/goodbyes}}",
                mapOf("name" to "Alan"),
                mapOf("goodbyes" to Helper { ctx, options ->
                    byes.joinToString("") { "$it ${options.fn!!.apply(ctx, null)}! " }
                }),
            ),
        )
    }

    @Test
    fun `helper block with complex lookup expression`() {
        val byes = listOf("Goodbye", "goodbye", "GOODBYE")
        assertEquals(
            "Goodbye Alan! goodbye Alan! GOODBYE Alan! ",
            render(
                "{{#goodbyes}}{{../name}}{{/goodbyes}}",
                mapOf("name" to "Alan"),
                mapOf("goodbyes" to Helper { _, options ->
                    byes.joinToString("") { "$it ${options.fn!!.apply(emptyMap<String, Any?>(), null)}! " }
                }),
            ),
        )
    }

    @Test
    fun `helper with complex lookup and nested template`() {
        assertEquals(
            "<a href=\"/root/goodbye\">Goodbye</a>",
            render(linkTemplate, linkInput, linkHelpers),
        )
    }

    @Test
    fun `helper with complex lookup and nested template in VM+Compiler`() {
        assertEquals(
            "<a href=\"/root/goodbye\">Goodbye</a>",
            render(linkTemplate, linkInput, linkHelpers),
        )
    }

    @Test
    fun `helper returning undefined value`() {
        val helpers = mapOf("nothere" to Helper { _, _ -> null })
        assertEquals(" ", render(" {{nothere}}", helpers = helpers))
        assertEquals(" ", render(" {{#nothere}}{{/nothere}}", helpers = helpers))
    }

    @Test
    fun `block helper`() {
        assertEquals(
            "GOODBYE! cruel world!",
            render(
                "{{#goodbyes}}{{text}}! {{/goodbyes}}cruel {{world}}!",
                mapOf("world" to "world"),
                mapOf("goodbyes" to Helper { _, options -> options.fn!!.apply(mapOf("text" to "GOODBYE"), null) }),
            ),
        )
    }

    @Test
    fun `block helper staying in the same context`() {
        assertEquals(
            "<form><p>Yehuda</p></form>",
            render(
                "{{#form}}<p>{{name}}</p>{{/form}}",
                mapOf("name" to "Yehuda"),
                mapOf("form" to Helper { ctx, options -> "<form>${options.fn!!.apply(ctx, null)}</form>" }),
            ),
        )
    }

    @Test
    fun `block helper should have context in this`() {
        val people = listOf(mapOf("name" to "Alan", "id" to 1), mapOf("name" to "Yehuda", "id" to 2))
        assertEquals(
            "<ul><li><a href=\"/people/1\">Alan</a></li><li><a href=\"/people/2\">Yehuda</a></li></ul>",
            render(
                "<ul>{{#people}}<li>{{#link}}{{name}}{{/link}}</li>{{/people}}</ul>",
                mapOf("people" to people),
                mapOf("link" to Helper { ctx, options ->
                    val row = ctx as Map<*, *>
                    "<a href=\"/people/${row["id"]}\">${options.fn!!.apply(ctx, null)}</a>"
                }),
            ),
        )
    }

    @Test
    fun `block helper for undefined value`() {
        assertEquals("", render("{{#empty}}shouldn't render{{/empty}}"))
    }

    @Test
    fun `block helper passing a new context`() {
        assertEquals(
            "<form><p>Yehuda</p></form>",
            render(
                "{{#form yehuda}}<p>{{name}}</p>{{/form}}",
                mapOf("yehuda" to mapOf("name" to "Yehuda")),
                mapOf("form" to Helper { _, options ->
                    "<form>${options.fn!!.apply(options.params[0], null)}</form>"
                }),
            ),
        )
    }

    @Test
    fun `block helper passing a complex path context`() {
        assertEquals(
            "<form><p>Harold</p></form>",
            render(
                "{{#form yehuda/cat}}<p>{{name}}</p>{{/form}}",
                mapOf("yehuda" to mapOf("name" to "Yehuda", "cat" to mapOf("name" to "Harold"))),
                mapOf("form" to Helper { _, options ->
                    "<form>${options.fn!!.apply(options.params[0], null)}</form>"
                }),
            ),
        )
    }

    @Test
    fun `nested block helpers`() {
        assertEquals(
            "<form><p>Yehuda</p><a href=\"Yehuda\">Hello</a></form>",
            render(
                "{{#form yehuda}}<p>{{name}}</p>{{#link}}Hello{{/link}}{{/form}}",
                mapOf("yehuda" to mapOf("name" to "Yehuda")),
                mapOf(
                    "link" to Helper { ctx, options ->
                        val name = (ctx as Map<*, *>)["name"]
                        "<a href=\"$name\">${options.fn!!.apply(ctx, null)}</a>"
                    },
                    "form" to Helper { _, options ->
                        "<form>${options.fn!!.apply(options.params[0], null)}</form>"
                    },
                ),
            ),
        )
    }

    @Test
    fun `block helper inverted sections`() {
        val string = "{{#list people}}{{name}}{{^}}<em>Nobody's here</em>{{/list}}"
        assertEquals(
            "<ul><li>Alan</li><li>Yehuda</li></ul>",
            render(string, mapOf("people" to listOf(mapOf("name" to "Alan"), mapOf("name" to "Yehuda"))), listHelper),
        )
        assertEquals(
            "<p><em>Nobody's here</em></p>",
            render(string, mapOf("people" to emptyList<Any?>()), listHelper),
        )
        assertEquals(
            "<p>Nobody&#x27;s here</p>",
            render(
                "{{#list people}}Hello{{^}}{{message}}{{/list}}",
                mapOf("people" to emptyList<Any?>(), "message" to "Nobody's here"),
                listHelper,
            ),
        )
    }

    @Test
    fun `pathed lambas with parameters`() {
        val hash = mutableMapOf<String, Any?>()
        hash["helper"] = Helper { _, _ -> "winning" }
        hash["hash"] = hash
        val helpers = mapOf("./helper" to Helper { _, _ -> "fail" })
        assertEquals("winning", render("{{./helper 1}}", hash, helpers))
        assertEquals("winning", render("{{hash/helper 1}}", hash, helpers))
    }

    @Test
    fun `providing a helpers hash`() {
        val world = mapOf("world" to Helper { _, _ -> "world" })
        assertEquals(
            "Goodbye cruel world!",
            render("Goodbye {{cruel}} {{world}}!", mapOf("cruel" to "cruel"), world),
        )
        assertEquals(
            "Goodbye cruel world!",
            render(
                "Goodbye {{#iter}}{{cruel}} {{world}}{{/iter}}!",
                mapOf("iter" to listOf(mapOf("cruel" to "cruel"))),
                world,
            ),
        )
    }

    @Test
    fun `in cases of conflict, helpers win`() {
        val helpers = mapOf("lookup" to Helper { _, _ -> "helpers" })
        assertEquals("helpers", render("{{{lookup}}}", mapOf("lookup" to "Explicit"), helpers))
        assertEquals("helpers", render("{{lookup}}", mapOf("lookup" to "Explicit"), helpers))
    }

    @Test
    fun `the helpers hash is available is nested contexts`() {
        assertEquals(
            "helper",
            render(
                "{{#outer}}{{#inner}}{{helper}}{{/inner}}{{/outer}}",
                mapOf("outer" to mapOf("inner" to mapOf("unused" to emptyList<Any?>()))),
                mapOf("helper" to Helper { _, _ -> "helper" }),
            ),
        )
    }

    @Test
    fun `the helper hash should augment the global hash`() {
        val env = Handlebars.create()
        env.registerHelper("test_helper", Helper { _, _ -> "found it!" })
        assertEquals(
            "found it! Goodbye cruel world!!",
            env.compile("{{test_helper}} {{#if cruel}}Goodbye {{cruel}} {{world}}!{{/if}}").apply(
                mapOf("cruel" to "cruel"),
                RuntimeOptions(helpers = mapOf("world" to Helper { _, _ -> "world!" })),
            ),
        )
    }

    @Test
    fun `unregisters`() {
        val env = Handlebars.create()
        env.registerHelper("foo", Helper { _, _ -> "fail" })
        env.unregisterHelper("foo")
        assertEquals("", env.compile("{{foo}}").apply(emptyMap<String, Any?>()))
        env.unregisterHelper("if")
        assertMessage("Missing helper: \"if\"") {
            env.compile("{{#if true}}yes{{/if}}").apply(emptyMap<String, Any?>())
        }
        env.registerHelper("if", Helper { _, options -> options.fn!!.apply(null, null) })
        assertEquals("yes", env.compile("{{#if true}}yes{{/if}}").apply(emptyMap<String, Any?>()))
    }

    @Test
    fun `allows multiple globals`() {
        assertEquals(
            "found it! Goodbye cruel world!!",
            render(
                "{{testHelper}} {{#if cruel}}Goodbye {{cruel}} {{world}}!{{/if}}",
                mapOf("cruel" to "cruel"),
                mapOf(
                    "world" to Helper { _, _ -> "world!" },
                    "testHelper" to Helper { _, _ -> "found it!" },
                ),
            ),
        )
    }

    @Test
    fun `decimal number literals work`() {
        assertEquals(
            "Message: Hello -1.2 1.2 times",
            render(
                "Message: {{hello -1.2 1.2}}",
                helpers = mapOf("hello" to Helper { _, options ->
                    "Hello ${num(options.params[0])} ${num(options.params[1])} times"
                }),
            ),
        )
    }

    @Test
    fun `negative number literals work`() {
        assertEquals(
            "Message: Hello -12 times",
            render(
                "Message: {{hello -12}}",
                helpers = mapOf("hello" to Helper { _, options -> "Hello ${num(options.params[0])} times" }),
            ),
        )
    }

    @Test
    fun `simple literals work`() {
        assertEquals(
            "Message: Hello world 12 times: true false",
            render(
                "Message: {{hello \"world\" 12 true false}}",
                helpers = mapOf("hello" to Helper { _, options ->
                    val p = options.params
                    "Hello ${p[0]} ${num(p[1])} times: ${boolText(p[2])} ${boolText(p[3])}"
                }),
            ),
        )
    }

    @Test
    fun `using a quote in the middle of a parameter raises an error`() {
        assertFails { render("Message: {{hello wo\"rld\"}}") }
    }

    @Test
    fun `escaping a String is possible`() {
        assertEquals(
            "Message: Hello \"world\"",
            render(
                "Message: {{{hello \"\\\"world\\\"\"}}}",
                helpers = mapOf("hello" to Helper { _, options -> "Hello ${options.params[0]}" }),
            ),
        )
    }

    @Test
    fun `it works with ' marks`() {
        assertEquals(
            "Message: Hello Alan's world",
            render(
                "Message: {{{hello \"Alan's world\"}}}",
                helpers = mapOf("hello" to Helper { _, options -> "Hello ${options.params[0]}" }),
            ),
        )
    }

    @Test
    fun `simple multi-params work`() {
        assertEquals(
            "Message: Goodbye cruel world",
            render(
                "Message: {{goodbye cruel world}}",
                mapOf("cruel" to "cruel", "world" to "world"),
                mapOf("goodbye" to Helper { _, options -> "Goodbye ${options.params[0]} ${options.params[1]}" }),
            ),
        )
    }

    @Test
    fun `block multi-params work`() {
        assertEquals(
            "Message: Goodbye cruel world",
            render(
                "Message: {{#goodbye cruel world}}{{greeting}} {{adj}} {{noun}}{{/goodbye}}",
                mapOf("cruel" to "cruel", "world" to "world"),
                mapOf("goodbye" to Helper { _, options ->
                    options.fn!!.apply(
                        mapOf("greeting" to "Goodbye", "adj" to options.params[0], "noun" to options.params[1]),
                        null,
                    )
                }),
            ),
        )
    }

    @Test
    fun `helpers can take an optional hash`() {
        assertEquals(
            "GOODBYE CRUEL WORLD 12 TIMES",
            render(
                "{{goodbye cruel=\"CRUEL\" world=\"WORLD\" times=12}}",
                helpers = mapOf("goodbye" to Helper { _, options ->
                    "GOODBYE ${options.hash["cruel"]} ${options.hash["world"]} ${num(options.hash["times"])} TIMES"
                }),
            ),
        )
    }

    @Test
    fun `helpers can take an optional hash with booleans`() {
        val goodbye = Helper { _, options ->
            when (options.hash["print"]) {
                true -> "GOODBYE ${options.hash["cruel"]} ${options.hash["world"]}"
                false -> "NOT PRINTING"
                else -> "THIS SHOULD NOT HAPPEN"
            }
        }
        val helpers = mapOf("goodbye" to goodbye)
        assertEquals(
            "GOODBYE CRUEL WORLD",
            render("{{goodbye cruel=\"CRUEL\" world=\"WORLD\" print=true}}", helpers = helpers),
        )
        assertEquals(
            "NOT PRINTING",
            render("{{goodbye cruel=\"CRUEL\" world=\"WORLD\" print=false}}", helpers = helpers),
        )
    }

    @Test
    fun `block helpers can take an optional hash`() {
        assertEquals(
            "GOODBYE CRUEL world 12 TIMES",
            render(
                "{{#goodbye cruel=\"CRUEL\" times=12}}world{{/goodbye}}",
                helpers = hashBlock,
            ),
        )
    }

    @Test
    fun `block helpers can take an optional hash with single quoted stings`() {
        assertEquals(
            "GOODBYE CRUEL world 12 TIMES",
            render(
                "{{#goodbye cruel=\"CRUEL\" times=12}}world{{/goodbye}}",
                helpers = hashBlock,
            ),
        )
    }

    @Test
    fun `block helpers can take an optional hash with booleans`() {
        val goodbye = Helper { ctx, options ->
            when (options.hash["print"]) {
                true -> "GOODBYE ${options.hash["cruel"]} ${options.fn!!.apply(ctx, null)}"
                false -> "NOT PRINTING"
                else -> "THIS SHOULD NOT HAPPEN"
            }
        }
        val helpers = mapOf("goodbye" to goodbye)
        assertEquals("GOODBYE CRUEL world", render("{{#goodbye cruel=\"CRUEL\" print=true}}world{{/goodbye}}", helpers = helpers))
        assertEquals("NOT PRINTING", render("{{#goodbye cruel=\"CRUEL\" print=false}}world{{/goodbye}}", helpers = helpers))
    }

    @Test
    fun `if a context is not found, helperMissing is used`() {
        assertMessage("Missing helper: \"link_to\"") { render("{{hello}} {{link_to world}}") }
    }

    @Test
    fun `if a context is not found, custom helperMissing is used`() {
        assertEquals(
            "Hello <a>world</a>",
            render(
                "{{hello}} {{link_to world}}",
                mapOf("hello" to "Hello", "world" to "world"),
                mapOf("helperMissing" to Helper { _, options ->
                    if (options.name == "link_to") SafeString("<a>${options.params[0]}</a>") else null
                }),
            ),
        )
    }

    @Test
    fun `if a value is not found, custom helperMissing is used`() {
        assertEquals(
            "Hello <a>winning</a>",
            render(
                "{{hello}} {{link_to}}",
                mapOf("hello" to "Hello", "world" to "world"),
                mapOf("helperMissing" to Helper { _, options ->
                    if (options.name == "link_to") SafeString("<a>winning</a>") else null
                }),
            ),
        )
    }

    @Test
    fun `Known helper should render helper`() {
        assertEquals(
            "foo",
            render(
                "{{hello}}",
                helpers = mapOf("hello" to Helper { _, _ -> "foo" }),
                options = CompileOptions(knownHelpers = mapOf("hello" to true)),
            ),
        )
    }

    @Test
    fun `Unknown helper in knownHelpers only mode should be passed as undefined`() {
        assertEquals(
            "undefined",
            render(
                "{{typeof hello}}",
                helpers = mapOf(
                    "typeof" to Helper { _, options -> if (options.params[0] === Undefined || options.params[0] == null) "undefined" else "defined" },
                    "hello" to Helper { _, _ -> "foo" },
                ),
                options = CompileOptions(knownHelpers = mapOf("typeof" to true), knownHelpersOnly = true),
            ),
        )
    }

    @Test
    fun `Builtin helpers available in knownHelpers only mode`() {
        assertEquals("bar", render("{{#unless foo}}bar{{/unless}}", options = CompileOptions(knownHelpersOnly = true)))
    }

    @Test
    fun `Field lookup works in knownHelpers only mode`() {
        assertEquals("bar", render("{{foo}}", mapOf("foo" to "bar"), options = CompileOptions(knownHelpersOnly = true)))
    }

    @Test
    fun `Conditional blocks work in knownHelpers only mode`() {
        assertEquals("bar", render("{{#foo}}bar{{/foo}}", mapOf("foo" to "baz"), options = CompileOptions(knownHelpersOnly = true)))
    }

    @Test
    fun `Invert blocks work in knownHelpers only mode`() {
        assertEquals("bar", render("{{^foo}}bar{{/foo}}", mapOf("foo" to false), options = CompileOptions(knownHelpersOnly = true)))
    }

    @Test
    fun `Functions are bound to the context in knownHelpers only mode`() {
        val input = mutableMapOf<String, Any?>("bar" to "bar")
        input["foo"] = Helper { ctx, _ -> (ctx as Map<*, *>)["bar"] }
        assertEquals("bar", render("{{foo}}", input, options = CompileOptions(knownHelpersOnly = true)))
    }

    @Test
    fun `Unknown helper call in knownHelpers only mode should throw`() {
        assertMessage("knownHelpersOnly") {
            render("{{typeof hello}}", options = CompileOptions(knownHelpersOnly = true))
        }
    }

    @Test
    fun `lambdas are resolved by blockHelperMissing, not handlebars proper`() {
        assertEquals(
            "yep",
            render("{{#truthy}}yep{{/truthy}}", mapOf("truthy" to Helper { _, _ -> true })),
        )
    }

    @Test
    fun `lambdas resolved by blockHelperMissing are bound to the context`() {
        val input = mutableMapOf<String, Any?>()
        input["truthiness"] = Helper { _, _ -> false }
        input["truthy"] = Helper { ctx, _ ->
            val fn = (ctx as Map<*, *>)["truthiness"] as Helper
            fn.apply(ctx, HelperOptions("", emptyList(), emptyMap(), null, null, null))
        }
        assertEquals("", render("{{#truthy}}yep{{/truthy}}", input))
    }

    @Test
    fun `should include in ambiguous mustache calls`() {
        assertEquals("ran: helper", render("{{helper}}", helpers = nameHelpers()))
    }

    @Test
    fun `should include in helper mustache calls`() {
        assertEquals("ran: helper", render("{{helper 1}}", helpers = nameHelpers()))
    }

    @Test
    fun `should include in ambiguous block calls`() {
        assertEquals("ran: helper", render("{{#helper}}{{/helper}}", helpers = nameHelpers()))
    }

    @Test
    fun `should include in simple block calls`() {
        assertEquals("missing: ./helper", render("{{#./helper}}{{/./helper}}", helpers = nameHelpers()))
    }

    @Test
    fun `should include in helper block calls`() {
        assertEquals("ran: helper", render("{{#helper 1}}{{/helper}}", helpers = nameHelpers()))
    }

    @Test
    fun `should include in known helper calls`() {
        assertEquals(
            "ran: helper",
            render(
                "{{helper}}",
                helpers = nameHelpers(),
                options = CompileOptions(knownHelpers = mapOf("helper" to true), knownHelpersOnly = true),
            ),
        )
    }

    @Test
    fun `should include full id`() {
        assertEquals(
            "missing: foo.helper",
            render("{{#foo.helper}}{{/foo.helper}}", mapOf("foo" to emptyMap<String, Any?>()), nameHelpers()),
        )
    }

    @Test
    fun `should include full id if a hash is passed`() {
        assertEquals(
            "helper missing: foo.helper",
            render("{{#foo.helper bar=baz}}{{/foo.helper}}", mapOf("foo" to emptyMap<String, Any?>()), nameHelpers()),
        )
    }

    @Test
    fun `helpers take precedence over same-named context properties`() {
        assertEquals(
            "GOODBYE cruel WORLD",
            render("{{goodbye}} {{cruel world}}", conflictInput, conflictHelpers),
        )
    }

    @Test
    fun `helpers take precedence over same-named context properties$`() {
        assertEquals(
            "GOODBYE cruel WORLD",
            render("{{#goodbye}} {{cruel world}}{{/goodbye}}", conflictInput, conflictHelpers),
        )
    }

    @Test
    fun `Scoped names take precedence over helpers`() {
        assertEquals(
            "goodbye cruel WORLD cruel GOODBYE",
            render("{{this.goodbye}} {{cruel world}} {{cruel this.goodbye}}", conflictInput, conflictHelpers),
        )
    }

    @Test
    fun `Scoped names take precedence over block helpers`() {
        assertEquals(
            "GOODBYE cruel WORLD goodbye",
            render("{{#goodbye}} {{cruel world}}{{/goodbye}} {{this.goodbye}}", conflictInput, conflictHelpers),
        )
    }

    @Test
    fun `should take presedence over context values`() {
        assertEquals(
            "1foo",
            render(
                "{{#goodbyes as |value|}}{{value}}{{/goodbyes}}{{value}}",
                mapOf("value" to "foo"),
                mapOf("goodbyes" to Helper { _, options ->
                    options.fn!!.apply(mapOf("value" to "bar"), BlockOptions(blockParams = listOf(1, 2)))
                }),
            ),
        )
    }

    @Test
    fun `should take presedence over helper values`() {
        assertEquals(
            "1foo",
            render(
                "{{#goodbyes as |value|}}{{value}}{{/goodbyes}}{{value}}",
                helpers = mapOf(
                    "value" to Helper { _, _ -> "foo" },
                    "goodbyes" to Helper { _, options ->
                        options.fn!!.apply(emptyMap<String, Any?>(), BlockOptions(blockParams = listOf(1, 2)))
                    },
                ),
            ),
        )
    }

    @Test
    fun `should not take presedence over pathed values`() {
        assertEquals(
            "barfoo",
            render(
                "{{#goodbyes as |value|}}{{./value}}{{/goodbyes}}{{value}}",
                mapOf("value" to "bar"),
                mapOf(
                    "value" to Helper { _, _ -> "foo" },
                    "goodbyes" to Helper { ctx, options ->
                        options.fn!!.apply(ctx, BlockOptions(blockParams = listOf(1, 2)))
                    },
                ),
            ),
        )
    }

    @Test
    fun `should take presednece over parent block params`() {
        var n = 1
        assertEquals(
            "13foo",
            render(
                "{{#goodbyes as |value|}}{{#goodbyes}}{{value}}{{#goodbyes as |value|}}{{value}}{{/goodbyes}}{{/goodbyes}}{{/goodbyes}}{{value}}",
                mapOf("value" to "foo"),
                mapOf("goodbyes" to Helper { _, options ->
                    val declared = (options.fn as? ProgramBlock)?.declaredBlockParams ?: 0
                    val params = if (declared == 1) listOf(n++, n++) else null
                    options.fn!!.apply(mapOf("value" to "bar"), BlockOptions(blockParams = params))
                }),
            ),
        )
    }

    @Test
    fun `should allow block params on chained helpers`() {
        assertEquals(
            "1foo",
            render(
                "{{#if bar}}{{else goodbyes as |value|}}{{value}}{{/if}}{{value}}",
                mapOf("value" to "foo"),
                mapOf("goodbyes" to Helper { _, options ->
                    options.fn!!.apply(mapOf("value" to "bar"), BlockOptions(blockParams = listOf(1, 2)))
                }),
            ),
        )
    }

    @Test
    fun `if helper - too few arguments`() {
        assertMessage("#if requires exactly one argument") { render("{{#if}}{{/if}}") }
    }

    @Test
    fun `if helper - too many arguments, string`() {
        assertMessage("#if requires exactly one argument") { render("{{#if test \"string\"}}{{/if}}") }
    }

    @Test
    fun `if helper - too many arguments, undefined`() {
        assertMessage("#if requires exactly one argument") { render("{{#if test undefined}}{{/if}}") }
    }

    @Test
    fun `if helper - too many arguments, null`() {
        assertMessage("#if requires exactly one argument") { render("{{#if test null}}{{/if}}") }
    }

    @Test
    fun `unless helper - too few arguments`() {
        assertMessage("#unless requires exactly one argument") { render("{{#unless}}{{/unless}}") }
    }

    @Test
    fun `unless helper - too many arguments`() {
        assertMessage("#unless requires exactly one argument") { render("{{#unless test null}}{{/unless}}") }
    }

    @Test
    fun `with helper - too few arguments`() {
        assertMessage("#with requires exactly one argument") { render("{{#with}}{{/with}}") }
    }

    @Test
    fun `with helper - too many arguments`() {
        assertMessage("#with requires exactly one argument") { render("{{#with test \"string\"}}{{/with}}") }
    }

    @Test
    fun `should be passed to custom helpers`() {
        assertEquals(
            "abc",
            render(
                "{{testHelper}}",
                mapOf("testProperty" to "abc"),
                mapOf("testHelper" to Helper { ctx, options -> options.lookupProperty(ctx, "testProperty") }),
            ),
        )
    }

    private fun num(value: Any?): String = if (value is Number) jsNumberToString(value.toDouble()) else "NaN"

    private fun boolText(value: Any?): String = if (value is Boolean) value.toString() else "NaB"
}

private val identity = mapOf("identity" to Helper { _, options -> options.fn!!.apply(null, null) })

private val linkTemplate = "{{#goodbyes}}{{#link ../prefix}}{{text}}{{/link}}{{/goodbyes}}"

private val linkInput = mapOf(
    "prefix" to "/root",
    "goodbyes" to listOf(mapOf("text" to "Goodbye", "url" to "goodbye")),
)

private val linkHelpers = mapOf(
    "link" to Helper { ctx, options ->
        val row = ctx as Map<*, *>
        "<a href=\"${options.params[0]}/${row["url"]}\">${options.fn!!.apply(ctx, null)}</a>"
    },
)

private val listHelper = mapOf("list" to Helper { ctx, options ->
    val people = options.params[0] as? List<*>
    if (people != null && people.isNotEmpty()) {
        buildString {
            append("<ul>")
            for (item in people) {
                append("<li>")
                append(options.fn!!.apply(item, null))
                append("</li>")
            }
            append("</ul>")
        }
    } else {
        "<p>${options.inverse!!.apply(ctx, null)}</p>"
    }
})

private val hashBlock = mapOf("goodbye" to Helper { ctx, options ->
    "GOODBYE ${options.hash["cruel"]} ${options.fn!!.apply(ctx, null)} ${numHash(options.hash["times"])} TIMES"
})

private fun numHash(value: Any?): String = if (value is Number) jsNumberToString(value.toDouble()) else "NaN"

private val conflictInput = mapOf("goodbye" to "goodbye", "world" to "world")

private val conflictHelpers = mapOf(
    "goodbye" to Helper { ctx, options ->
        val text = ((ctx as Map<*, *>)["goodbye"] as String).uppercase()
        val fn = options.fn
        if (fn != null) text + fn.apply(ctx, null) else text
    },
    "cruel" to Helper { _, options -> "cruel ${(options.params[0] as String).uppercase()}" },
)

private fun nameHelpers(): Map<String, Helper> = mapOf(
    "blockHelperMissing" to Helper { _, options -> "missing: ${options.name}" },
    "helperMissing" to Helper { _, options -> "helper missing: ${options.name}" },
    "helper" to Helper { _, options -> "ran: ${options.name}" },
)
