package com.asyncapi.kmp.cli.commands

import com.asyncapi.kmp.cli.testing.CliResult
import com.asyncapi.kmp.cli.testing.TestPaths
import com.asyncapi.kmp.cli.testing.TestWorld
import com.asyncapi.kmp.cli.testing.readTextFile
import com.asyncapi.kmp.cli.testing.withWorld
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes

/** `generate models blood`. */
class GenerateBloodModelsTest {
    private val pets = readTextFile("${TestPaths.REPO}/testing/oracle/inputs/asyncapi/pets-polymorphism.yml")

    @Test
    fun `writes one file for each model in the namespace`() = runTest(timeout = 3.minutes) {
        withWorld {
            write("pets.yml", pets)
            val result = run("generate", "models", "blood", "pets.yml", "-o", "out", "--namespace=zoo.pets", "--json")
            assertEquals(0, result.exitCode, result.stderr)
            val files = filesUnder("out")
            assertTrue("stick_insect_pet_type.blood" in files.keys, files.keys.toString())
            assertTrue(files.values.all { it.startsWith("namespace zoo.pets\n\n") })
            val written = result.json.getValue("data").jsonObject.getValue("generatedFiles").jsonArray.map { it.jsonPrimitive.content }
            assertEquals(files.keys.sorted(), written.map { path -> path.takeLastWhile { it != '/' && it != '\\' } }.sorted())
        }
    }

    @Test
    fun `the namespace is models by default, and a wrong one is an error`() = runTest(timeout = 3.minutes) {
        withWorld {
            write("pets.yml", pets)
            assertEquals(0, run("generate", "models", "blood", "pets.yml", "-o", "out").exitCode)
            assertTrue(filesUnder("out").getValue("dog.blood").startsWith("namespace models\n"))
            val wrong = run("generate", "models", "blood", "pets.yml", "-o", "wrong", "--namespace=Zoo-Pets", "--json")
            assertEquals("MODEL_GENERATION_FAILED", wrong.errorCode())
            assertTrue("'Zoo-Pets' is not a namespace" in wrong.stdout)
        }
    }

    @Test
    fun `descriptions can be turned off from the command line and from the config file`() = runTest(timeout = 3.minutes) {
        withWorld {
            write("pets.yml", pets)
            write("blood.yml", "language: blood\noptions:\n  description: false\n")
            assertEquals(0, run("generate", "models", "blood", "pets.yml", "-o", "on").exitCode)
            assertEquals(0, run("generate", "models", "blood", "pets.yml", "-o", "flag", "--option", "description=false").exitCode)
            assertEquals(0, run("generate", "models", "blood", "pets.yml", "-o", "config", "--config", "blood.yml").exitCode)
            assertTrue("    /// the size of the pack the dog is from\n" in filesUnder("on").getValue("dog.blood"))
            assertFalse("///" in filesUnder("flag").getValue("dog.blood"))
            assertEquals(filesUnder("flag"), filesUnder("config"))
        }
    }

    @Test
    fun `presets and options`() = runTest(timeout = 3.minutes) {
        withWorld {
            write("pets.yml", pets)
            val result = run("generate", "models", "blood", "pets.yml", "-o", "out", "--preset", "constraints", "--preset", "transfusion", "--option", "denyUnknownFields=true")
            assertEquals(0, result.exitCode, result.stderr)
            val dog = filesUnder("out").getValue("dog.blood")
            for (part in listOf("pub fn Dog.validate(", "@std.Json(deny_unknown_fields)")) assertTrue(part in dog, dog)
            assertTrue("events.Event" in filesUnder("out").values.joinToString())
        }
    }

    @Test
    fun `models of a template set`() = runTest(timeout = 3.minutes) {
        withWorld {
            write("pets.yml", pets)
            write(
                "set/asyncapi-template.yaml",
                "name: zoo\noptions:\n  namespace: {type: string, required: true}\n" +
                    "models:\n  language: blood\n  target: \"src/{{namespace}}\"\n  options: {description: false}\n  completeOptions: {namespace: \"{{namespace}}\"}\n",
            )
            val result = run("generate", "fromTemplate", "pets.yml", "set", "-o", "out", "-p", "namespace=zoo")
            assertEquals(0, result.exitCode, result.stderr)
            val dog = filesUnder("out").getValue("src/zoo/dog.blood")
            assertTrue(dog.startsWith("namespace zoo\n"))
            assertFalse("///" in dog)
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
}
