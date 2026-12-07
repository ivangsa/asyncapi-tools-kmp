package com.asyncapi.kmp.modelina.generators.cplusplus

import com.asyncapi.kmp.modelina.constrain.TypeContext
import com.asyncapi.kmp.modelina.metamodel.ConstrainedAnyModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedArrayModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedBooleanModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedDictionaryModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedEnumModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedFloatModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedIntegerModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModelOptions
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedObjectPropertyModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedReferenceModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedStringModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedTupleModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedTupleValueModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedUnionModel
import kotlin.test.Test
import kotlin.test.assertEquals

// Port of test/generators/cplusplus/CplusplusConstrainer.spec.ts.
class CplusplusConstrainerTest {
    private val mapping = CplusplusDefaultTypeMapping
    private val options = CplusplusOptions()

    private fun <T : ConstrainedMetaModel> ctx(
        model: T,
        dependencyManager: CplusplusDependencyManager = CplusplusDependencyManager(options),
        partOfProperty: ConstrainedObjectPropertyModel? = null,
    ) = TypeContext(partOfProperty, options, model, dependencyManager)

    private fun opts() = ConstrainedMetaModelOptions()
    private fun string() = ConstrainedStringModel("test", null, opts(), "std::string")

    @Test
    fun `ObjectModel should render the constrained name as type`() {
        val model = ConstrainedObjectModel("test", null, opts(), "", LinkedHashMap())
        assertEquals("AsyncapiModels::${model.name}", mapping.Object(ctx(model)))
    }

    @Test
    fun `Reference should render the constrained name as type`() {
        val model = ConstrainedReferenceModel("test", null, opts(), "", ConstrainedAnyModel("test", null, opts(), ""))
        assertEquals("AsyncapiModels::${model.name}", mapping.Reference(ctx(model)))
    }

    @Test
    fun `Any should render type`() = assertEquals("std::any", mapping.Any(ctx(ConstrainedAnyModel("test", null, opts(), ""))))

    @Test
    fun `Float should render type`() = assertEquals("double", mapping.Float(ctx(ConstrainedFloatModel("test", null, opts(), ""))))

    @Test
    fun `Integer should render type`() = assertEquals("int", mapping.Integer(ctx(ConstrainedIntegerModel("test", null, opts(), ""))))

    @Test
    fun `String should render type`() = assertEquals("std::string", mapping.String(ctx(ConstrainedStringModel("test", null, opts(), ""))))

    @Test
    fun `Boolean should render type`() = assertEquals("bool", mapping.Boolean(ctx(ConstrainedBooleanModel("test", null, opts(), ""))))

    @Test
    fun `Tuple should render type`() {
        val model = ConstrainedTupleModel("test", null, opts(), "", mutableListOf(ConstrainedTupleValueModel(0, string())))
        assertEquals("std::tuple<std::string>", mapping.Tuple(ctx(model)))
    }

    @Test
    fun `Tuple should render multiple tuple types`() {
        val model = ConstrainedTupleModel(
            "test", null, opts(), "", mutableListOf(ConstrainedTupleValueModel(0, string()), ConstrainedTupleValueModel(1, string())),
        )
        assertEquals("std::tuple<std::string, std::string>", mapping.Tuple(ctx(model)))
    }

    @Test
    fun `Array should render type`() {
        val model = ConstrainedArrayModel("test", null, opts(), "", string())
        assertEquals("std::vector<std::string>", mapping.Array(ctx(model)))
    }

    @Test
    fun `Enum should render the constrained name as type`() {
        val model = ConstrainedEnumModel("Test", null, opts(), "", mutableListOf())
        assertEquals("AsyncapiModels::${model.name}", mapping.Enum(ctx(model)))
    }

    @Test
    fun `Union should render type`() {
        val model = ConstrainedUnionModel("test", null, opts(), "", mutableListOf(string()))
        assertEquals("std::variant<std::string>", mapping.Union(ctx(model)))
    }

    @Test
    fun `Union should render multiple types`() {
        val model = ConstrainedUnionModel("test", null, opts(), "", mutableListOf(string(), string()))
        assertEquals("std::variant<std::string, std::string>", mapping.Union(ctx(model)))
    }

    @Test
    fun `Dictionary should render type`() {
        val model = ConstrainedDictionaryModel("test", null, opts(), "", string(), string())
        assertEquals("std::map<std::string, std::string>", mapping.Dictionary(ctx(model)))
    }

    @Test
    fun `optional property types are wrapped in std optional with its include`() {
        val owner = ConstrainedObjectModel("owner", null, opts(), "", LinkedHashMap())
        val dependencyManager = CplusplusDependencyManager(options)
        val optional = ConstrainedObjectPropertyModel("p", "p", false, string())
        assertEquals("std::optional<std::string>", mapping.String(ctx(ConstrainedStringModel("test", null, opts(), ""), dependencyManager, optional)))
        val required = ConstrainedObjectPropertyModel("p", "p", true, string())
        assertEquals("AsyncapiModels::owner", mapping.Object(ctx(owner, dependencyManager, required)))
        assertEquals(listOf("#include <string>", "#include <optional>"), dependencyManager.dependencies)
    }

    @Test
    fun `the namespace option prefixes model types`() {
        val model = ConstrainedObjectModel("test", null, opts(), "", LinkedHashMap())
        val custom = CplusplusOptions(namespace = "Custom")
        assertEquals("Custom::test", mapping.Object(TypeContext(null, custom, model, CplusplusDependencyManager(custom))))
    }
}
