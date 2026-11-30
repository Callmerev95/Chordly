package com.chordly

import com.chordly.auth.AccountTransition
import com.chordly.auth.AccountTransitionRules
import com.chordly.auth.AccountTransitionStep
import com.chordly.auth.detachOldAccount
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class AccountTransitionRulesTest {

    @Test
    fun `no transition is complete`() {
        assertTrue(AccountTransitionRules.isComplete(null, "acct1"))
    }

    @Test
    fun `transition is complete once the target is active`() {
        val t = AccountTransition("a", "b", 1L)
        assertTrue(AccountTransitionRules.isComplete(t, "b"))
        assertFalse(AccountTransitionRules.isComplete(t, "a"))
    }

    @Test
    fun `recoverable only when the target still exists`() {
        val t = AccountTransition("a", "b", 1L)
        assertTrue(AccountTransitionRules.isRecoverable(t, setOf("a", "b")))
        assertFalse(AccountTransitionRules.isRecoverable(t, setOf("a")))
    }

    @Test
    fun `rollback target is the source when the target vanished`() {
        val t = AccountTransition("a", "b", 1L)
        assertEquals("a", AccountTransitionRules.rollbackTarget(t, setOf("a")))
        assertNull(AccountTransitionRules.rollbackTarget(t, setOf("a", "b")))
    }

    @Test
    fun `clear only when the target became active`() {
        val t = AccountTransition("a", "b", 1L)
        assertTrue(AccountTransitionRules.shouldClear(t, "b"))
        assertFalse(AccountTransitionRules.shouldClear(t, "a"))
    }

    @Test
    fun `target without a profile cannot start a transition`() {
        assertFalse(AccountTransitionRules.canStart("a", 0))
        assertFalse(AccountTransitionRules.canStart(null, 1))
        assertFalse(AccountTransitionRules.canStart(" ", 1))
        assertTrue(AccountTransitionRules.canStart("a", 1))
    }

    @Test
    fun `party is released before any other old state is detached`() = runBlocking {
        val calls = mutableListOf<String>()
        detachOldAccount(
            from = "a",
            to = "b",
            leaveParty = { calls += "party" },
            purgeListener = { calls += "cache" },
            clearState = { calls += "state" },
            detachWebView = { calls += "webview" },
        )
        assertEquals(listOf("party", "cache", "state", "webview"), calls)
        assertEquals(AccountTransitionStep.RELEASE_PARTY, AccountTransitionRules.releaseSteps.first())
    }

    @Test
    fun `no old state is detached without an old account`() = runBlocking {
        val calls = mutableListOf<String>()
        detachOldAccount(
            from = null,
            to = "b",
            leaveParty = { calls += "party" },
            purgeListener = { calls += "cache" },
            clearState = { calls += "state" },
            detachWebView = { calls += "webview" },
        )
        assertTrue(calls.isEmpty())
        assertFalse(AccountTransitionRules.shouldReleaseParty(null, "b"))
        assertFalse(AccountTransitionRules.shouldReleaseParty("a", "a"))
        assertTrue(AccountTransitionRules.shouldReleaseParty("a", "b"))
    }
}
