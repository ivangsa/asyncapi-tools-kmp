package com.asyncapi.kmp.modelina.generators.python

import com.asyncapi.kmp.modelina.render.PresetHook
import com.asyncapi.kmp.modelina.testing.MockLogger
import com.asyncapi.kmp.modelina.testing.SnapFile
import com.asyncapi.kmp.modelina.testing.assertMatchesSnapshot
import com.asyncapi.kmp.modelina.testing.parseJson
import com.asyncapi.kmp.modelina.testing.prettyFormat
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

// Port of test/generators/python/PythonGenerator.spec.ts. The complete-model options upstream passes to
// `generate` (`{ packageName }`) are ignored there; dropped.
class PythonGeneratorTest {
    private val snap = SnapFile.upstream("generators/python/__snapshots__/PythonGenerator.spec.ts.snap")
    private var generator = PythonGenerator()

    private fun assertSingleModel(key: String, doc: String) = runTest {
        val models = generator.generateResolvingRefs(parseJson(doc))
        assertEquals(1, models.size)
        assertMatchesSnapshot(snap, "PythonGenerator $key 1", models[0].result)
    }

    @Test
    fun `Enum should render 'enum' with mixed types (union type)`() = assertSingleModel(
        "Enum should render `enum` with mixed types (union type)",
        """{ "${'$'}id": "Things", "enum": ["Texas", 1, "1", false, { "test": "test" }] }""",
    )

    @Test
    fun `Enum should work custom preset for 'enum' type`() {
        generator = PythonGenerator(
            PythonOptions(presets = listOf(PythonPreset(enumPreset = PythonEnumPreset(self = { it.content })))),
        )
        assertSingleModel(
            "Enum should work custom preset for `enum` type",
            """{ "${'$'}id": "CustomEnum", "type": "string", "enum": ["Texas", "Alabama", "California"] }""",
        )
    }

    @Test
    fun `Enum should render enums with translated special characters`() = assertSingleModel(
        "Enum should render enums with translated special characters",
        """{ "${'$'}id": "States", "enum": ["test+", "${'$'}test", "test-", "test?!", "*test"] }""",
    )

    // QUIRK Q180 (fixed): upstream drops `del` (`reserved_del`), overwritten by `reservedDel` (also `reserved_del`);
    // ours renames `reservedDel` to `reserved_reserved_del`.
    @Test
    fun `Class should not render reserved keyword`() = runTest {
        val models = generator.generateResolvingRefs(
            parseJson(
                """{ "${'$'}id": "Address", "type": "object", "properties": { "del": { "type": "string" }, "reservedDel": { "type": "string" } }, "additionalProperties": false }""",
            ),
        )
        assertEquals(1, models.size)
        val upstream = snap["PythonGenerator Class should not render reserved keyword 1"]
        val fixed = upstream
            .replace(
                "      self._reserved_del: str = input['reserved_del']\n",
                "      self._reserved_del: str = input['reserved_del']\n" +
                    "    if 'reserved_reserved_del' in input:\n" +
                    "      self._reserved_reserved_del: str = input['reserved_reserved_del']\n",
            )
            .replace(
                "    self._reserved_del = reserved_del\n",
                "    self._reserved_del = reserved_del\n" +
                    "\n  @property\n  def reserved_reserved_del(self) -> str:\n    return self._reserved_reserved_del\n" +
                    "  @reserved_reserved_del.setter\n  def reserved_reserved_del(self, reserved_reserved_del: str):\n" +
                    "    self._reserved_reserved_del = reserved_reserved_del\n",
            )
        assertEquals(fixed, prettyFormat(models[0].result))
    }

    @Test
    fun `Class should render constant types`() = assertSingleModel(
        "Class should render constant types",
        """{ "${'$'}id": "Address", "type": "object", "properties": { "street_name": { "type": "string", "const": "someAddress" } }, "additionalProperties": false }""",
    )

    @Test
    fun `Class should handle self reference models`() = assertSingleModel(
        "Class should handle self reference models",
        """
        {
          "${'$'}id": "Address",
          "type": "object",
          "properties": {
            "self_model": { "${'$'}ref": "#" },
            "array_model": { "type": "array", "items": { "${'$'}ref": "#" } },
            "tuple_model": { "type": "array", "items": [{ "${'$'}ref": "#" }, { "type": "string" }], "additionalItems": false },
            "map_model": { "type": "object", "additionalProperties": { "${'$'}ref": "#" } },
            "union_model": { "oneOf": [{ "${'$'}ref": "#" }, { "type": "string" }] }
          },
          "additionalProperties": false
        }
        """,
    )

    @Test
    fun `Class should render 'class' type`() = assertSingleModel(
        "Class should render `class` type",
        """
        {
          "${'$'}id": "Address",
          "type": "object",
          "properties": {
            "street_name": { "type": "string" },
            "city": { "type": "string", "description": "City description" },
            "state": { "type": "string" },
            "house_number": { "type": "number" },
            "marriage": { "type": "boolean", "description": "Status if marriage live in given house" },
            "members": { "oneOf": [{ "type": "string" }, { "type": "number" }, { "type": "boolean" }] },
            "array_type": { "type": "array", "items": [{ "type": "string" }, { "type": "number" }] }
          },
          "patternProperties": { "^S(.?*)test&": { "type": "string" } },
          "required": ["street_name", "city", "state", "house_number", "array_type"]
        }
        """,
    )

    @Test
    fun `Class should work with custom preset for 'class' type`() {
        val annotate = { annotation: String -> PresetHook<com.asyncapi.kmp.modelina.render.PropertyPresetArgs<PythonClassRenderer>> { "$annotation\n${it.content}" } }
        generator = PythonGenerator(
            PythonOptions(
                presets = listOf(
                    PythonPreset(
                        classPreset = PythonClassPreset(property = annotate("test1"), getter = annotate("test2"), setter = annotate("test3")),
                    ),
                ),
            ),
        )
        assertSingleModel(
            "Class should work with custom preset for `class` type",
            """{ "${'$'}id": "CustomClass", "type": "object", "properties": { "property": { "type": "string" } } }""",
        )
    }

    @Test
    fun `Class should work with empty objects`() = assertSingleModel(
        "Class should work with empty objects",
        """{ "${'$'}id": "CustomClass", "type": "object", "additionalProperties": false }""",
    )

    @Test
    fun `renders dependencies merged with the future import first`() {
        val models = generator.generate(parseJson("""{ "${'$'}id": "Address", "type": "object", "properties": { "a": { "type": "array", "items": {} } } }"""))
        assertEquals(listOf("from __future__ import annotations", "from typing import Any, List, Dict"), models[0].dependencies)
    }

    @Test
    fun `complete models import the referenced models from the package`() {
        val models = generator.generateCompleteModels(
            parseJson("""{ "${'$'}id": "Root", "type": "object", "properties": { "child": { "type": "object", "properties": { "n": { "type": "number" } }, "additionalProperties": false } }, "additionalProperties": false }"""),
            PythonCompleteModelOptions(packageName = "pkg"),
        )
        assertEquals(listOf("Root", "Child"), models.map { it.modelName })
        assertEquals(
            "from __future__ import annotations\nfrom typing import Dict\nfrom pkg.child import Child\nclass Root: \n",
            models[0].result.substringBefore("  def"),
        )
    }

    @Test
    fun `does not render other root models`() {
        val logger = MockLogger()
        generator = PythonGenerator(PythonOptions(logger = logger))
        val models = generator.generate(parseJson("""{ "${'$'}id": "Name", "type": "string" }"""))
        assertEquals(listOf(""), models.map { it.result })
        logger.warnMock.assertCalledTimes(1)
    }

    @Test
    fun `numeric constants render as regular properties`() {
        // QUIRK Q101 (fixed): upstream renders `self._count: int = undefined` and still renders the setter
        val models = generator.generate(
            parseJson("""{ "${'$'}id": "C", "type": "object", "properties": { "count": { "type": "integer", "const": 1 } }, "required": ["count"], "additionalProperties": false }"""),
        )
        assertEquals(
            "class C: \n  def __init__(self, input: Dict):\n    self._count: int = input['count']\n\n" +
                "  @property\n  def count(self) -> int:\n    return self._count\n  @count.setter\n  def count(self, count: int):\n    self._count = count\n",
            models[0].result,
        )
    }
}
