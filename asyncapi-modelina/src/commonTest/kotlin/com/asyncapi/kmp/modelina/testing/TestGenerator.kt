package com.asyncapi.kmp.modelina.testing

import com.asyncapi.kmp.modelina.generators.AbstractGenerator
import com.asyncapi.kmp.modelina.generators.CommonGeneratorOptions
import com.asyncapi.kmp.modelina.generators.Indentation
import com.asyncapi.kmp.modelina.metamodel.ConstrainedAnyModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModelOptions
import com.asyncapi.kmp.modelina.metamodel.InputMetaModel
import com.asyncapi.kmp.modelina.metamodel.MetaModel
import com.asyncapi.kmp.modelina.metamodel.ProcessorOptions
import com.asyncapi.kmp.modelina.metamodel.RenderOutput
import com.asyncapi.kmp.modelina.render.AbstractDependencyManager
import com.asyncapi.kmp.modelina.render.AbstractRenderer
import com.asyncapi.kmp.modelina.render.CommonPreset
import com.asyncapi.kmp.modelina.render.PresetArgs
import com.asyncapi.kmp.modelina.render.PresetHook
import com.asyncapi.kmp.modelina.util.ModelLogger

// Port of test/TestUtils/TestGenerator.ts + TestRenderers.ts (`TestRenderer`; Mock*Renderer come with their languages).

internal typealias TestHook = PresetHook<PresetArgs<TestRenderer, ConstrainedMetaModel>>

/** Preset group of [TestRenderer]; [test] = upstream's arbitrary `runPreset('test')` hook. */
internal data class TestCommonPreset(
    override val self: TestHook? = null,
    override val additionalContent: TestHook? = null,
    val test: TestHook? = null,
) : CommonPreset<TestRenderer, ConstrainedMetaModel>

internal data class TestPreset(val type: TestCommonPreset? = null, val other: TestCommonPreset? = null)

internal data class TestOptions(
    override val indentation: Indentation = Indentation(),
    override val defaultPreset: TestPreset = TestPreset(),
    override val presets: List<TestPreset> = emptyList(),
    override val processorOptions: ProcessorOptions = ProcessorOptions(),
    override val dependencyManager: (() -> AbstractDependencyManager)? = null,
    override val logger: ModelLogger = ModelLogger.NONE,
) : CommonGeneratorOptions<TestPreset, AbstractDependencyManager>

private fun anyConstrainer(model: MetaModel, dependencyManager: AbstractDependencyManager): ConstrainedMetaModel =
    ConstrainedAnyModel(model.name, null, ConstrainedMetaModelOptions(), "")

/** Renders the model name; [constrain] defaults to upstream's "everything is an any model". */
internal class TestGenerator(
    options: TestOptions = TestOptions(),
    private val constrain: (MetaModel, AbstractDependencyManager) -> ConstrainedMetaModel = ::anyConstrainer,
) : AbstractGenerator<TestOptions, TestPreset, AbstractDependencyManager, Unit>("TestGenerator", options) {
    override fun render(
        model: ConstrainedMetaModel,
        inputModel: InputMetaModel,
        dependencyManager: AbstractDependencyManager,
    ): RenderOutput = RenderOutput(result = model.name.ifEmpty { "rendered content" }, renderedName = "TestName")

    override fun renderCompleteModel(
        model: ConstrainedMetaModel,
        inputModel: InputMetaModel,
        completeOptions: Unit,
        dependencyManager: AbstractDependencyManager,
    ): RenderOutput = RenderOutput(result = model.name.ifEmpty { "rendered complete content" }, renderedName = "TestName")

    override fun constrainToMetaModel(model: MetaModel, dependencyManager: AbstractDependencyManager): ConstrainedMetaModel =
        constrain(model, dependencyManager)

    override fun splitMetaModel(model: MetaModel): List<MetaModel> = listOf(model)

    override fun defaultDependencyManager(): AbstractDependencyManager = AbstractDependencyManager()

    override fun outputFileName(modelName: String): String = "$modelName.test"
}

internal class TestRenderer(
    presets: List<TestCommonPreset> = emptyList(),
    options: TestOptions = TestOptions(),
) : AbstractRenderer<TestOptions, TestRenderer, TestCommonPreset, ConstrainedMetaModel>(
    options,
    presets,
    ConstrainedAnyModel("", null, ConstrainedMetaModelOptions(), ""),
    InputMetaModel(),
) {
    fun runTestPreset(): String = runPreset({ it.test }) { PresetArgs(model, inputModel, renderer, it) }
}
