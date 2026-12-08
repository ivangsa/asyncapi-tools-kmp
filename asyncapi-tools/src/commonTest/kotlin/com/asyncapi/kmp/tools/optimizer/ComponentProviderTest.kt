package com.asyncapi.kmp.tools.optimizer

import com.asyncapi.kmp.parser.AsyncApiParser
import com.asyncapi.kmp.tools.optimizer.internal.getOptimizableComponents
import com.asyncapi.kmp.tools.optimizer.internal.isInComponents
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** Upstream: packages/optimizer/test/ComponentProvider.spec.ts */
class ComponentProviderTest {

    @Test
    fun `should not contain any component from components section`() = runTest {
        val root = AsyncApiParser.fromText(asyncapiYAMLWithoutComponents).dereference().getDocument().effectiveRoot
        for (group in getOptimizableComponents(root)) {
            for (component in group.components) {
                assertFalse(isInComponents(component), component.path)
            }
        }
    }

    @Test
    fun `should contain some components from components section`() = runTest {
        val root = AsyncApiParser.fromText(inputYAML).dereference().getDocument().effectiveRoot
        var inComponents = 0
        for (group in getOptimizableComponents(root)) {
            for (component in group.components) {
                if (isInComponents(component)) inComponents++
            }
        }
        assertTrue(inComponents > 0)
    }
}
