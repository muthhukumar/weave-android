package com.muthukumar.weave.catalog.flows

import androidx.activity.BackEventCompat
import androidx.activity.ComponentActivity
import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import com.muthukumar.weave.catalog.flows.fake.OfflineSyncState
import com.muthukumar.weave.catalog.flows.fake.SettingsSafetyState
import com.muthukumar.weave.catalog.setWeaveContent
import com.muthukumar.weave.testing.weaveFrames
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** What the review of the first two flows found: each test failed on the flow as it was handed in. */
@RunWith(RobolectricTestRunner::class)
class FlowsReviewTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val noon: Instant = Instant.parse("2026-12-15T12:00:00Z")

    private fun OfflineSyncState.edit(id: Int, body: String) {
        beginEdit(id)
        requestSave("Title $id", body)
        finishSave()
    }

    private fun OfflineSyncState.savedAndRestored(): OfflineSyncState {
        val saver = OfflineSyncState.saver { noon }
        val saved = with(saver) { SaverScope { true }.save(this@savedAndRestored) }
        return saver.restore(saved!!)!!
    }

    @Test
    fun anEditSavedWhileASyncRunsIsNotCalledSynced() {
        val state = OfflineSyncState { noon }
        state.failNextSync = false
        state.edit(1, "first")
        assertTrue(state.syncing)
        state.edit(2, "second, saved while the first is on its way")
        state.edit(1, "first, changed again on its way")
        state.finishSync()
        assertEquals(2, state.pendingCount)
        assertTrue("what is left goes out by itself", state.syncing)
        state.finishSync()
        assertEquals(0, state.pendingCount)
    }

    @Test
    fun theNextSyncAfterAnEditOnItsWayReallyRuns() {
        val state = OfflineSyncState { noon }
        state.failNextSync = false
        compose.setWeaveContent(reduceMotion = true) { OfflineSyncFlow(state = state, syncDelayMillis = 1_000) }
        compose.runOnIdle {
            state.edit(1, "first")
            state.edit(2, "second")
        }
        repeat(3) {
            compose.waitForIdle()
            compose.mainClock.advanceTimeBy(1_500)
        }
        compose.waitForIdle()
        assertFalse(state.syncing)
        assertEquals(0, state.pendingCount)
    }

    @Test
    fun turningThePhoneInTheMiddleOfASyncGoesOnWithIt() {
        val state = OfflineSyncState { noon }
        state.edit(1, "first")
        assertTrue(state.syncing)
        assertTrue(state.savedAndRestored().syncing)
    }

    @Test
    fun theClockOfTheAppSurvivesARotation() {
        val restored = OfflineSyncState { noon }.savedAndRestored()
        restored.showRateLimited(30_000)
        assertEquals(noon.plusMillis(30_000), restored.retryAt)
    }

    @Test
    fun aBackGestureOnTheLockScreenNeverShowsTheSettings() {
        val state = SettingsSafetyState()
        state.setAppLock(true)
        state.lockNow()
        compose.setWeaveContent { SettingsSafetyFlow(state = state) }
        compose.waitForIdle()
        val back = compose.activity.onBackPressedDispatcher
        compose.mainClock.autoAdvance = false
        fun event(progress: Float) = BackEventCompat(0f, 0f, progress, BackEventCompat.EDGE_LEFT)
        compose.runOnUiThread { back.dispatchOnBackStarted(event(0f)) }
        compose.weaveFrames(3) { }
        compose.runOnUiThread { back.dispatchOnBackProgressed(event(0.5f)) }
        compose.weaveFrames(5) { }
        compose.onNodeWithText("Locked").assertExists()
        compose.onNodeWithText("App lock").assertDoesNotExist()
    }

    @Test
    fun withoutAWayOutTheFirstScreenHasNoBackButtonAndLeavesBackToTheApp() {
        compose.setWeaveContent(reduceMotion = true) { SettingsSafetyFlow() }
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Back").assertDoesNotExist()
        assertFalse(compose.activity.onBackPressedDispatcher.hasEnabledCallbacks())
    }
}
