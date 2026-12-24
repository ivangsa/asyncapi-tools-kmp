package com.asyncapi.kmp.generator.sampler

import com.asyncapi.kmp.generator.testing.TestPaths
import com.asyncapi.kmp.generator.testing.listFiles
import com.asyncapi.kmp.generator.testing.parseAsyncApiFile
import com.asyncapi.kmp.generator.testing.parseJson
import com.asyncapi.kmp.generator.testing.readTextFileLf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * openapi-sampler 1.3.1 goldens (`testing/oracle/sampler/goldens`, D39): every schema of the D11 corpus documents sampled
 * by upstream. Compared as values with key order; no exceptions.
 */
class SamplerGoldensTest {
    private val goldens = "${TestPaths.REPO}/testing/oracle/sampler/goldens"

    @Test
    fun `sampleOf matches every openapi-sampler golden`() = runTest {
        val files = listFiles(goldens).filter { it.endsWith(".json") }
        assertTrue(files.size >= 24, "goldens: $files")
        var samples = 0
        for (file in files) {
            val golden = parseJson(readTextFileLf("$goldens/$file")) as Map<*, *>
            val document = parseAsyncApiFile("${TestPaths.REPO}/testing/oracle/${golden["document"]}")
            for (entry in golden["samples"] as List<*>) {
                entry as Map<*, *>
                val pointer = entry["pointer"] as String
                val options = entry["options"] as Map<*, *>
                val schema = jsonPointer(document, pointer)
                val actual = OpenApiSampler.sample(
                    schema,
                    SamplerOptions(
                        skipNonRequired = options["skipNonRequired"] == true,
                        skipReadOnly = options["skipReadOnly"] == true,
                        skipWriteOnly = options["skipWriteOnly"] == true,
                    ),
                    document,
                )
                assertSameValue(entry["sample"], actual, path = "$file $pointer $options", ordered = true)
                samples++
            }
        }
        assertTrue(samples > 400, "samples: $samples")
    }

    private fun jsonPointer(root: Any?, pointer: String): Any? {
        var current = root
        for (raw in pointer.removePrefix("/").split('/')) {
            val key = raw.replace("~1", "/").replace("~0", "~")
            current = (current as Map<*, *>).also { check(key in it) { "no $key in $pointer" } }[key]
        }
        return current
    }
}
