package com.asyncapi.kmp.modelina.generators

import com.asyncapi.kmp.modelina.constrain.ConstrainContext
import com.asyncapi.kmp.modelina.constrain.constrainMetaModel
import com.asyncapi.kmp.modelina.interpreter.obj
import com.asyncapi.kmp.modelina.metamodel.AnyModel
import com.asyncapi.kmp.modelina.metamodel.InputMetaModel
import com.asyncapi.kmp.modelina.metamodel.MetaModel
import com.asyncapi.kmp.modelina.metamodel.MetaModelOptions
import com.asyncapi.kmp.modelina.metamodel.ObjectModel
import com.asyncapi.kmp.modelina.metamodel.ProcessorOptions
import com.asyncapi.kmp.modelina.metamodel.StringModel
import com.asyncapi.kmp.modelina.metamodel.UnionModel
import com.asyncapi.kmp.modelina.render.AbstractDependencyManager
import com.asyncapi.kmp.modelina.testing.MockLogger
import com.asyncapi.kmp.modelina.testing.TestCommonPreset
import com.asyncapi.kmp.modelina.testing.TestGenerator
import com.asyncapi.kmp.modelina.testing.TestOptions
import com.asyncapi.kmp.modelina.testing.TestPreset
import com.asyncapi.kmp.modelina.testing.mockedConstraints
import com.asyncapi.kmp.modelina.testing.mockedTypeMapping
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNotSame
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

// Port of test/generators/AbstractGenerator.spec.ts. `getPresets()` (PresetWithOptions pair) -> `presetsFor`
// (D21: presets with options are factories). New: parents/implementedBy, dependency managers, logger, `$ref` entry.
class AbstractGeneratorTest {
    private val generator = TestGenerator()

    private fun inputWithAnyModel() = InputMetaModel().apply {
        val model = AnyModel("test", null, MetaModelOptions())
        models[model.name] = model
    }

    /** Real constrainer (mocked type mapping/constraints): keeps model kinds, names and types. */
    private fun realConstrainer(model: MetaModel, dependencyManager: AbstractDependencyManager) =
        constrainMetaModel(
            mockedTypeMapping,
            mockedConstraints,
            ConstrainContext<Any?, MetaModel, AbstractDependencyManager?>(
                metaModel = model,
                constrainedName = "",
                options = null,
                dependencyManager = dependencyManager,
            ),
        )

    @Test
    fun `generate() should return OutputModels`() {
        val outputModels = generator.generate(inputWithAnyModel())
        assertEquals("test", outputModels[0].result)
        assertEquals("TestName", outputModels[0].modelName)
    }

    @Test
    fun `generateCompleteModels() should return OutputModels`() {
        val outputModels = generator.generateCompleteModels(inputWithAnyModel(), Unit)
        assertEquals("test", outputModels[0].result)
        assertEquals("TestName", outputModels[0].modelName)
    }

    @Test
    fun `generate() should process InputMetaModel instance`() {
        val input = inputWithAnyModel()
        val outputModels = generator.generate(input)
        assertEquals("test", outputModels[0].result)
        assertEquals("TestName", outputModels[0].modelName)
        assertSame(input, outputModels[0].inputModel)
    }

    @Test
    fun `generateCompleteModels() should process InputMetaModel instance`() {
        val input = inputWithAnyModel()
        val outputModels = generator.generateCompleteModels(input, Unit)
        assertEquals("test", outputModels[0].result)
        assertEquals("TestName", outputModels[0].modelName)
        assertSame(input, outputModels[0].inputModel)
    }

    @Test
    fun `should process function return InputMetaModel`() {
        val inputModel = generator.process(obj("type" to "string", "\$id" to "test"))
        assertEquals(1, inputModel.models.size)
        assertEquals(
            mapOf("\$id" to "test", "type" to "string", "x-modelgen-inferred-name" to "root"),
            inputModel.models.values.first().originalInput,
        )
    }

    @Test
    fun `should render function return renderer model`() {
        val inputModel = generator.process(obj("type" to "string", "\$id" to "SomeModel"))
        val constrained = generator.constrainToMetaModel(inputModel.models.values.first(), AbstractDependencyManager())
        val rendered = generator.render(constrained, inputModel)
        assertEquals("SomeModel", rendered.result)
        assertEquals("TestName", rendered.renderedName)
        assertEquals(emptyList(), rendered.dependencies)
    }

    @Test
    fun `getPresets()`() {
        val default = TestCommonPreset()
        val custom = TestCommonPreset()
        val newGenerator = TestGenerator(
            TestOptions(
                defaultPreset = TestPreset(type = default),
                presets = listOf(TestPreset(other = TestCommonPreset()), TestPreset(type = custom)),
            ),
        )
        val presets = newGenerator.presetsFor { it.type }
        assertEquals(2, presets.size)
        assertSame(default, presets[0])
        assertSame(custom, presets[1])
    }

    @Test
    fun `generate() renders union models first and sets parents`() {
        val member = StringModel("member", null, MetaModelOptions())
        val union = UnionModel("union", null, MetaModelOptions(), mutableListOf(member))
        val input = InputMetaModel().apply {
            models[member.name] = member
            models[union.name] = union
        }
        val outputModels = TestGenerator(constrain = ::realConstrainer).generate(input)
        assertEquals(listOf("union", "member"), outputModels.map { it.result })
        val parents = outputModels[1].model.options.parents
        assertEquals(1, parents?.size)
        assertSame(outputModels[0].model, parents!![0])
        assertNull(outputModels[0].model.options.parents)
    }

    @Test
    fun `generate() sets implementedBy on extended models`() {
        val base = ObjectModel("Base", null, MetaModelOptions(), linkedMapOf())
        val child = ObjectModel("Child", null, MetaModelOptions(extend = mutableListOf(base)), linkedMapOf())
        val input = InputMetaModel().apply {
            models[base.name] = base
            models[child.name] = child
        }
        val outputModels = TestGenerator(constrain = ::realConstrainer).generate(input)
        val implementedBy = outputModels[0].model.options.implementedBy
        assertEquals(1, implementedBy?.size)
        assertSame(outputModels[1].model, implementedBy!![0])
    }

    @Test
    fun `generate() fails when an extended model is not generated`() {
        val base = ObjectModel("Base", null, MetaModelOptions(), linkedMapOf())
        val child = ObjectModel("Child", null, MetaModelOptions(extend = mutableListOf(base)), linkedMapOf())
        val input = InputMetaModel().apply { models[child.name] = child }
        val e = assertFailsWith<IllegalStateException> { TestGenerator(constrain = ::realConstrainer).generate(input) }
        assertEquals("Could not find the model Base to extend in the constrained models", e.message)
    }

    @Test
    fun `dependency manager - one per model by default, shared when the factory returns one instance`() {
        val input = InputMetaModel().apply {
            models["a"] = AnyModel("a", null, MetaModelOptions())
            models["b"] = AnyModel("b", null, MetaModelOptions())
        }
        val seen = mutableListOf<AbstractDependencyManager>()
        TestGenerator(constrain = { m, dm -> seen += dm; realConstrainer(m, dm) }).generate(input)
        assertNotSame(seen[0], seen[1])

        val shared = AbstractDependencyManager()
        seen.clear()
        TestGenerator(TestOptions(dependencyManager = { shared }), constrain = { m, dm -> seen += dm; realConstrainer(m, dm) })
            .generate(input)
        assertTrue(seen.all { it === shared } && seen.size == 2)
    }

    @Test
    fun `generator logger is passed to the processor`() {
        val logger = MockLogger()
        TestGenerator(TestOptions(logger = logger)).process(obj("type" to "string", "\$id" to "test"))
        assertTrue(logger.debugMock.calls.isNotEmpty())

        val processorLogger = MockLogger()
        val generatorLogger = MockLogger()
        TestGenerator(TestOptions(logger = generatorLogger, processorOptions = ProcessorOptions(logger = processorLogger)))
            .process(obj("type" to "string", "\$id" to "test"))
        assertTrue(processorLogger.debugMock.calls.isNotEmpty())
        generatorLogger.debugMock.assertCalledTimes(0)
    }

    @Test
    fun `generateResolvingRefs() resolves JSON Schema refs`() = runTest {
        val schema = obj(
            "\$id" to "Root",
            "type" to "object",
            "properties" to obj("a" to obj("\$ref" to "#/definitions/A")),
            "definitions" to obj("A" to obj("type" to "string")),
        )
        val outputModels = generator.generateResolvingRefs(schema)
        assertTrue(outputModels.isNotEmpty())
        assertEquals("Root", outputModels[0].result)
    }
}
