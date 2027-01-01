package com.asyncapi.kmp.modelina.config

import com.asyncapi.kmp.modelina.generators.java.JavaCompleteModelOptions
import com.asyncapi.kmp.modelina.generators.java.JavaGenerator
import com.asyncapi.kmp.modelina.generators.java.JavaOptions
import com.asyncapi.kmp.modelina.testing.createTempDirectory
import com.asyncapi.kmp.modelina.testing.deleteRecursively
import com.asyncapi.kmp.modelina.testing.MockLogger
import com.asyncapi.kmp.modelina.testing.TestPaths
import com.asyncapi.kmp.modelina.testing.fileExists
import com.asyncapi.kmp.modelina.testing.fileUri
import com.asyncapi.kmp.modelina.testing.listFiles
import com.asyncapi.kmp.modelina.testing.parseJson
import com.asyncapi.kmp.modelina.testing.readTextFileLf
import com.asyncapi.kmp.modelina.testing.withTempDirectory
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertTrue

class ModelinaRunnerTest {
    private val input: Any? = parseJson(
        """{"${'$'}id":"Pet","type":"object","properties":{"name":{"type":"string"},"owner":{"${'$'}id":"Owner","type":"object","properties":{"id":{"type":"integer"}}}}}""",
    )

    private val avro: Any? = parseJson(
        """{"type":"record","name":"User","namespace":"example","fields":[{"name":"id","type":"int"}]}""",
    )

    @Test
    fun `generate renders scattered models without and complete models with completeOptions`() {
        val scattered = ModelinaRunner.generate(ModelinaConfig(ModelinaLanguage.JAVA), input)
        val complete = ModelinaRunner.generate(ModelinaConfig(ModelinaLanguage.JAVA, completeOptions = mapOf("packageName" to "my.pkg")), input)
        val direct = JavaGenerator(JavaOptions())
        assertEquals(direct.generate(input).map { it.result }, scattered.map { it.result })
        assertEquals(direct.generateCompleteModels(input, JavaCompleteModelOptions("my.pkg")).map { it.result }, complete.map { it.result })
        assertTrue(complete.all { "package my.pkg;" in it.result })
        assertTrue(scattered.none { "package my.pkg;" in it.result })
    }

    @Test
    fun `the logger receives the warnings of every language`() {
        val untyped = parseJson("""{"${'$'}id":"Root","type":"object","properties":{"any":{}}}""")
        for (language in ModelinaLanguage.entries) {
            val logger = MockLogger()
            val config = ModelinaConfig(language)
            val models = ModelinaRunner.generate(config, untyped, logger)
            assertTrue(logger.warnMock.calls.any { "defaulting to AnyModel" in it[0].toString() }, language.id)
            assertEquals(ModelinaRunner.generate(config, untyped).map { it.result }, models.map { it.result }, language.id)
        }
    }

    @Test
    fun `relative refs resolve against the baseUri of the input file`() = runTest {
        val path = "${TestPaths.REPO_DIR}/testing/oracle/inputs/jsonschema/relative-refs/pet.json"
        val pet = parseJson(readTextFileLf(path))
        val models = ModelinaRunner.generateResolvingRefs(ModelinaConfig(ModelinaLanguage.JAVA), pet, fileUri(path))
        assertEquals(listOf("Pet", "Owner"), models.map { it.modelName })
        // no baseUri: never the current directory (OQ17)
        assertFailsWith<IllegalArgumentException> { ModelinaRunner.generateResolvingRefs(ModelinaConfig(ModelinaLanguage.JAVA), pet) }
    }

    @Test
    fun `resolving variant dereferences refs`() = runTest {
        val refs = parseJson("""{"${'$'}id":"Pet","type":"object","properties":{"owner":{"${'$'}ref":"#/definitions/Owner"}},"definitions":{"Owner":{"${'$'}id":"Owner","type":"object","properties":{"id":{"type":"integer"}}}}}""")
        val config = ModelinaConfig(ModelinaLanguage.JAVA)
        val direct = JavaGenerator().generateResolvingRefs(refs)
        assertEquals(direct.map { it.result }, ModelinaRunner.generateResolvingRefs(config, refs).map { it.result })
        assertTrue(direct.size == 2)
    }

    @Test
    fun `processor options are applied (avro opt-in)`() {
        assertFailsWith<IllegalArgumentException> { ModelinaRunner.generate(ModelinaConfig(ModelinaLanguage.JAVA), avro) }
        val models = ModelinaRunner.generate(ModelinaConfig(ModelinaLanguage.JAVA, processor = mapOf("avro" to true)), avro)
        assertEquals(listOf("User"), models.map { it.modelName })
    }

    @Test
    fun `generateToFiles writes complete models`() {
        withTempDirectory { dir ->
            val config = ModelinaConfig(ModelinaLanguage.TYPESCRIPT, completeOptions = mapOf("exportType" to "named"))
            val written = ModelinaRunner.generateToFiles(config, input, dir)
            assertEquals(listOf("Owner.ts", "Pet.ts"), listFiles(dir))
            assertEquals(written.map { it.modelName }.sorted(), listOf("Owner", "Pet"))
            assertTrue("class Pet" in readTextFileLf("$dir/Pet.ts") && "export { Pet };" in readTextFileLf("$dir/Pet.ts"))
        }
    }

    @Test
    fun `generateToFiles without completeOptions uses the default complete options`() {
        withTempDirectory { dir ->
            ModelinaRunner.generateToFiles(ModelinaConfig(ModelinaLanguage.JAVA), input, dir)
            assertTrue("package Asyncapi.Models;" in readTextFileLf("$dir/Pet.java"))
        }
    }

    @Test
    fun `generateToFiles with fileOptions asPackage writes a Rust crate`() {
        withTempDirectory { dir ->
            val config = ModelinaConfig(
                ModelinaLanguage.RUST,
                completeOptions = mapOf("package" to mapOf("packageName" to "pets")),
                fileOptions = FileOptions(asPackage = true),
            )
            ModelinaRunner.generateToFiles(config, input, dir)
            assertEquals(listOf("Cargo.toml", "src"), listFiles(dir))
            assertEquals(listOf("lib.rs", "owner.rs", "pet.rs"), listFiles("$dir/src"))
            assertTrue("name = \"pets\"" in readTextFileLf("$dir/Cargo.toml"))
        }
        withTempDirectory { dir ->
            ModelinaRunner.generateToFiles(ModelinaConfig(ModelinaLanguage.RUST), input, dir)
            assertEquals(listOf("owner.rs", "pet.rs"), listFiles(dir))
            assertTrue(!fileExists("$dir/Cargo.toml"))
        }
    }

    @Test
    fun `generateToFilesResolvingRefs`() = runTest {
        val rustDir = createTempDirectory("modelina-config-")
        val goDir = createTempDirectory("modelina-config-")
        try {
            val config = ModelinaConfig(ModelinaLanguage.RUST, fileOptions = FileOptions(asPackage = true))
            ModelinaRunner.generateToFilesResolvingRefs(config, input, rustDir)
            assertTrue(fileExists("$rustDir/Cargo.toml"))
            ModelinaRunner.generateToFilesResolvingRefs(ModelinaConfig(ModelinaLanguage.GO), input, goDir)
            assertEquals(listOf("owner.go", "pet.go"), listFiles(goDir))
        } finally {
            deleteRecursively(rustDir)
            deleteRecursively(goDir)
        }
    }

    @Test
    fun `an invalid config is rejected by the runner`() {
        val e = assertFailsWith<ModelinaConfigException> {
            ModelinaRunner.generate(ModelinaConfig(ModelinaLanguage.JAVA, presets = listOf(PresetConfig("nope"))), input)
        }
        assertEquals("presets[0].name: unknown preset 'nope' for java (available: common, constraints, description, jackson)", e.message)
    }
}
