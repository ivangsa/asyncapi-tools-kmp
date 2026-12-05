package com.asyncapi.kmp.modelina.constrain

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
import com.asyncapi.kmp.modelina.metamodel.ConstrainedReferenceModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedStringModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedTupleModel
import com.asyncapi.kmp.modelina.metamodel.ConstrainedUnionModel
import com.asyncapi.kmp.modelina.render.AbstractDependencyManager
import kotlin.test.Test
import kotlin.test.assertEquals

// Port of test/helpers/TypeHelpers.spec.ts.
// Upstream constructs models with the pre-options constructor shape (`('', undefined, '')`); here with empty options.
class TypeHelpersTest {
    // describe('TypeHelpers') > describe('getTypeFromMapping')
    private val typeMapping: TypeMapping<Any?, AbstractDependencyManager?> = TypeMapping(
        Object = { "test" },
        Reference = { "test" },
        Any = { "test" },
        Float = { "test" },
        Integer = { "test" },
        String = { "test" },
        Boolean = { "test" },
        Tuple = { "test" },
        Array = { "test" },
        Enum = { "test" },
        Union = { "test" },
        Dictionary = { "test" },
    )

    private fun opts() = ConstrainedMetaModelOptions()

    private val modelsToCheck: List<ConstrainedMetaModel> = listOf(
        ConstrainedObjectModel("", null, opts(), "", LinkedHashMap()),
        ConstrainedReferenceModel("", null, opts(), "", ConstrainedAnyModel("", null, opts(), "")),
        ConstrainedAnyModel("", null, opts(), ""),
        ConstrainedFloatModel("", null, opts(), ""),
        ConstrainedIntegerModel("", null, opts(), ""),
        ConstrainedStringModel("", null, opts(), ""),
        ConstrainedBooleanModel("", null, opts(), ""),
        ConstrainedTupleModel("", null, opts(), "", mutableListOf()),
        ConstrainedArrayModel("", null, opts(), "", ConstrainedAnyModel("", null, opts(), "")),
        ConstrainedEnumModel("", null, opts(), "", mutableListOf()),
        ConstrainedUnionModel("", null, opts(), "", mutableListOf()),
        ConstrainedDictionaryModel(
            "",
            null,
            opts(),
            "",
            ConstrainedAnyModel("", null, opts(), ""),
            ConstrainedAnyModel("", null, opts(), ""),
        ),
    )

    // test.each(modelsToCheck)
    @Test
    fun `should return type from mapping`() {
        for (constrainedModel in modelsToCheck) {
            val foundType = getTypeFromMapping(
                typeMapping,
                TypeContext(constrainedModel = constrainedModel, options = emptyMap<String, Any?>(), dependencyManager = null),
            )
            assertEquals("test", foundType, constrainedModel::class.simpleName)
        }
    }
}
