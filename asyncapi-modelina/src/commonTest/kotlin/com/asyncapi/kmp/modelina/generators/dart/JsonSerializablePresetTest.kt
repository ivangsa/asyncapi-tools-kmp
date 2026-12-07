package com.asyncapi.kmp.modelina.generators.dart

import com.asyncapi.kmp.modelina.metamodel.ConstrainedFloatModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModelOptions
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectPropertyModel
import com.asyncapi.kmp.modelina.metamodel.InputMetaModel
import com.asyncapi.kmp.modelina.testing.SnapFile
import com.asyncapi.kmp.modelina.testing.assertMatchesSnapshot
import com.asyncapi.kmp.modelina.testing.parseJson
import kotlin.test.Test
import kotlin.test.assertEquals

// Port of test/generators/dart/presets/JsonPreset.spec.ts (`generator.renderClass` -> `render`).
class JsonSerializablePresetTest {
    private val snap = SnapFile.upstream("generators/dart/presets/__snapshots__/JsonPreset.spec.ts.snap")
    private val options = DartOptions(presets = listOf(dartJsonSerializablePreset()))
    private val generator = DartGenerator(options)

    @Test
    fun `should render json annotations`() {
        val model = ConstrainedObjectModel("Clazz", null, ConstrainedMetaModelOptions(), "Clazz", LinkedHashMap())
        for ((name, unconstrained) in listOf("minNumberProp" to "min_number_prop", "maxNumberProp" to "max_number_prop")) {
            model.properties[name] = ConstrainedObjectPropertyModel(
                name, unconstrained, false, ConstrainedFloatModel(name, null, ConstrainedMetaModelOptions(), "double"),
            )
        }
        val classModel = generator.render(model, InputMetaModel(), DartDependencyManager(options))
        assertMatchesSnapshot(snap, "DART_JSON_PRESET should render json annotations 1", classModel.result)
        assertEquals(
            listOf("import 'package:json_annotation/json_annotation.dart';", "part 'clazz.g.dart';", "@JsonSerializable()"),
            classModel.dependencies,
        )
    }

    @Test
    fun `renders json annotations for enums`() {
        val models = generator.generate(parseJson("""{ "${'$'}id": "MyEnum", "enum": ["a", "b"] }"""))
        assertEquals(
            listOf("import 'package:json_annotation/json_annotation.dart';", "part 'my_enum.g.dart';", "@JsonEnum(alwaysCreate:true)"),
            models[0].dependencies,
        )
    }
}
