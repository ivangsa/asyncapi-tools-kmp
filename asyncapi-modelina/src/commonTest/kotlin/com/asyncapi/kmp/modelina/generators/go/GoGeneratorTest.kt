package com.asyncapi.kmp.modelina.generators.go

import com.asyncapi.kmp.modelina.render.PresetHook
import com.asyncapi.kmp.modelina.testing.MockLogger
import com.asyncapi.kmp.modelina.testing.SnapFile
import com.asyncapi.kmp.modelina.testing.assertMatchesSnapshot
import com.asyncapi.kmp.modelina.testing.parseAsyncApi
import com.asyncapi.kmp.modelina.testing.parseJson
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

// Port of test/generators/go/GoGenerator.spec.ts.
// `oneOf/discriminator` inputs are AsyncAPI 2.x (D3: 3.x only): ported as the equivalent 3.0 documents, same
// snapshots.
class GoGeneratorTest {
    private val snap = SnapFile.upstream("generators/go/__snapshots__/GoGenerator.spec.ts.snap")
    private var generator = GoGenerator()

    private fun key(name: String, n: Int = 1) = "GoGenerator $name $n"

    private val addressProperties = """
        "street_name": { "type": "string" },
        "city": { "type": "string", "description": "City description" },
        "state": { "type": "string" },
        "house_number": { "type": "number" },
        "marriage": { "type": "boolean", "description": "Status if marriage live in given house" },
        "members": { "oneOf": [{ "type": "string" }, { "type": "number" }, { "type": "boolean" }] },
        "tuple_type": { "type": "array", "items": [{ "type": "string" }, { "type": "number" }] },
        "array_type": { "type": "array", "items": { "type": "string" } }
    """

    private fun addressDoc(extraProperties: String = "") = """
        {
          "${'$'}id": "_address",
          "type": "object",
          "properties": { $addressProperties $extraProperties },
          "required": ["street_name", "city", "state", "house_number", "array_type"],
          "additionalProperties": { "type": "string" },
          "patternProperties": { "^S(.?*)test&": { "type": "string" } }
        }
    """

    private val completeDoc = """
        {
          "${'$'}id": "Address",
          "type": "object",
          "properties": {
            "street_name": STREET,
            "city": { "type": "string", "description": "City description" },
            "state": { "type": "string" },
            "house_number": { "type": "number" },
            "marriage": { "type": "boolean", "description": "Status if marriage live in given house" },
            "members": { "oneOf": [{ "type": "string" }, { "type": "number" }, { "type": "boolean" }] },
            "array_type": { "type": "array", "items": [{ "type": "string" }, { "type": "number" }] },
            "other_model": { "type": "object", "${'$'}id": "OtherModel", "properties": { "street_name": { "type": "string" } } }
          },
          "patternProperties": { "^S(.?*)test&": { "type": "string" } },
          "required": ["street_name", "city", "state", "house_number", "array_type"]
        }
    """

    @Test
    fun `should render 'struct' type`() {
        val models = generator.generate(parseJson(addressDoc()))
        assertEquals(4, models.size)
        models.forEachIndexed { i, model -> assertMatchesSnapshot(snap, key("should render `struct` type", i + 1), model.result) }
    }

    @Test
    fun `should render 'required' for required properties`() = runTest {
        val doc = """
            {
              "asyncapi": "3.0.0",
              "info": { "title": "example", "version": "0.0.1" },
              "channels": {
                "root": {
                  "address": "/",
                  "messages": {
                    "exampleRequest": {
                      "summary": "example operation",
                      "payload": {
                        "title": "exampleStruct",
                        "type": "object",
                        "required": ["msgUid"],
                        "additionalProperties": false,
                        "properties": { "id": { "type": "integer" }, "msgUid": { "type": "string" }, "evtName": { "type": "string" } }
                      }
                    }
                  }
                }
              },
              "operations": {
                "exampleOperation": {
                  "title": "This is an example operation",
                  "summary": "To do something",
                  "channel": { "${'$'}ref": "#/channels/root" },
                  "action": "send",
                  "messages": [{ "${'$'}ref": "#/channels/root/messages/exampleRequest" }]
                }
              }
            }
        """
        val generatorWithTags = GoGenerator(GoOptions(presets = listOf(goCommonPreset(GoCommonPresetOptions(addJsonTag = true)))))
        val models = generatorWithTags.generate(parseAsyncApi(doc))
        assertEquals(1, models.size)
        assertMatchesSnapshot(snap, key("should render `required` for required properties"), models[0].result)
    }

    @Test
    fun `should render 'union' type for primitives`() {
        val doc = addressDoc(
            """,
            "location": {
              "type": "object",
              "additionalProperties": {
                "oneOf": [
                  { "type": "object", "properties": { "ref": { "type": "string" } } },
                  { "type": "object", "properties": { "Id": { "type": "string" } } }
                ]
              }
            }""",
        )
        val models = generator.generate(parseJson(doc))
        assertEquals(7, models.size)
        assertMatchesSnapshot(snap, key("should render `union` type for primitives"), models.joinToString("\n") { it.result })
    }

    @Test
    fun `oneOf discriminator should render interfaces for objects with discriminator`() = runTest {
        val doc = """
            {
              "asyncapi": "3.0.0",
              "info": { "title": "Vehicle example", "version": "1.0.0" },
              "channels": {},
              "components": {
                "messages": {
                  "Cargo": {
                    "payload": { "title": "Cargo", "type": "object", "properties": { "vehicle": { "${'$'}ref": "#/components/schemas/Vehicle" } } }
                  }
                },
                "schemas": {
                  "Vehicle": {
                    "title": "Vehicle",
                    "type": "object",
                    "discriminator": "vehicleType",
                    "properties": {
                      "vehicleType": { "title": "VehicleType", "type": "string" },
                      "registrationPlate": { "title": "RegistrationPlate", "type": "string" }
                    },
                    "required": ["vehicleType", "registrationPlate"],
                    "oneOf": [{ "${'$'}ref": "#/components/schemas/Car" }, { "${'$'}ref": "#/components/schemas/Truck" }]
                  },
                  "Car": { "type": "object", "properties": { "vehicleType": { "const": "Car" } } },
                  "Truck": { "type": "object", "properties": { "vehicleType": { "const": "Truck" } } }
                }
              }
            }
        """
        val models = generator.generate(parseAsyncApi(doc))
        assertMatchesSnapshot(
            snap,
            key("oneOf/discriminator should render interfaces for objects with discriminator"),
            models.map { it.result },
        )
    }

    @Test
    fun `oneOf discriminator handle setting title with const`() = runTest {
        val doc = """
            {
              "asyncapi": "3.0.0",
              "info": { "title": "CloudEvent example", "version": "1.0.0" },
              "channels": {
                "pet": {
                  "messages": {
                    "Dog": { "${'$'}ref": "#/components/messages/Dog" },
                    "Cat": { "${'$'}ref": "#/components/messages/Cat" }
                  }
                }
              },
              "operations": {
                "pet": {
                  "action": "receive",
                  "channel": { "${'$'}ref": "#/channels/pet" },
                  "messages": [{ "${'$'}ref": "#/channels/pet/messages/Dog" }, { "${'$'}ref": "#/channels/pet/messages/Cat" }]
                }
              },
              "components": {
                "messages": {
                  "Dog": { "payload": { "title": "Dog", "allOf": [{ "${'$'}ref": "#/components/schemas/CloudEvent" }, { "${'$'}ref": "#/components/schemas/Dog" }] } },
                  "Cat": { "payload": { "title": "Cat", "allOf": [{ "${'$'}ref": "#/components/schemas/CloudEvent" }, { "${'$'}ref": "#/components/schemas/Cat" }] } }
                },
                "schemas": {
                  "CloudEvent": {
                    "title": "CloudEvent",
                    "type": "object",
                    "discriminator": "type",
                    "properties": { "type": { "type": "string" } },
                    "required": ["type"]
                  },
                  "Dog": { "type": "object", "properties": { "type": { "title": "DogType", "const": "Dog" } } },
                  "Cat": { "type": "object", "properties": { "type": { "title": "CatType", "const": "Cat" } } }
                }
              }
            }
        """
        val models = generator.generate(parseAsyncApi(doc))
        assertMatchesSnapshot(snap, key("oneOf/discriminator handle setting title with const"), models.map { it.result })
    }

    @Test
    fun `should work custom preset for 'struct' type`() {
        generator = GoGenerator(
            GoOptions(
                presets = listOf(
                    GoPreset(
                        struct = GoStructPreset(
                            field = PresetHook { "field ${it.field.propertyName}" },
                            additionalContent = PresetHook { "additionalContent" },
                        ),
                    ),
                ),
            ),
        )
        val doc = """
            { "${'$'}id": "CustomStruct", "type": "object", "properties": { "property": { "type": "string" } },
              "additionalProperties": { "type": "string" } }
        """
        val models = generator.generate(parseJson(doc))
        assertEquals(1, models.size)
        assertMatchesSnapshot(snap, key("should work custom preset for `struct` type"), models[0].result)
    }

    @Test
    fun `should render 'enum' with mixed types`() {
        val models = generator.generate(parseJson("""{ "${'$'}id": "Things", "enum": ["Texas", 1, "1", false, { "test": "test" }] }"""))
        assertEquals(1, models.size)
        assertMatchesSnapshot(snap, key("should render `enum` with mixed types"), models[0].result)
    }

    @Test
    fun `should work custom preset for 'enum' type`() {
        generator = GoGenerator(
            GoOptions(
                presets = listOf(
                    GoPreset(
                        enum = GoEnumPreset(
                            item = PresetHook { "test ${it.index}" },
                            additionalContent = PresetHook { "additionalContent" },
                        ),
                    ),
                ),
            ),
        )
        val models = generator.generate(parseJson("""{ "${'$'}id": "CustomEnum", "type": "string", "enum": ["Texas", "Alabama", "California"] }"""))
        assertEquals(1, models.size)
        assertMatchesSnapshot(snap, key("should work custom preset for `enum` type"), models[0].result)
    }

    @Test
    fun `generateCompleteModels() should render models`() {
        val doc = completeDoc.replace("STREET", """[{ "type": "string" }, { "type": "null" }]""")
        val models = generator.generateCompleteModels(parseJson(doc), GoCompleteModelOptions(packageName = "some_package"))
        assertEquals(5, models.size)
        models.forEachIndexed { i, model ->
            assertMatchesSnapshot(snap, key("generateCompleteModels() should render models", i + 1), model.result)
        }
    }

    @Test
    fun `generateCompleteModels() should render dependencies`() {
        generator = GoGenerator(
            GoOptions(
                presets = listOf(
                    GoPreset(
                        struct = GoStructPreset(
                            self = PresetHook { args ->
                                args.renderer.dependencyManager.addDependency("time")
                                args.content
                            },
                        ),
                    ),
                ),
            ),
        )
        val doc = completeDoc.replace("STREET", """{ "type": "string" }""")
        val models = generator.generateCompleteModels(parseJson(doc), GoCompleteModelOptions(packageName = "some_package"))
        assertEquals(5, models.size)
        models.forEachIndexed { i, model ->
            assertMatchesSnapshot(snap, key("generateCompleteModels() should render dependencies", i + 1), model.result)
        }
    }

    @Test
    fun `generateCompleteModels() renders several imports`() {
        generator = GoGenerator(
            GoOptions(
                presets = listOf(
                    GoPreset(
                        struct = GoStructPreset(
                            self = PresetHook { args ->
                                args.renderer.dependencyManager.addDependency("time")
                                args.renderer.dependencyManager.addDependency("encoding/json")
                                args.content
                            },
                        ),
                    ),
                ),
            ),
        )
        val models = generator.generateCompleteModels(
            parseJson("""{ "${'$'}id": "A", "type": "object", "additionalProperties": false, "properties": { "b": { "type": "string" } } }"""),
        )
        assertEquals(
            "\npackage AsyncapiModels\nimport (  \n  \"time\"\n\"encoding/json\"\n)\ntype A struct {\n  B string\n}",
            models[0].result,
        )
    }

    @Test
    fun `renders other root models as empty output with a warning`() {
        val logger = MockLogger()
        generator = GoGenerator(GoOptions(logger = logger))
        val models = generator.generate(parseJson("""{ "${'$'}id": "Str", "type": "string" }"""))
        assertEquals(listOf("" to ""), models.map { it.modelName to it.result })
        logger.warnMock.assertCalledWith("Go generator, cannot generate this type of model, Str")
    }
}
