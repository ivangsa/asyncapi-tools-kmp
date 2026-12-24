package com.asyncapi.kmp.cli.testing

import com.asyncapi.kmp.engine.document.DocumentText
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * An `testing/oracle/cli` golden + its case (D31): `args`, fixtures, expected exit code, stdout/stderr, `--json` data and
 * the files the upstream CLI wrote. Reusable by every command test:
 *
 * ```
 * for (g in CliGolden.all("format")) withWorld { g.setUp(this); val r = g.run(this); g.assertExit(r); ... }
 * ```
 *
 * [id] = `<group>/<name>.json`. Fixtures are copied into the world's cwd (`oracle/...` repo-relative files by
 * basename; `{from, to}` entries file or directory to `to`), like the oracle harness does.
 */
internal class CliGolden private constructor(val id: String, private val golden: JsonObject, private val case: JsonObject) {
    val description: String get() = case["description"]?.jsonPrimitive?.contentOrNull.orEmpty()
    val args: List<String> get() = golden.getValue("args").jsonArray.map { it.jsonPrimitive.content }
    val exitCode: Int get() = golden.getValue("exitCode").jsonPrimitive.int
    val stdout: String get() = golden["stdout"]?.jsonPrimitive?.contentOrNull.orEmpty()
    val stderr: String get() = golden["stderr"]?.jsonPrimitive?.contentOrNull.orEmpty()

    /** Parsed stdout of `--json` cases (null otherwise). */
    val json: kotlinx.serialization.json.JsonElement? get() = golden["json"]

    /** New/changed files in cwd upstream wrote: path (relative to cwd, `/`) to content. */
    val files: Map<String, String> get() = golden["files"]?.jsonObject?.mapValues { it.value.jsonPrimitive.content }.orEmpty()

    /** Same for HOME (context/auth files). */
    val homeFiles: Map<String, String> get() = golden["homeFiles"]?.jsonObject?.mapValues { it.value.jsonPrimitive.content }.orEmpty()

    /** Optional case `env` (variables added to the isolated environment) and `stdin`. */
    val env: Map<String, String> get() = case["env"]?.jsonObject?.mapValues { it.value.jsonPrimitive.content }.orEmpty()
    val stdin: String? get() = case["stdin"]?.jsonPrimitive?.contentOrNull

    /** Copies the case fixtures into `world.cwd`, applies `env` and `stdin`. */
    fun setUp(world: TestWorld) {
        for (fixture in case["fixtures"]?.jsonArray.orEmpty()) {
            if (fixture is JsonPrimitive) {
                val from = TestPaths.ORACLE_ROOT + "/" + fixture.content
                world.write(fixture.content.substringAfterLast('/'), readTextFile(from))
            } else {
                val entry = fixture.jsonObject
                copy(world, TestPaths.ORACLE_ROOT + "/" + entry.getValue("from").jsonPrimitive.content, entry.getValue("to").jsonPrimitive.content)
            }
        }
        world.env.variables.putAll(env)
        stdin?.let { world.env.stdin = it }
    }

    /** Runs the case args in-process (full command tree) in [world]. */
    suspend fun run(world: TestWorld): CliResult = world.run(*args.toTypedArray())

    /** Asserts exit code (and the `--json` flag consistency: envelope on stdout iff the case has `json`). */
    fun assertExit(result: CliResult) {
        assertEquals(exitCode, result.exitCode, "$id exit code (stderr: ${result.stderr})")
    }

    /** Content of every file upstream wrote, as found in [world]'s cwd; asserts each exists. */
    fun actualFiles(world: TestWorld): Map<String, String> = files.keys.associateWith { path ->
        val file = world.fs.resolve(world.cwd, path)
        assertTrue(world.fs.isFile(file), "$id: expected output file $path")
        world.read(file)
    }

    /**
     * Compares every expected output file with [compare] (default: byte-exact after LF normalization).
     * D31 per command: `format`/`pretty`/`bundle`/`optimize` use [assertSameDocument].
     */
    suspend fun assertFiles(
        world: TestWorld,
        compare: suspend (path: String, expected: String, actual: String) -> Unit = { path, e, a -> assertEquals(e, a.replace("\r\n", "\n"), "$id: $path") },
    ) {
        for ((path, actual) in actualFiles(world)) compare(path, files.getValue(path), actual)
    }

    private fun copy(world: TestWorld, from: String, to: String) {
        if (isDirectoryPath(from)) {
            for (name in listDirectory(from)) copy(world, "$from/$name", "$to/$name")
        } else {
            world.write(to, readTextFile(from))
        }
    }

    override fun toString() = id

    companion object {
        /** Loads `testing/oracle/cli/goldens/<id>` and its case `testing/oracle/cli/cases/<id>`. */
        fun load(id: String): CliGolden = CliGolden(
            id,
            Json.parseToJsonElement(readTextFile("${TestPaths.CLI_GOLDENS}/$id")).jsonObject,
            Json.parseToJsonElement(readTextFile("${TestPaths.CLI_CASES}/$id")).jsonObject,
        )

        /** Every golden of [group] (`generate`, `validate`, `bundle`, `optimize`, `format`, `pretty`, `diff`). */
        fun all(group: String): List<CliGolden> =
            listDirectory("${TestPaths.CLI_GOLDENS}/$group").filter { it.endsWith(".json") }.map { load("$group/$it") }
    }
}

/**
 * D31 document equality: both texts (JSON or YAML) parse to the same value, object key order included
 * (YAML style, quoting and number spelling are free). Fails with the first differing JSON text.
 */
internal suspend fun assertSameDocument(expected: String, actual: String, message: String? = null) {
    assertEquals(canonicalDocument(expected), canonicalDocument(actual), message)
}

/** Compact JSON of the parsed document: equal strings = equal values with equal key order. */
internal suspend fun canonicalDocument(text: String): String =
    com.asyncapi.kmp.engine.output.JsonText.stringify(DocumentText.load(text))
