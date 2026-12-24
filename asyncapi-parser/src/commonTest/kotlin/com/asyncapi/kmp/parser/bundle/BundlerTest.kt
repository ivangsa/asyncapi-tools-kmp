package com.asyncapi.kmp.parser.bundle

import com.asyncapi.kmp.parser.AsyncApiDiagnosticSeverity
import com.asyncapi.kmp.parser.AsyncApiDocument
import com.asyncapi.kmp.parser.AsyncApiParser
import com.asyncapi.kmp.parser.testing.TestFileLoader
import com.asyncapi.kmp.parser.testing.TestPaths
import com.asyncapi.kmp.parser.testing.assertJsonEquals
import com.asyncapi.kmp.parser.testing.assertValueEquals
import com.asyncapi.kmp.parser.testing.fileUri
import com.asyncapi.kmp.parser.testing.parseJson
import com.asyncapi.kmp.parser.testing.readTextFile
import io.zenwave360.jsonrefparser.RefParser
import io.zenwave360.jsonrefparser.io.InMemoryLoader
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.test.fail

/**
 * Upstream: packages/bundler/tests/lib/index.spec.ts
 */
class BundlerTest {
    private val fixtures get() = TestPaths.BUNDLER_FIXTURES

    @Test
    fun `should return bundled doc`() = runTest {
        val document = bundle(
            files = listOf("$fixtures/camera.yml", "$fixtures/audio.yml"),
            base = "$fixtures/base.yml",
        )
        assertTrue((document.effectiveSchema["asyncapi"] as? String)?.isNotEmpty() == true)
    }

    @Test
    fun `should not throw if value of $ref is not a string`() = runTest {
        val document = bundle(files = listOf("$fixtures/wrong-ref-not-string.yaml"), xOrigin = true)
        assertTrue(document.effectiveSchema.containsKey("asyncapi"))
    }

    @Test
    fun `should not throw if value of $ref is absent`() = runTest {
        val document = bundle(files = listOf("$fixtures/wrong-ref-absent.yaml"), xOrigin = true)
        assertTrue(document.effectiveSchema.containsKey("asyncapi"))
    }

    @Test
    fun `should throw if external $ref cannot be resolved`() = runTest {
        val document = bundle(
            files = listOf("wrong-external-ref.yaml"),
            base = "base.yml",
            baseDir = fixtures,
            xOrigin = true,
        )
        assertTrue(
            document.parserDiagnostics.any {
                it.code == BundlerErrorCode.REFERENCE_RESOLUTION_FAILED &&
                    it.severity == AsyncApiDiagnosticSeverity.ERROR
            },
        )
    }

    @Test
    fun `should be able to bundle base file`() = runTest {
        val document = bundle(
            files = listOf("$fixtures/base-option/lights.yaml", "$fixtures/base-option/camera.yaml"),
            base = "$fixtures/base-option/base.yaml",
            xOrigin = true,
        )
        assertTrue(document.effectiveSchema.containsKey("asyncapi"))
    }

    @Test
    fun `should be able to change the baseDir folder`() = runTest {
        val document = bundle(
            files = listOf("main.yaml"),
            baseDir = "$fixtures/specfiles",
        )
        assertTrue(document.effectiveSchema.containsKey("channels"))
        val channels = document.effectiveSchema["channels"] as Map<*, *>
        val user = channels["userSignedup"] as Map<*, *>
        val messages = user["messages"] as Map<*, *>
        val payload = (messages["userSignedUpMessage"] as Map<*, *>)["payload"] as Map<*, *>
        assertEquals("object", payload["type"])
        val operations = document.effectiveSchema["operations"] as Map<*, *>
        val channelRef = ((operations["UserSignedUp"] as Map<*, *>)["channel"] as Map<*, *>)["\$ref"]
        assertEquals("#/channels/userSignedup", channelRef)
    }

    @Test
    fun `should be able to bundle specification files in subdirectories and merge them into the base file`() = runTest {
        val document = bundle(
            files = listOf(
                "asyncapi/send/lightTurnOn/asyncapi.yaml",
                "asyncapi/send/lightTurnOff/asyncapi.yaml",
                "asyncapi/receive/lightingMeasured/asyncapi.yaml",
            ),
            base = "asyncapi/index.yaml",
            baseDir = "$fixtures/nested-dirs-mixed",
        )
        assertContainsObject(nestedDirsExpected(), document.effectiveSchema)
    }

    @Test
    fun `should be able to bundle v2 YAML, leaving x- properties intact and sorting root props according to AsyncAPI Spec`() = runTest {
        val document = bundle(files = listOf("$fixtures/gh-185.yaml"))
        assertContainsObject(gh185Expected(), document.effectiveSchema)
        assertEquals(
            listOf(
                "asyncapi",
                "x-company-attr-1",
                "x-company-attr-2",
                "id",
                "info",
                "tags",
                "defaultContentType",
                "servers",
                "channels",
            ),
            document.effectiveSchema.keys.toList(),
        )
    }

    @Test
    fun `isExternalReference() should return true on external reference`() {
        assertTrue(isExternalReference("./components/messages/UserSignedUp"))
    }

    @Test
    fun `isExternalReference() should return false on local reference`() {
        assertFalse(isExternalReference("#/components/messages/UserSignedUp"))
    }

    @Test
    fun `keeps local circular $refs`() = runTest {
        val document = AsyncApiParser.fromText(
            """
            asyncapi: 2.6.0
            info:
              title: t
              version: '1.0.0'
            channels: {}
            components:
              schemas:
                Node:
                  type: object
                  properties:
                    child:
                      ${'$'}ref: '#/components/schemas/Node'
            """.trimIndent(),
        ).bundle().getDocument()
        val node = ((document.effectiveSchema["components"] as Map<*, *>)["schemas"] as Map<*, *>)["Node"] as Map<*, *>
        val child = ((node["properties"] as Map<*, *>)["child"] as Map<*, *>)
        assertEquals("#/components/schemas/Node", child["\$ref"])
    }

    @Test
    fun `bundle before parse turns a main document load failure into a parser diagnostic`() = runTest {
        val document = AsyncApiParser("memory://nowhere/missing.yaml")
            .withLoaders(InMemoryLoader("memory://other/x.yaml", "a: 1"))
            .bundle()
            .getDocument()
        val diagnostic = document.parserDiagnostics.single()
        assertEquals("parser", diagnostic.code)
        assertEquals(AsyncApiDiagnosticSeverity.ERROR, diagnostic.severity)
    }

    @Test
    fun `reports a cycle through other files as circular, not as a resolution failure`() = runTest {
        val main = """
            asyncapi: 2.6.0
            info: {title: t, version: '1'}
            channels: {}
            components:
              schemas:
                A:
                  ${'$'}ref: 'b.yaml#/B'
        """.trimIndent()
        val other = """
            B:
              type: object
              properties:
                back:
                  ${'$'}ref: 'main.yaml#/components/schemas/A'
        """.trimIndent()
        val document = AsyncApiParser.fromText(main, "memory://cycle/main.yaml")
            .withLoaders(InMemoryLoader("memory://cycle/main.yaml", main), InMemoryLoader("memory://cycle/b.yaml", other))
            .bundle()
            .getDocument()
        val codes = document.parserDiagnostics.map { it.code }
        assertTrue(BundlerErrorCode.CIRCULAR_REFERENCE in codes, "codes: $codes")
        assertFalse(BundlerErrorCode.REFERENCE_RESOLUTION_FAILED in codes, "codes: $codes")
    }

    @Test
    fun `bundles oracle cli external-ref-v3 golden as a value including key order`() = runTest {
        val caseDir = "${TestPaths.REPO}/testing/oracle/cli/fixtures/bundle"
        val document = bundle(files = listOf("$caseDir/first-asyncapiv3.yaml"))
        val golden = parseJson(readTextFile("${TestPaths.CLI_ORACLE}/goldens/bundle/external-ref-v3.json")) as Map<*, *>
        val yaml = (golden["files"] as Map<*, *>)["bundled.yaml"] as String
        val expected = parseYaml(yaml)
        assertValueEquals(expected, document.effectiveSchema)
    }

    private suspend fun bundle(
        files: List<String>,
        base: String? = null,
        baseDir: String? = null,
        xOrigin: Boolean = false,
    ): AsyncApiDocument {
        val relative = baseDir != null
        val first = if (relative) files.first() else fileUri(files.first())
        val extras = files.drop(1).map { if (relative) it else fileUri(it) }
        return AsyncApiParser(first)
            .withLoaders(TestFileLoader)
            .bundle(
                BundleOptions(
                    files = extras,
                    base = base?.let { if (relative) it else fileUri(it) },
                    baseDir = baseDir?.let { fileUri(it) },
                    xOrigin = xOrigin,
                ),
            )
            .getDocument()
    }

    private suspend fun parseYaml(text: String): Any? {
        val parser = RefParser.fromText(text, "memory://golden")
        parser.parse()
        return parser.getParsedDocument().root
    }

    private fun nestedDirsExpected(): Map<String, Any?> = parseJson(NESTED_DIRS_JSON) as Map<String, Any?>

    private fun gh185Expected(): Map<String, Any?> = parseJson(GH185_JSON) as Map<String, Any?>

    private fun assertContainsObject(expected: Map<*, *>, actual: Any?, path: String = "") {
        val map = actual as? Map<*, *> ?: fail("$path: expected object, was $actual")
        expected.forEach { (k, v) ->
            if (!map.containsKey(k)) fail("$path: missing key $k")
            when (v) {
                is Map<*, *> -> assertContainsObject(v, map[k], "$path/$k")
                is List<*> -> {
                    val list = map[k] as? List<*> ?: fail("$path/$k: expected array")
                    assertEquals(v.size, list.size, "$path/$k: size")
                    v.forEachIndexed { i, item ->
                        if (item is Map<*, *>) assertContainsObject(item, list[i], "$path/$k/$i")
                        else assertJsonEquals(item, list[i], "$path/$k/$i")
                    }
                }
                else -> assertJsonEquals(v, map[k], "$path/$k")
            }
        }
    }

    private companion object {
        const val NESTED_DIRS_JSON = """
        {
          "asyncapi": "3.0.0",
          "info": {
            "title": "Streetlights MQTT API",
            "version": "1.0.0",
            "description": "The Smartylighting Streetlights API allows you to remotely manage the city lights.\n\n### Check out its awesome features:\n\n* Turn a specific streetlight on/off 🌃\n* Dim a specific streetlight 😎\n* Receive real-time information about environmental lighting conditions 📈\n",
            "license": {
              "name": "Apache 2.0",
              "url": "https://www.apache.org/licenses/LICENSE-2.0"
            }
          },
          "defaultContentType": "application/json",
          "servers": {
            "production": {
              "host": "test.mosquitto.org:{port}",
              "protocol": "mqtt",
              "description": "Test broker",
              "variables": {
                "port": {
                  "description": "Secure connection (TLS) is available through port 8883.",
                  "default": "1883",
                  "enum": ["1883", "8883"]
                }
              }
            }
          },
          "channels": {
            "lightTurnOn": {
              "address": "smartylighting/streetlights/1/0/action/{streetlightId}/turn/on",
              "messages": {
                "turnOn": {
                  "name": "turnOnOff",
                  "title": "Turn on/off",
                  "summary": "Command a particular streetlight to turn the lights on or off.",
                  "payload": {
                    "${'$'}schema": "https://json-schema.org/draft/2020-12/schema",
                    "type": "object",
                    "properties": {
                      "command": {
                        "type": "string",
                        "enum": ["on", "off"],
                        "description": "Whether to turn on or off the light."
                      },
                      "sentAt": {
                        "type": "string",
                        "format": "date-time",
                        "description": "Date and time when the message was sent."
                      }
                    }
                  }
                }
              }
            },
            "lightTurnOff": {
              "address": "smartylighting/streetlights/1/0/action/{streetlightId}/turn/off",
              "messages": {
                "turnOff": {
                  "name": "turnOnOff",
                  "title": "Turn on/off",
                  "summary": "Command a particular streetlight to turn the lights on or off.",
                  "payload": {
                    "${'$'}schema": "https://json-schema.org/draft/2020-12/schema",
                    "type": "object",
                    "properties": {
                      "command": {
                        "type": "string",
                        "enum": ["on", "off"],
                        "description": "Whether to turn on or off the light."
                      },
                      "sentAt": {
                        "type": "string",
                        "format": "date-time",
                        "description": "Date and time when the message was sent."
                      }
                    }
                  }
                }
              }
            },
            "lightingMeasured": {
              "address": "smartylighting/streetlights/1/0/event/{streetlightId}/lighting/measured",
              "messages": {
                "lightMeasured": {
                  "name": "lightMeasured",
                  "title": "Light measured",
                  "summary": "Inform about environmental lighting conditions of a particular streetlight.",
                  "contentType": "application/json",
                  "payload": {
                    "${'$'}schema": "https://json-schema.org/draft/2020-12/schema",
                    "type": "object",
                    "properties": {
                      "lumens": {
                        "type": "integer",
                        "minimum": 0,
                        "description": "Light intensity measured in lumens."
                      },
                      "sentAt": {
                        "type": "string",
                        "format": "date-time",
                        "description": "Date and time when the message was sent."
                      }
                    }
                  }
                }
              },
              "description": "The topic on which measured values may be produced and consumed.",
              "parameters": {
                "streetlightId": {
                  "description": "The ID of the streetlight."
                }
              }
            }
          },
          "operations": {
            "turnOn": {
              "action": "send",
              "channel": { "${'$'}ref": "#/channels/lightTurnOn" },
              "messages": [{ "${'$'}ref": "#/channels/lightTurnOn/messages/turnOn" }]
            },
            "turnOff": {
              "action": "send",
              "channel": { "${'$'}ref": "#/channels/lightTurnOff" },
              "messages": [{ "${'$'}ref": "#/channels/lightTurnOff/messages/turnOff" }]
            },
            "receiveLightMeasurement": {
              "action": "receive",
              "channel": { "${'$'}ref": "#/channels/lightingMeasured" },
              "summary": "Inform about environmental lighting conditions of a particular streetlight.",
              "messages": [{ "${'$'}ref": "#/channels/lightingMeasured/messages/lightMeasured" }]
            }
          },
          "components": {
            "messages": {
              "turnOnOff": {
                "name": "turnOnOff",
                "title": "Turn on/off",
                "summary": "Command a particular streetlight to turn the lights on or off.",
                "payload": {
                  "${'$'}schema": "https://json-schema.org/draft/2020-12/schema",
                  "type": "object",
                  "properties": {
                    "command": {
                      "type": "string",
                      "enum": ["on", "off"],
                      "description": "Whether to turn on or off the light."
                    },
                    "sentAt": {
                      "type": "string",
                      "format": "date-time",
                      "description": "Date and time when the message was sent."
                    }
                  }
                }
              },
              "lightMeasured": {
                "name": "lightMeasured",
                "title": "Light measured",
                "summary": "Inform about environmental lighting conditions of a particular streetlight.",
                "contentType": "application/json",
                "payload": {
                  "${'$'}schema": "https://json-schema.org/draft/2020-12/schema",
                  "type": "object",
                  "properties": {
                    "lumens": {
                      "type": "integer",
                      "minimum": 0,
                      "description": "Light intensity measured in lumens."
                    },
                    "sentAt": {
                      "type": "string",
                      "format": "date-time",
                      "description": "Date and time when the message was sent."
                    }
                  }
                }
              }
            }
          }
        }
        """

        const val GH185_JSON = """
        {
          "asyncapi": "2.0.0",
          "x-company-attr-1": "attr-value-1",
          "x-company-attr-2": "attr-value-2",
          "id": "urn:rpc:example:server",
          "defaultContentType": "application/json",
          "info": {
            "title": "RPC Server Example",
            "description": "This example demonstrates how to define an RPC server.",
            "version": "1.0.0",
            "x-company-version": "1.2.3"
          },
          "tags": [{ "name": "my-tag", "description": "tag description" }],
          "servers": {
            "production": { "url": "rabbitmq.example.org", "protocol": "amqp" }
          },
          "channels": {
            "{queue}": {
              "parameters": {
                "queue": {
                  "schema": { "type": "string", "pattern": "^amq\\\\.gen\\\\-.+$" }
                }
              },
              "bindings": {
                "amqp": { "is": "queue", "queue": { "exclusive": true } }
              },
              "subscribe": {
                "operationId": "sendSumResult",
                "bindings": { "amqp": { "ack": true } },
                "message": {
                  "correlationId": { "location": "${'$'}message.header#/correlation_id" },
                  "payload": {
                    "type": "object",
                    "properties": {
                      "result": { "type": "number", "examples": [7] }
                    }
                  }
                }
              }
            }
          }
        }
        """
    }
}
