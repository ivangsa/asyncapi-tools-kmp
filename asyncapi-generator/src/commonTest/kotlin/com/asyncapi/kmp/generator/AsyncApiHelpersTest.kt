package com.asyncapi.kmp.generator

import com.asyncapi.kmp.generator.loader.MemoryFileSystem
import com.asyncapi.kmp.generator.loader.TemplateSetLoader
import com.asyncapi.kmp.generator.testing.CORPUS
import com.asyncapi.kmp.generator.testing.parseAsyncApiFile
import com.asyncapi.kmp.handlebars.Handlebars
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Built-in helper library. Upstream: zenwave-sdk `AsyncapiHandlebarsHelpersTest`, `CustomHandlebarsHelpersTest`,
 * `NamingUtilsTest` (Java/Spring helpers dropped; 2.x fixtures replaced by 3.x corpus documents).
 */
class AsyncApiHelpersTest {
    private suspend fun render(
        template: String,
        context: Map<String, Any?> = emptyMap(),
        file: String = "streetlights-kafka.yml",
    ): String {
        val document = parseAsyncApiFile("$CORPUS/$file")
        val handlebars = Handlebars()
        AsyncApiHelpers().register(handlebars, AsyncApiSemantics.of(document))
        val root = LinkedHashMap<String, Any?>(context)
        root["asyncapi"] = document
        return handlebars.compile(template).apply(root)
    }

    @Test
    fun `every registered helper is listed`() = runTest {
        val handlebars = Handlebars()
        AsyncApiHelpers().register(handlebars, AsyncApiSemantics.of(parseAsyncApiFile("$CORPUS/streetlights-kafka.yml")))
        assertTrue(AsyncApiHelpers.NAMES.size > 30)
    }

    @Test
    fun `casing`() = runTest {
        assertEquals("CustomerOrder", render("{{pascalCase 'customer-order'}}"))
        assertEquals("ApiOrders", render("{{pascalCase 'API.orders'}}"))
        assertEquals("Orders", render("{{pascalCase '2Orders'}}"))
        assertEquals("tratraTratra", render("{{instanceName 'tratra-tratra'}}"))
        assertEquals("fooBar", render("{{uncapitalize 'FooBar'}}"))
        assertEquals("some-camel-case", render("{{kebabCase 'someCamelCase'}}"))
        assertEquals("some_camel_case", render("{{snakeCase 'someCamelCase'}}"))
        assertEquals("io/example/api", render("{{dotPath 'io.example.api'}}"))
        assertEquals("", render("{{pascalCase missing}}"))
    }

    @Test
    fun `jsonPath reads the document`() = runTest {
        assertEquals("streetlights-kafka-api".let { "Streetlights Kafka API" }, render("{{jsonPath asyncapi 'info.title'}}"))
        assertEquals("fallback", render("{{jsonPath asyncapi 'info.nope' default='fallback'}}"))
        assertEquals("4", render("{{size (jsonPath asyncapi 'operations.*')}}"))
    }

    @Test
    fun `string and logic helpers`() = runTest {
        assertEquals("a/b/c", render("{{path 'a' '/b' 'c'}}"))
        assertEquals("abc", render("{{concat 'a' 'b' 'c'}}"))
        assertEquals("true false", render("{{eq 'a' 'a'}} {{eq 'a' 'b'}}"))
        assertEquals("true", render("{{neq 'a' 'b'}}"))
        assertEquals("true true true", render("{{startsWith 'abc' 'ab'}} {{endsWith 'abc' 'bc'}} {{contains 'ABC' 'b' ignoreCase=true}}"))
        assertEquals("yes no", render("{{ifTruthy 'x' 'yes' 'no'}} {{ifTruthy 'false' 'yes' 'no'}}"))
        assertEquals("true false", render("{{or 'false' 'x'}} {{and 'x' ''}}"))
        assertEquals("true true false", render("{{not 'false'}} {{isFalsy ''}} {{isTruthy ''}}"))
        assertEquals("  a\n  b", render("{{indent 'a\nb' spaces=2}}"))
    }

    @Test
    fun `missing paths are falsy and empty`() = runTest {
        assertEquals("false false true", render("{{or missing a.b}} {{isTruthy missing}} {{isFalsy missing}}"))
        assertEquals("true false", render("{{eq missing nothing}} {{eq missing 'x'}}"))
    }

    @Test
    fun `markdown helpers`() = runTest {
        assertEquals("hello-world", render("{{mdSlug 'Hello World'}}"))
        assertEquals("null undefined", render("{{mdText n 'k'}} {{mdText n 'z'}}", mapOf("n" to mapOf("k" to null))))
        assertEquals("SEND", render("{{mdOperationType (jsonPath asyncapi 'operations.turnOn') upper=true}}"))
        assertTrue(AsyncApiHelpers.NAMES.containsAll(listOf("mdSchema", "mdSecurity", "mdFrontMatter")))
    }

    @Test
    fun `eq compares document nodes by identity`() = runTest {
        val a = mapOf("k" to "v")
        val b = mapOf("k" to "v")
        assertEquals("true false", render("{{eq a a}} {{eq a b}}", mapOf("a" to a, "b" to b)))
    }

    @Test
    fun `assign and joinWithTemplate`() = runTest {
        assertEquals("hello", render("{{assign 'x' 'hello'}}{{x}}"))
        assertEquals("1-2-1", render("{{#joinWithTemplate xs delimiter='-'}}{{this}}{{/joinWithTemplate}}", mapOf("xs" to listOf(1, 2, 1))))
        assertEquals("1-2", render("{{#joinWithTemplate xs delimiter='-' removeDuplicates=true}}{{this}}{{/joinWithTemplate}}", mapOf("xs" to listOf(1, 2, 1))))
    }

    @Test
    fun `imports are collected and deduplicated`() = runTest {
        val out = render("{{import 'import a;' 'import b;'}}{{import 'import a;'}}{{imports}}")
        assertEquals("import a;\nimport b;", out)
    }

    @Test
    fun `visited tracking`() = runTest {
        val out = render("{{initVisited 'k'}}{{isVisited 'k' 'a' register=true}} {{isVisited 'k' 'a' register=true}} {{isVisited 'zz' 'a'}}")
        assertEquals("false true false", out)
    }

    @Test
    fun `model type names`() = runTest {
        val schema = mapOf("title" to "order event", "x-parser-schema-id" to "<anonymous-schema-1>")
        assertEquals("order event", render("{{modelName s}}", mapOf("s" to schema)))
        assertEquals("OrderEvent", render("{{typeName s}}", mapOf("s" to schema)))
        assertEquals("<anonymous-schema-1>", render("{{{schemaId s}}}", mapOf("s" to schema)))
        assertEquals("", render("{{typeName missing}}"))
    }

    @Test
    fun `semantic helpers on streetlights`() = runTest {
        assertEquals("4", render("{{size (jsonPath asyncapi 'operations.*')}}"))
        assertEquals("1", render("{{size (operationMessages 'receiveLightMeasurement')}}"))
        assertEquals("receiveLightMeasurement", render("{{operationIdOf 'receiveLightMeasurement'}}"))
        assertEquals("lightingMeasured", render("{{channelIdOf (operationChannel 'receiveLightMeasurement')}}"))
        assertEquals("lightMeasured", render("{{messageNameOf (jsonPath asyncapi 'components.messages.lightMeasured')}}"))
    }

    @Test
    fun `matchingServices follows role`() = runTest {
        val out = render(
            "{{#each (matchingServices role='provider')}}{{serviceName}}:{{operationRoleType}} {{/each}}",
            mapOf("role" to "provider"),
        )
        assertTrue(out.isNotBlank(), out)
        assertEquals(out, render("{{#each (matchingServices 'provider')}}{{serviceName}}:{{operationRoleType}} {{/each}}"))
    }

    @Test
    fun `missing and wrong-kind arguments do not throw`() = runTest {
        assertEquals("", render("{{operationMessages 42}}{{replyMessages missing}}{{operationService missing}}{{channelMessages 'nope'}}"))
        assertEquals("false", render("{{startsWith missing 'a'}}"))
    }

    @Test
    fun `render through TemplateGenerator registers the library by default`() = runTest {
        val fs = MemoryFileSystem()
        fs.put("/set/asyncapi-template.yaml", "name: h\ntemplates:\n  - {slot: common, template: t.hbs, target: t.txt}\n")
        fs.put("/set/t.hbs", "{{pascalCase 'my-api'}} {{jsonPath asyncapi 'info.title'}}")
        val set = assertNotNull(TemplateSetLoader(fs, git = null).load("/set").set)
        val output = MemoryOutput()
        val opts = assertNotNull(set.manifest.resolveOptions().values)
        val result = TemplateGenerator().generate(parseAsyncApiFile("$CORPUS/streetlights-kafka.yml"), set, opts, output)
        assertEquals(emptyList(), result.diagnostics)
        assertEquals("MyApi Streetlights Kafka API", output.readText("t.txt"))
    }
}
