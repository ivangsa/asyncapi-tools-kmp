package com.asyncapi.kmp.modelina.generators

import com.asyncapi.kmp.modelina.generators.cplusplus.CplusplusGenerator
import com.asyncapi.kmp.modelina.generators.csharp.CSharpGenerator
import com.asyncapi.kmp.modelina.generators.dart.DartGenerator
import com.asyncapi.kmp.modelina.generators.go.GoGenerator
import com.asyncapi.kmp.modelina.generators.java.JavaGenerator
import com.asyncapi.kmp.modelina.generators.javascript.JavaScriptGenerator
import com.asyncapi.kmp.modelina.generators.kotlin.KotlinGenerator
import com.asyncapi.kmp.modelina.generators.php.PhpGenerator
import com.asyncapi.kmp.modelina.generators.python.PythonGenerator
import com.asyncapi.kmp.modelina.generators.rust.RustCompleteModelOptions
import com.asyncapi.kmp.modelina.generators.rust.RustGenerator
import com.asyncapi.kmp.modelina.generators.scala.ScalaGenerator
import com.asyncapi.kmp.modelina.generators.typescript.TypeScriptGenerator
import com.asyncapi.kmp.modelina.metamodel.ConstrainedAnyModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModelOptions
import com.asyncapi.kmp.modelina.metamodel.InputMetaModel
import com.asyncapi.kmp.modelina.metamodel.OutputModel
import com.asyncapi.kmp.modelina.testing.SnapFile
import com.asyncapi.kmp.modelina.testing.assertMatchesSnapshot
import com.asyncapi.kmp.modelina.testing.listFiles
import com.asyncapi.kmp.modelina.testing.parseJson
import com.asyncapi.kmp.modelina.testing.readTextFile
import com.asyncapi.kmp.modelina.testing.withTempDirectory
import com.asyncapi.kmp.modelina.util.FileWriter
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertSame
import kotlin.test.assertTrue

/**
 * Upstream: test/generators/FileGenerators.spec.ts. The `generateCompleteModels` mock -> [AbstractGenerator.writeToFiles]
 * with hand-made output models; the `writerToFileSystem` mock -> a temp directory or a throwing [FileWriter].
 * Dropped: `ensureFilesWritten` argument assertion (parameter dropped, writes are synchronous).
 */
class FileGeneratorsTest {
    private val snap = SnapFile.upstream("generators/__snapshots__/FileGenerators.spec.ts.snap")

    /** Upstream `generatorsToTest` order (snapshot index); Scala is not in the upstream list. */
    private val generatorsToTest: List<AbstractGenerator<*, *, *, *>> = listOf(
        GoGenerator(),
        DartGenerator(),
        JavaGenerator(),
        JavaScriptGenerator(),
        TypeScriptGenerator(),
        CSharpGenerator(),
        RustGenerator(),
        PythonGenerator(),
        KotlinGenerator(),
        PhpGenerator(),
        CplusplusGenerator(),
    )

    private fun outputModel(result: String, modelName: String) =
        OutputModel(result, ConstrainedAnyModel("", null, ConstrainedMetaModelOptions(), ""), modelName, InputMetaModel(), emptyList())

    @Test
    fun `should throw accurate error if file cannot be written`() {
        for (generator in generatorsToTest + ScalaGenerator()) {
            val expectedError = RuntimeException("write error")
            var calls = 0
            val writer = FileWriter { _, _, _ ->
                calls++
                throw expectedError
            }
            val error = assertFailsWith<RuntimeException> {
                generator.writeToFiles(listOf(outputModel("content", "test")), "/test/", writer)
            }
            assertSame(expectedError, error)
            assertEquals(1, calls)
        }
    }

    @Test
    fun `should try and generate models to files`() {
        generatorsToTest.forEachIndexed { index, generator ->
            withTempDirectory { dir ->
                val models = generator.writeToFiles(listOf(outputModel("content", "TestModel")), dir)
                assertEquals(1, models.size)
                val files = listFiles(dir)
                assertEquals(1, files.size, "${generator.languageName}: $files")
                assertEquals("content", readTextFile("$dir/${files[0]}"))
                assertMatchesSnapshot(snap, "generateToFiles should try and generate models to files ${index + 1}", files[0])
            }
        }
        withTempDirectory { dir ->
            ScalaGenerator().writeToFiles(listOf(outputModel("content", "TestModel")), dir)
            assertEquals(listOf("TestModel.scala"), listFiles(dir))
        }
    }

    @Test
    fun `should ignore models that have not been rendered`() {
        for (generator in generatorsToTest + ScalaGenerator()) {
            var calls = 0
            val models = generator.writeToFiles(listOf(outputModel("", "")), "/test/", FileWriter { _, _, _ -> calls++ })
            assertEquals(0, models.size)
            assertEquals(0, calls)
        }
    }

    private val doc = """
        {
          "${'$'}id": "CustomClass",
          "type": "object",
          "additionalProperties": true,
          "properties": {
            "someProp": { "type": "string" },
            "someEnum": { "${'$'}id": "CustomEnum", "type": "string", "enum": ["Texas", "Alabama", "California"] }
          }
        }
    """.trimIndent()

    @Test
    fun `generateToFiles writes each complete model to its own file`() {
        for (generator in generatorsToTest + ScalaGenerator()) {
            withTempDirectory { dir ->
                val models = generator.generateToFilesUntyped(parseJson(doc), "$dir/out")
                assertTrue(models.isNotEmpty(), generator.languageName)
                val files = listFiles("$dir/out")
                assertEquals(models.map { generator.outputFileName(it.modelName) }.sorted(), files, generator.languageName)
                for (model in models) {
                    assertEquals(model.result, readTextFile("$dir/out/${generator.outputFileName(model.modelName)}"))
                }
            }
        }
    }

    @Test
    fun `generateToPackage writes a Rust crate`() = withTempDirectory { dir ->
        val models = RustGenerator().generateToPackage(parseJson(doc), dir)
        assertEquals(listOf("custom_class.rs", "custom_enum.rs", "lib.rs"), listFiles("$dir/src"))
        assertEquals(listOf("Cargo.toml", "src"), listFiles(dir))
        val support = models.takeLast(2)
        assertEquals(listOf("CargoToml", "lib"), support.map { it.modelName })
        assertEquals(support[0].result, readTextFile("$dir/Cargo.toml"))
        assertEquals(support[1].result, readTextFile("$dir/src/lib.rs"))
    }

    @Test
    fun `generateToPackage without support files writes only the models`() = withTempDirectory { dir ->
        val models = RustGenerator().generateToPackage(parseJson(doc), dir, RustCompleteModelOptions(supportFiles = false))
        assertEquals(listOf("CustomClass", "CustomEnum"), models.map { it.modelName })
        assertEquals(listOf("src"), listFiles(dir))
    }
}

/** `generateToFiles(input, dir)` default-options overload of each language (no common supertype has it). */
private fun AbstractGenerator<*, *, *, *>.generateToFilesUntyped(input: Any?, dir: String): List<OutputModel> = when (this) {
    is GoGenerator -> generateToFiles(input, dir)
    is DartGenerator -> generateToFiles(input, dir)
    is JavaGenerator -> generateToFiles(input, dir)
    is JavaScriptGenerator -> generateToFiles(input, dir)
    is TypeScriptGenerator -> generateToFiles(input, dir)
    is CSharpGenerator -> generateToFiles(input, dir)
    is RustGenerator -> generateToFiles(input, dir)
    is PythonGenerator -> generateToFiles(input, dir)
    is KotlinGenerator -> generateToFiles(input, dir)
    is PhpGenerator -> generateToFiles(input, dir)
    is CplusplusGenerator -> generateToFiles(input, dir)
    is ScalaGenerator -> generateToFiles(input, dir)
    else -> error("unknown generator")
}
