package com.asyncapi.kmp.cli.commands

import com.asyncapi.kmp.cli.testing.CliGolden
import com.asyncapi.kmp.cli.testing.CliResult
import com.asyncapi.kmp.cli.testing.TestPaths
import com.asyncapi.kmp.cli.testing.TestWorld
import com.asyncapi.kmp.cli.testing.readTextFile
import com.asyncapi.kmp.cli.testing.withWorld
import com.asyncapi.kmp.modelina.util.FormatHelpers
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

/**
 * `generate models` (C.006). `testing/oracle/cli` goldens assert exit codes and the package error only (OQ25).
 * Written model files are compared with `testing/oracle/goldens` (D10), the same goldens Modelina uses.
 */
class GenerateModelsTest {
    private val simple = readTextFile("${TestPaths.REPO}/testing/oracle/inputs/asyncapi/simple.yml")

    @Test
    fun `oracle cli goldens check exit codes not file contents`() = runTest(timeout = 3.minutes) {
        val goldens = CliGolden.all("generate").filter { it.id.substringAfterLast('/').startsWith("models-") }
        assertTrue(goldens.isNotEmpty())
        for (golden in goldens) withWorld {
            golden.setUp(this)
            val result = golden.run(this)
            golden.assertExit(result)
            if (golden.exitCode == 0) {
                val files = filesUnder("out")
                assertTrue(files.isNotEmpty(), "${golden.id} wrote no models")
            }
            if (golden.id.endsWith("models-java-no-package.json")) {
                assertEquals(JAVA_PACKAGE, result.stderr)
                val json = run(*golden.args.toTypedArray(), "--json")
                assertEquals(21, json.exitCode, json.stderr)
                assertEquals("MODEL_GENERATION_FAILED", json.errorCode())
                assertTrue(json.stdout.contains("desired package name"))
            }
        }
    }

    @Test
    fun `written files equal the modelina golden models byte for byte`() = runTest(timeout = 3.minutes) {
        // Each file = the language's complete-model layout (package/imports/export) around the golden `result`.
        class Case(val golden: String, val language: String, val extra: List<String>, val file: (String) -> String, val content: (GoldenModel) -> String)
        val cases = listOf(
            Case("simple-typescript.json", "typescript", emptyList(), { "$it.ts" }) { m ->
                m.dependencies.joinToString("\n") + "\n" + m.result + "\nexport default ${m.name};\n"
            },
            Case("simple-java.json", "java", listOf("--packageName=com.example"), { "$it.java" }) { m ->
                "package com.example;\n\n" + m.dependencies.joinToString("\n") + "\n" + m.result
            },
            Case("simple-python.json", "python", listOf("--packageName=example"), { FormatHelpers.snakeCase(it) + ".py" }) { m ->
                m.dependencies.joinToString("\n") + "\n\n" + m.result
            },
        )
        for (case in cases) withWorld {
            write("simple.yml", simple)
            val models = goldenModels("asyncapi/${case.golden}")
            val result = run("generate", "models", case.language, "simple.yml", "-o", "out", *case.extra.toTypedArray())
            assertEquals(0, result.exitCode, result.stderr)
            val written = filesUnder("out")
            assertEquals(models.map { case.file(it.name) }.sorted(), written.keys.toList().sorted(), case.golden)
            for (model in models) {
                assertEquals(case.content(model), written.getValue(case.file(model.name)), "${case.golden} ${model.name}")
            }
        }
    }

    @Test
    fun `every language writes a file`() = runTest(timeout = 3.minutes) {
        val languages = listOf(
            "typescript" to emptyList(),
            "csharp" to listOf("--namespace=Example"),
            "golang" to listOf("--packageName=example"),
            "go" to listOf("--packageName=example"),
            "java" to listOf("--packageName=com.example"),
            "javascript" to emptyList<String>(),
            "dart" to listOf("--packageName=example"),
            "python" to listOf("--packageName=example"),
            "rust" to emptyList(),
            "kotlin" to listOf("--packageName=example"),
            "php" to listOf("--namespace=Example"),
            "cplusplus" to listOf("--namespace=Example"),
            "scala" to listOf("--packageName=example"),
        )
        withWorld {
            write("simple.yml", simple)
            for ((language, extra) in languages) {
                val result = run("generate", "models", language, "simple.yml", "-o", language, *extra.toTypedArray())
                assertEquals(0, result.exitCode, "$language ${result.stderr}")
                assertTrue(filesUnder(language).isNotEmpty(), language)
            }
        }
    }

    @Test
    fun `ts model type matches across alias config and option`() = runTest(timeout = 3.minutes) {
        withWorld {
            write("simple.yml", simple)
            write("cfg.yml", "language: typescript\noptions:\n  modelType: interface\n")
            val alias = run("generate", "models", "typescript", "simple.yml", "-o", "alias", "--tsModelType=interface")
            val config = run("generate", "models", "typescript", "simple.yml", "-o", "config", "--config", "cfg.yml")
            val option = run("generate", "models", "typescript", "simple.yml", "-o", "option", "--option", "modelType=interface")
            assertEquals(0, alias.exitCode, alias.stderr)
            assertEquals(0, config.exitCode, config.stderr)
            assertEquals(0, option.exitCode, option.stderr)
            val files = filesUnder("alias")
            assertEquals(files, filesUnder("config"))
            assertEquals(files, filesUnder("option"))
            assertTrue(files.values.any { "interface " in it })
        }
    }

    @Test
    fun `description preset and tsIncludeComments add the schema description`() = runTest(timeout = 3.minutes) {
        withWorld {
            write("simple.yml", simple)
            val plain = run("generate", "models", "typescript", "simple.yml", "-o", "plain")
            val preset = run("generate", "models", "typescript", "simple.yml", "-o", "preset", "--preset", "description")
            val flag = run("generate", "models", "typescript", "simple.yml", "-o", "flag", "--tsIncludeComments")
            assertEquals(0, plain.exitCode, plain.stderr)
            assertEquals(0, preset.exitCode, preset.stderr)
            assertEquals(0, flag.exitCode, flag.stderr)
            assertTrue(filesUnder("plain").values.none { "Name of the user" in it })
            assertTrue(filesUnder("preset").values.any { "Name of the user" in it })
            assertEquals(filesUnder("preset"), filesUnder("flag"))
        }
    }

    @Test
    fun `csharp hashcode flag reaches the preset`() = runTest(timeout = 3.minutes) {
        withWorld {
            write("simple.yml", simple)
            val result = run(
                "generate", "models", "csharp", "simple.yml", "-o", "out",
                "--namespace=Example", "--csharpHashcode",
            )
            assertEquals(0, result.exitCode, result.stderr)
            assertTrue(filesUnder("out").values.any { "GetHashCode" in it })
        }
    }

    @Test
    fun `warnings go to stderr once each and change nothing else`() = runTest(timeout = 3.minutes) {
        withWorld {
            // Modelina gives three warnings for this document, two of them equal
            write("gitter.yml", readTextFile("${TestPaths.REPO}/testing/oracle/inputs/asyncapi/gitter-streaming.yml"))
            val warnings = listOf(
                "Failed to convert anonymous_schema_32 to MetaModel, defaulting to AnyModel",
                "Java generator, cannot generate this type of model, Rooms",
            )
            val args = arrayOf("generate", "models", "java", "gitter.yml", "--packageName=com.example")
            for (output in listOf(emptyList(), listOf("-o", "out"))) {
                val result = run(*args, *output.toTypedArray())
                assertEquals(0, result.exitCode)
                assertEquals(warnings.joinToString("") { "Warning: $it\n" }, result.stderr)
                assertTrue(warnings.none { it in result.stdout })
            }
            val json = run(*args, "--json")
            assertEquals(0, json.exitCode)
            assertEquals("", json.stderr)
            assertEquals(
                warnings,
                json.json.getValue("data").jsonObject.getValue("warnings").jsonArray.map { it.jsonObject.getValue("message").jsonPrimitive.content },
            )
        }
        withWorld {
            write("simple.yml", simple)
            assertEquals("", run("generate", "models", "java", "simple.yml", "--packageName=com.example").stderr)
        }
    }

    @Test
    fun `stdout json has content and directory json has paths`() = runTest(timeout = 3.minutes) {
        withWorld {
            write("simple.yml", simple)
            val stdout = run("generate", "models", "typescript", "simple.yml", "--json")
            assertEquals(0, stdout.exitCode, stdout.stderr)
            val stdoutData = stdout.json.getValue("data").jsonObject
            assertEquals(JsonNull, stdoutData.getValue("outputDirectory"))
            assertEquals(0, stdoutData.getValue("generatedFiles").jsonArray.size)
            val stdoutModel = stdoutData.getValue("models").jsonArray.first().jsonObject
            assertTrue(stdoutModel.getValue("content").jsonPrimitive.content.isNotEmpty())
            assertEquals(JsonNull, stdoutModel.getValue("path"))
            assertEquals("typescript", stdoutData.getValue("language").jsonPrimitive.content)

            val files = run("generate", "models", "typescript", "simple.yml", "-o", "out", "--json")
            assertEquals(0, files.exitCode, files.stderr)
            val data = files.json.getValue("data").jsonObject
            assertTrue(data.getValue("outputDirectory").jsonPrimitive.content.endsWith("out"))
            assertTrue(data.getValue("generatedFiles").jsonArray.isNotEmpty())
            val model = data.getValue("models").jsonArray.first().jsonObject
            assertEquals(JsonNull, model.getValue("content"))
            assertTrue(model.getValue("path").jsonPrimitive.content.endsWith(".ts"))
            assertEquals(emptyList<String>(), files.stderr.lines().filter { it.isNotEmpty() })
        }
    }

    @Test
    fun `stdout output value is stdout and STDOUT is a directory`() = runTest(timeout = 3.minutes) {
        withWorld {
            write("simple.yml", simple)
            val printed = run("generate", "models", "typescript", "simple.yml", "-o", "stdout")
            assertEquals(0, printed.exitCode, printed.stderr)
            assertTrue("AnonymousSchema_1" in printed.stdout)
            assertTrue(filesUnder("stdout").isEmpty())
            val directory = run("generate", "models", "typescript", "simple.yml", "-o", "STDOUT")
            assertEquals(0, directory.exitCode, directory.stderr)
            assertTrue(filesUnder("STDOUT").isNotEmpty())
        }
    }

    @Test
    fun `package and namespace are required after the file loads`() = runTest(timeout = 3.minutes) {
        withWorld {
            write("simple.yml", simple)
            val missing = run("generate", "models", "java", "missing.yml", "--json")
            assertEquals(30, missing.exitCode)
            assertEquals("SPEC_FILE_NOT_FOUND", missing.errorCode())

            val java = run("generate", "models", "java", "simple.yml")
            assertEquals(21, java.exitCode)
            assertEquals(JAVA_PACKAGE, java.stderr)
            val javaJson = run("generate", "models", "java", "simple.yml", "--json")
            assertEquals("MODEL_GENERATION_FAILED", javaJson.errorCode())

            val python = run("generate", "models", "python", "simple.yml", "--json")
            assertEquals(21, python.exitCode)
            assertEquals("MODEL_GENERATION_FAILED", python.errorCode())
            assertTrue(python.json.getValue("message").jsonPrimitive.content.contains("desired package name"))

            val csharp = run("generate", "models", "csharp", "simple.yml")
            assertEquals(21, csharp.exitCode)
            assertTrue(csharp.stderr.contains("desired namespace."))
            val cpp = run("generate", "models", "cplusplus", "simple.yml")
            assertEquals(21, cpp.exitCode)
            assertTrue(cpp.stderr.contains("generate models to C++"))
        }
    }

    @Test
    fun `flag and config errors`() = runTest(timeout = 3.minutes) {
        withWorld {
            write("simple.yml", simple)
            assertEquals(22, run("generate", "models", "cobol", "simple.yml").exitCode)
            val language = run("generate", "models", "cobol", "simple.yml", "--json")
            assertEquals("GENERATION_LANGUAGE_UNSUPPORTED", language.errorCode())

            val bin = run("generate", "models", "typescript", "simple.yml", "--tsJsonBinPack", "--json")
            assertEquals(51, bin.exitCode)
            assertEquals("CLI_FLAG_INVALID", bin.errorCode())

            assertEquals(50, run("generate", "models").exitCode)
            assertEquals(50, run("generate", "models", "typescript").exitCode)

            val config = run("generate", "models", "java", "simple.yml", "--config", "missing.yml", "--json")
            assertEquals(30, config.exitCode)
            assertEquals("FILE_NOT_FOUND", config.errorCode())

            write("bad.yml", "[\n")
            val yaml = run("generate", "models", "typescript", "simple.yml", "--config", "bad.yml", "--json")
            assertEquals(51, yaml.exitCode)
            assertEquals("CLI_FLAG_VALUE_INVALID", yaml.errorCode())

            write("other.yml", "language: java\ncompleteOptions:\n  packageName: com.example\n")
            val conflict = run("generate", "models", "typescript", "simple.yml", "--config", "other.yml", "--json")
            assertEquals(52, conflict.exitCode)
            assertEquals("CLI_OPTIONS_CONFLICT", conflict.errorCode())

            val fromConfig = run("generate", "models", "java", "simple.yml", "--config", "other.yml", "-o", "from-config")
            assertEquals(0, fromConfig.exitCode, fromConfig.stderr)
            assertTrue(filesUnder("from-config").values.any { "package com.example;" in it })
        }
    }

    @Test
    fun `reserved package name fails generation`() = runTest(timeout = 3.minutes) {
        withWorld {
            write("simple.yml", simple)
            val result = run("generate", "models", "java", "simple.yml", "--packageName=com.class", "--json")
            assertEquals(21, result.exitCode, result.stdout)
            assertEquals("MODEL_GENERATION_FAILED", result.errorCode())
            assertTrue(result.json.getValue("message").jsonPrimitive.content.contains("reserved keywords"))
        }
    }

    @Test
    fun `proxy flags are not appended to the input path`() = runTest(timeout = 3.minutes) {
        withWorld {
            write("simple.yml", simple)
            val result = run(
                "generate", "models", "typescript", "simple.yml", "-o", "out",
                "--proxyHost=127.0.0.1", "--proxyPort=9",
            )
            assertEquals(0, result.exitCode, result.stderr)
            assertTrue(filesUnder("out").isNotEmpty())
        }
    }

    private fun CliResult.errorCode() =
        json.getValue("errors").jsonArray.single().jsonObject.getValue("code").jsonPrimitive.content

    private fun TestWorld.filesUnder(relative: String): Map<String, String> {
        val root = fs.resolve(cwd, relative)
        val out = linkedMapOf<String, String>()
        fun walk(dir: String, prefix: String) {
            for (name in fs.children(dir).sorted()) {
                val child = fs.resolve(dir, name)
                val rel = if (prefix.isEmpty()) name else "$prefix/$name"
                when {
                    fs.isDirectory(child) -> walk(child, rel)
                    fs.isFile(child) -> out[rel] = read(child).replace("\r\n", "\n")
                }
            }
        }
        if (fs.isDirectory(root)) walk(root, "")
        return out
    }

    private class GoldenModel(val name: String, val result: String, val dependencies: List<String>)

    private fun goldenModels(case: String): List<GoldenModel> {
        val root = Json.parseToJsonElement(readTextFile("${TestPaths.REPO}/testing/oracle/goldens/$case")).jsonObject
        return root.getValue("models").jsonArray.map { item ->
            val model = item.jsonObject
            GoldenModel(
                model.getValue("modelName").jsonPrimitive.content,
                model.getValue("result").jsonPrimitive.content.replace("\r\n", "\n"),
                model.getValue("dependencies").jsonArray.map { it.jsonPrimitive.content },
            )
        }
    }
}

private const val JAVA_PACKAGE =
    "ApplicationError: In order to generate models to Java, we need to know which package they are under. Add `--packageName=PACKAGENAME` to set the desired package name.\n"
