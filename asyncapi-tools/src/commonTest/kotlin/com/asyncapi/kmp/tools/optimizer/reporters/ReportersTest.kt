package com.asyncapi.kmp.tools.optimizer.reporters

import com.asyncapi.kmp.parser.AsyncApiParser
import com.asyncapi.kmp.tools.optimizer.Action
import com.asyncapi.kmp.tools.optimizer.ReportElement
import com.asyncapi.kmp.tools.optimizer.inputYAML
import com.asyncapi.kmp.tools.optimizer.internal.getOptimizableComponents
import com.asyncapi.kmp.tools.optimizer.internal.moveAllToComponents
import com.asyncapi.kmp.tools.optimizer.internal.moveDuplicatesToComponents
import com.asyncapi.kmp.tools.optimizer.internal.removeComponents
import com.asyncapi.kmp.tools.optimizer.internal.reuseComponents
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

/** Upstream: packages/optimizer/test/reporters/Reporters.spec.ts */
class ReportersTest {

    private suspend fun components() =
        getOptimizableComponents(AsyncApiParser.fromText(inputYAML).dereference().getDocument().effectiveRoot)

    @Test
    fun `moveAllToComponents should contain the correct optimizations`() = runTest {
        val report = moveAllToComponents(components()).toPublic()
        assertEquals("moveAllToComponents", report.type)
        assertEquals(moveAllExpected, report.elements)
    }

    @Test
    fun `moveDuplicatesToComponents should contain the correct optimizations`() = runTest {
        val report = moveDuplicatesToComponents(components()).toPublic()
        assertEquals("moveDuplicatesToComponents", report.type)
        assertEquals(moveDupExpected, report.elements)
    }

    @Test
    fun `RemoveComponents should contain the correct optimizations`() = runTest {
        val report = removeComponents(components()).toPublic()
        assertEquals("removeComponents", report.type)
        assertEquals(removeExpected, report.elements)
    }

    @Test
    fun `ReuseComponents should contain the correct optimizations`() = runTest {
        val report = reuseComponents(components()).toPublic()
        assertEquals("reuseComponents", report.type)
        assertEquals(reuseExpected, report.elements)
    }
}

private fun el(path: String, action: String, target: String? = null) =
    ReportElement(path, Action.fromId(action), target)

private val moveAllExpected = listOf(
    el("channels.withDuplicatedMessage1.messages.duped1", "move", "components.messages.duped1"),
    el("channels.withDuplicatedMessage2.messages.duped2", "move", "components.messages.duped2"),
    el("channels.withFullFormMessage.messages.canBeReused", "move", "components.messages.canBeReused"),
    el("channels.withDuplicatedMessage1", "move", "components.channels.withDuplicatedMessage1FromXOrigin"),
    el("channels.withDuplicatedMessage2", "move", "components.channels.withDuplicatedMessage2"),
    el("channels.withFullFormMessage", "move", "components.channels.withFullFormMessage"),
    el("channels.UserSignedUp1", "move", "components.channels.UserSignedUp1"),
    el("channels.UserSignedUp2", "move", "components.channels.UserSignedUp2"),
    el("channels.deleteAccount", "move", "components.channels.deleteAccount"),
    el("channels.withDuplicatedMessage1.messages.duped1.payload", "move", "components.schemas.payload"),
    el("channels.withDuplicatedMessage2.messages.duped2.payload", "move", "components.schemas.payload"),
    el("channels.UserSignedUp1.messages.myMessage.payload", "move", "components.schemas.payload"),
    el("channels.UserSignedUp1.messages.myMessage.payload.properties.displayName", "move", "components.schemas.displayName"),
    el("channels.UserSignedUp1.messages.myMessage.payload.properties.email", "move", "components.schemas.email"),
    el("channels.deleteAccount.messages.deleteUser.payload", "move", "components.schemas.payload"),
    el("operations.user/deleteAccount.subscribe", "move", "components.operations.user/deleteAccount.subscribe"),
)

private val moveDupExpected = listOf(
    el("channels.withDuplicatedMessage1.messages.duped1", "move", "components.messages.duped1"),
    el("channels.withDuplicatedMessage2.messages.duped2", "reuse", "components.messages.duped1"),
    el("channels.UserSignedUp1", "move", "components.channels.UserSignedUp1"),
    el("channels.UserSignedUp2", "reuse", "components.channels.UserSignedUp1"),
    el("channels.withDuplicatedMessage1.messages.duped1.payload", "move", "components.schemas.payload"),
    el("channels.withDuplicatedMessage2.messages.duped2.payload", "reuse", "components.schemas.payload"),
)

private val removeExpected = listOf(
    el("components.messages.unUsedMessage", "remove"),
    el("components.channels.unUsedChannel", "remove"),
    el("components.schemas.canBeReused", "remove"),
)

private val reuseExpected = listOf(
    el("channels.withFullFormMessage.messages.canBeReused.payload", "reuse", "components.schemas.canBeReused"),
)
