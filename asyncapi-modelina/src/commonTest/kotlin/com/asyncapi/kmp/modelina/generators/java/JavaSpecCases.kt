package com.asyncapi.kmp.modelina.generators.java

import com.asyncapi.kmp.modelina.metamodel.OutputModel
import com.asyncapi.kmp.modelina.testing.SnapFile
import com.asyncapi.kmp.modelina.testing.TestPaths
import com.asyncapi.kmp.modelina.testing.assertMatchesSnapshot
import com.asyncapi.kmp.modelina.testing.parseAsyncApi
import com.asyncapi.kmp.modelina.testing.readJsonFile
import com.asyncapi.kmp.modelina.testing.toPlain
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject

// Inputs of the upstream Java specs live in `testing/oracle/cases/java/spec-*.json` (also goldens); AsyncAPI 2.x documents were
// converted to 3.0.0 (D3), with output identical to the upstream 2.x snapshots.

/** Upstream spec preset list `[COMMON, JACKSON, DESCRIPTION, CONSTRAINTS]`. */
internal fun allJavaPresets(): List<JavaPreset> =
    listOf(javaCommonPreset(), javaJacksonPreset(), javaDescriptionPreset(), javaConstraintsPreset())

/** The `input` of `testing/oracle/cases/java/<case>.json`; AsyncAPI documents through the KMP parser. */
internal suspend fun specInput(case: String): Any? {
    val input = readJsonFile("${TestPaths.ORACLE_DIR}/cases/java/$case.json").jsonObject["input"] as JsonObject
    return if (input.containsKey("asyncapi")) parseAsyncApi(input.toString()) else input.toPlain()
}

internal suspend fun generateSpecCase(case: String, options: JavaOptions = JavaOptions()): List<OutputModel> =
    JavaGenerator(options).generateResolvingRefs(specInput(case))

/** Upstream `expect(models.map(m => m.result))` or, for single-model snapshots, `expect(models[0].result)`. */
internal fun assertResultsMatchSnapshot(snap: SnapFile, key: String, models: List<OutputModel>) {
    val results = models.map { it.result }
    assertMatchesSnapshot(snap, key, if (snap[key].startsWith("Array [")) results else results.single())
}

private val additionalPropertiesField =
    Regex("(  @JsonAnySetter\\n  @JsonInclude\\(JsonInclude\\.Include\\.NON_NULL\\)\\n)?  private Map<String, Object> additionalProperties;\\n")
private val additionalPropertiesAccessors =
    Regex("\\n\\n(  @JsonAnyGetter\\n)?  public Map<String, Object> getAdditionalProperties\\(\\) [^\\n]*\\n  public void setAdditionalProperties\\([^\\n]*")

/**
 * QUIRK Q30 (fixed): upstream drops `type` of 3.x `{schema}` payloads, so in its snapshots the payload model
 * ([payloadModel]) lacks the additionalProperties field and accessors (+ Jackson annotations); strip them to compare.
 * Goldens check the fixed output.
 */
internal fun List<OutputModel>.withoutAdditionalProperties(payloadModel: String = "Owner"): List<OutputModel> = map {
    if (it.modelName != payloadModel) return@map it
    OutputModel(
        it.result.replace(additionalPropertiesField, "").replace(additionalPropertiesAccessors, ""),
        it.model, it.modelName, it.inputModel, it.dependencies,
    )
}

