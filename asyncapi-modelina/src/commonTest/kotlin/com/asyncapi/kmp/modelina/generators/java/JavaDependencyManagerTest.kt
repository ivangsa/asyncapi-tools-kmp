package com.asyncapi.kmp.modelina.generators.java

import com.asyncapi.kmp.modelina.metamodel.ConstrainedMetaModelOptions
import com.asyncapi.kmp.modelina.metamodel.ConstrainedStringModel
import kotlin.test.Test
import kotlin.test.assertEquals

// Port of test/generators/java/JavaDependencyManager.spec.ts.
class JavaDependencyManagerTest {
    @Test
    fun `renderAllModelDependencies should render models added with addModelDependency`() {
        val dependencyManager = JavaDependencyManager(JavaOptions())
        dependencyManager.addModelDependency(ConstrainedStringModel("testString", null, ConstrainedMetaModelOptions(), "String"))
        assertEquals(
            "import testPackage.testString;",
            dependencyManager.renderAllModelDependencies(
                ConstrainedStringModel("", null, ConstrainedMetaModelOptions(), "String"),
                "testPackage",
            ),
        )
    }
}
