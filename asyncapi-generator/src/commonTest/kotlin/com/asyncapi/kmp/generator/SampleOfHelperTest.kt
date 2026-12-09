package com.asyncapi.kmp.generator

import com.asyncapi.kmp.generator.testing.CORPUS
import com.asyncapi.kmp.generator.testing.parseAsyncApiFile
import com.asyncapi.kmp.handlebars.Handlebars
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** `sampleOf` helper (D39). Sampler behavior: `sampler/OpenApiSamplerTest`, goldens: `sampler/SamplerGoldensTest`. */
class SampleOfHelperTest {
    private suspend fun render(template: String, context: Map<String, Any?>): String {
        val document = parseAsyncApiFile("$CORPUS/streetlights-kafka.yml")
        val handlebars = Handlebars()
        AsyncApiHelpers().register(handlebars, AsyncApiSemantics.of(document))
        return handlebars.compile(template).apply(LinkedHashMap(context) + ("asyncapi" to document))
    }

    @Test
    fun `sampleOf is a built-in helper`() {
        assertTrue("sampleOf" in AsyncApiHelpers.NAMES)
    }

    @Test
    fun `sampleOf returns the sample of a schema`() = runTest {
        val schema = mapOf("type" to "object", "properties" to mapOf("a" to mapOf("type" to "string"), "b" to mapOf("type" to "integer")))
        assertEquals("string,0", render("{{#with (sampleOf schema)}}{{a}},{{b}}{{/with}}", mapOf("schema" to schema)))
        assertEquals("string", render("{{#with (sampleOf schema skipNonRequired=true)}}{{a}}{{/with}}", mapOf("schema" to schema + ("required" to listOf("a")))))
    }

    @Test
    fun `sampleOf samples the payload of a message`() = runTest {
        val out = render("{{#with (sampleOf (jsonPath asyncapi 'components.messages.lightMeasured'))}}{{sentAt}}{{/with}}", emptyMap())
        assertEquals("2019-08-24T14:15:22Z", out)
    }

    @Test
    fun `sampleOf of nothing is empty`() = runTest {
        assertEquals("", render("{{sampleOf missing}}", emptyMap()))
        assertEquals("", render("{{sampleOf 'text'}}", emptyMap()))
    }
}
