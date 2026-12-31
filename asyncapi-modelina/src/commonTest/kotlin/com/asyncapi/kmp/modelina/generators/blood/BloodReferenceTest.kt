package com.asyncapi.kmp.modelina.generators.blood

import com.asyncapi.kmp.modelina.testing.TestPaths
import com.asyncapi.kmp.modelina.testing.listFiles
import com.asyncapi.kmp.modelina.testing.parseAsyncApiFile
import com.asyncapi.kmp.modelina.testing.readJsonFile
import com.asyncapi.kmp.modelina.testing.readTextFileLf
import com.asyncapi.kmp.modelina.testing.toPlain
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Compares whole files with `resources/blood/reference`, a Blood package whose tests read and write JSON with these same
 * files (`testing/blood/reference.sh`).
 */
class BloodReferenceTest {
    private val resources = "${TestPaths.MODULE_DIR}/src/commonTest/resources/blood"
    private val oracle = "${TestPaths.ORACLE_DIR}/inputs"

    private fun assertReference(namespace: String, input: String, options: BloodOptions = BloodOptions()) = runTest {
        val document = if (input.endsWith(".yml")) parseAsyncApiFile(input) else readJsonFile(input).toPlain()
        val models = BloodGenerator(options).generateCompleteModelsResolvingRefs(document, BloodCompleteModelOptions(namespace))
            .filter { it.modelName.isNotEmpty() }
        val directory = "$resources/reference/$namespace"
        val expected = listFiles(directory).filter { it.endsWith(".blood") && !it.endsWith("_tests.blood") }
        assertEquals(expected.sorted(), models.map { BloodGenerator.fileName(it.modelName) }.sorted())
        for (model in models) {
            val file = BloodGenerator.fileName(model.modelName)
            assertEquals(readTextFileLf("$directory/$file"), model.result, "$namespace/$file")
        }
    }

    @Test fun order() = assertReference("order", "$oracle/jsonschema/order.json")
    @Test fun constrained() = assertReference("constrained", "$oracle/jsonschema/constrained.json")
    @Test fun described() = assertReference("described", "$oracle/jsonschema/described.json")
    @Test fun collisions() = assertReference("collisions", "$oracle/jsonschema/property-collisions.json")
    @Test fun consts() = assertReference("consts", "$oracle/jsonschema/falsy-consts.json")
    @Test fun `union with a discriminator`() = assertReference("pets", "$oracle/asyncapi/pets-polymorphism.yml")
    @Test fun `union without a discriminator`() = assertReference("oneof", "$oracle/asyncapi/oneof.yml")
    @Test fun `union with a constant key`() = assertReference("variants", "$resources/inputs/variants.json")
    @Test fun `unions of any types`() = assertReference("unions", "$resources/inputs/unions.json")
    @Test fun `discriminator that payloads do not declare`() = assertReference("tagged", "$resources/inputs/tagged.json")
    @Test fun recursive() = assertReference("recursive", "$resources/inputs/recursive.json")
    @Test fun `types and nullability`() = assertReference("fields", "$resources/inputs/fields.json")
    @Test fun `properties that accept any value`() = assertReference("anything", "$resources/inputs/anything.json")
    @Test fun `names that collide`() = assertReference("names", "$resources/inputs/names.json")

    @Test fun `names and texts that clash with the generated code`() = assertReference("hostile", "$resources/inputs/hostile.json")
    @Test fun `one payload in two unions`() = assertReference("shared", "$resources/inputs/shared.json")

    @Test fun `description off`() =
        assertReference("undescribed", "$oracle/jsonschema/described.json", BloodOptions(description = false))

    @Test fun denyUnknownFields() =
        assertReference("strict", "$resources/inputs/strict.json", BloodOptions(denyUnknownFields = true))

    @Test fun `constraints preset`() =
        assertReference("checked", "$oracle/jsonschema/constrained.json", BloodOptions(presets = listOf(bloodConstraintsPreset())))
}
