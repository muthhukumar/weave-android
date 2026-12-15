package com.muthukumar.weave.catalog.flows

import androidx.activity.ComponentActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.catalog.TestThemes
import com.muthukumar.weave.catalog.setWeaveContent
import com.muthukumar.weave.catalog.weaveRenderCheck
import com.muthukumar.weave.catalog.flows.fake.OfflineSyncState
import com.muthukumar.weave.testing.WeaveTestWidth
import androidx.compose.runtime.snapshots.Snapshot
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveFrames
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.testing.weaveWindowSnapshot
import java.io.File
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TestName
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** F11 Offline and sync: the whole journey by the words on screen, plus its pictures. */
@RunWith(RobolectricTestRunner::class)
class OfflineSyncFlowTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val testName = TestName()

    /**
     * The catalog module has no Roborazzi plugin yet (a shared-file request in the done report), so a plain
     * test run would capture nothing. A picture test records only while its own pictures are missing; with
     * them present the same properties verify them, pixel for pixel. Delete a picture's file (or its folder)
     * and run its test again to re-record after an intentional look change.
     */
    @Before
    fun roborazziRecordOrCompare() {
        val root = File("src/test/snapshots/OfflineSyncFlow")
        val goldens: List<File> = when (testName.methodName) {
            "notesScreenInEveryTheme" -> root.walkTopDown().filter { it.isFile && it.name.contains("_font") && !it.name.contains("_tablet") }.toList()
            "notesScreenOnATablet" -> root.walkTopDown().filter { it.isFile && it.name.contains("_tablet") }.toList()
            "offlineNotesPictures" -> File(root, "offline").walkTopDown().filter { it.isFile }.toList()
            "pendingNotesPictures" -> File(root, "pending").walkTopDown().filter { it.isFile }.toList()
            "failedSyncPictures" -> File(root, "failed").walkTopDown().filter { it.isFile }.toList()
            "emptyCachePictures" -> File(root, "emptyCache").walkTopDown().filter { it.isFile }.toList()
            "rateLimitedPictures" -> File(root, "rateLimited").walkTopDown().filter { it.isFile }.toList()
            "editFormPictures" -> File(root, "editForm").walkTopDown().filter { it.isFile }.toList()
            else -> return
        }
        val record = goldens.isEmpty()
        System.setProperty("roborazzi.test.record", record.toString())
        System.setProperty("roborazzi.test.compare", (!record).toString())
    }

    private fun pressBack() {
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
    }

    private fun openMenu() {
        compose.onNodeWithContentDescription("More actions").performClick()
        compose.waitForIdle()
    }

    private fun editFirstNoteWithBody(body: String) {
        compose.onNodeWithText("Chai with Ananya").performClick()
        compose.waitForIdle()
        val formBody = compose.onNode(hasText("Ask Ananya about the Mysore trip photos") and hasSetTextAction() and hasAnyAncestor(isDialog()))
        formBody.performTextReplacement(body)
        compose.waitForIdle()
        compose.onNodeWithText("Save").performClick()
        compose.waitForIdle()
    }

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { OfflineSyncFlow() }

    @Test
    fun theWholeJourneyOfflineEditFailOnceRetryAndSync() {
        val state = OfflineSyncState(now = { Instant.parse("2026-12-15T10:00:00Z") })
        compose.setWeaveContent(reduceMotion = true) {
            OfflineSyncFlow(state = state, syncDelayMillis = 0, saveDelayMillis = 0, rateLimitMillis = 0)
        }
        compose.waitForIdle()
        compose.onNodeWithText("Chai with Ananya").assertExists()
        compose.onNode(hasText("Synced", substring = true)).assertExists()
        compose.assertWeaveA11y()

        openMenu()
        compose.onNodeWithText("Go offline").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("You're offline").assertExists()
        compose.onNode(hasText("Showing saved items", substring = true)).assertExists()
        compose.onNode(hasText("Offline", substring = true)).assertExists()
        compose.onNode(hasText("Edited 12m ago", substring = true)).assertExists()
        compose.assertWeaveA11y()

        editFirstNoteWithBody("Ask Ananya about the Mysore photos, and the train home")
        compose.onNode(hasText("Ask Ananya about the Mysore photos, and the train home", substring = true)).assertExists()
        compose.onNodeWithText("1 pending").assertExists()
        assertEquals(1, state.pendingCount)
        compose.assertWeaveA11y()

        compose.onNodeWithText("Electricity bill ₹1,240").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Edit note").assertExists()
        compose.assertWeaveA11y()
        val billBody = compose.onNode(hasSetTextAction() and hasAnyAncestor(isDialog()) and hasText("TNEB due 28 Dec · pay from the UPI app"))
        billBody.performTextReplacement("TNEB due 28 Dec · paid ₹1,240 on 98765 43210")
        compose.onNodeWithText("Save").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("2 pending").assertExists()
        assertEquals(2, state.pendingCount)

        openMenu()
        compose.onNodeWithText("Go online").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Sync failed · Retry").assertExists()
        assertTrue(state.syncFailed)
        assertEquals(2, state.pendingCount)
        compose.assertWeaveA11y()

        compose.onNodeWithText("Sync failed · Retry").performClick()
        compose.waitForIdle()
        assertFalse(state.syncFailed)
        assertEquals(0, state.pendingCount)
        compose.onNode(hasText("Synced", substring = true)).assertExists()
        compose.assertWeaveA11y()
    }

    @Test
    fun twoQuickTapsOnSaveSaveOnce() {
        val state = OfflineSyncState()
        compose.setWeaveContent(reduceMotion = true) {
            OfflineSyncFlow(state = state, syncDelayMillis = 0, saveDelayMillis = 0)
        }
        compose.waitForIdle()
        openMenu()
        compose.onNodeWithText("Go offline").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Chai with Ananya").performClick()
        compose.waitForIdle()
        val formBody = compose.onNode(hasText("Ask Ananya about the Mysore trip photos") and hasSetTextAction() and hasAnyAncestor(isDialog()))
        formBody.performTextReplacement("Mysore photos requested twice?")
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        compose.onNodeWithText("Save").performTouchInput {
            click()
            click()
        }
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        assertEquals(1, state.pendingCount)
        compose.onNode(hasText("Mysore photos requested twice?", substring = true)).assertExists()
        compose.onNodeWithText("Edit note").assertDoesNotExist()
    }

    @Test
    fun savingWithAnEmptyTitleShowsTheErrorAndKeepsTheNote() {
        val state = OfflineSyncState()
        compose.setWeaveContent(reduceMotion = true) {
            OfflineSyncFlow(state = state, syncDelayMillis = 0, saveDelayMillis = 0)
        }
        compose.waitForIdle()
        compose.onNodeWithText("Chai with Ananya").performClick()
        compose.waitForIdle()
        val formTitle = compose.onNode(hasSetTextAction() and hasAnyAncestor(isDialog()) and hasText("Chai with Ananya"))
        formTitle.performTextClearance()
        compose.waitForIdle()
        compose.onNodeWithText("Save").performClick()
        compose.waitForIdle()
        assertTrue(compose.onAllNodesWithText("Give the note a title").fetchSemanticsNodes().isNotEmpty())
        compose.onNodeWithText("Edit note").assertExists()
        assertEquals(0, state.pendingCount)
        compose.assertWeaveA11y()
    }

    @Test
    fun aSyncInterruptedTwiceStillFinishesOnceAndRetryWhileRunningDoesNothing() {
        val state = OfflineSyncState()
        state.goOffline()
        state.beginEdit(1)
        state.requestSave("Chai with Ananya", "Edited body for the interrupted sync")
        state.finishSave()
        assertEquals(1, state.pendingCount)

        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = true) {
            OfflineSyncFlow(state = state, syncDelayMillis = 5_000, saveDelayMillis = 0)
        }
        compose.weaveFrames(3) { }
        compose.onNodeWithText("1 pending").assertExists()

        fun change(change: () -> Unit) {
            compose.runOnUiThread(change)
            Snapshot.sendApplyNotifications()
            compose.weaveFrames(4) { }
        }

        change { state.goOnline() }
        assertTrue(state.syncing)
        compose.onNode(hasText("Syncing", substring = true)).assertExists()
        // A retry while the sync runs does nothing, and going offline in its middle stops it — twice.
        change { state.retrySync() }
        assertTrue(state.syncing)
        repeat(2) {
            change { state.goOffline() }
            assertFalse(state.syncing)
            change { state.goOnline() }
            assertTrue(state.syncing)
        }
        compose.mainClock.advanceTimeBy(5_000)
        compose.weaveFrames(4) { }
        assertTrue("the first finished sync fails", state.syncFailed)
        assertEquals(1, state.pendingCount)
        compose.onNodeWithText("Sync failed · Retry").assertExists()

        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        compose.onNodeWithText("Sync failed · Retry").performClick()
        compose.mainClock.autoAdvance = false
        compose.weaveFrames(4) { }
        compose.mainClock.advanceTimeBy(5_000)
        compose.weaveFrames(4) { }
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        assertFalse(state.syncFailed)
        assertEquals(0, state.pendingCount)
    }

    @Test
    fun emptyCacheOfflineShowsTheStatusScreenAndGoingOnlineReturns() {
        val state = OfflineSyncState()
        compose.setWeaveContent(reduceMotion = true) {
            OfflineSyncFlow(state = state, syncDelayMillis = 0, saveDelayMillis = 0)
        }
        compose.waitForIdle()
        openMenu()
        compose.onNodeWithText("Show an empty cache").performClick()
        compose.waitForIdle()
        assertTrue(compose.onAllNodesWithText("You're offline").fetchSemanticsNodes().isNotEmpty())
        compose.onNode(hasText("No notes are saved on this phone yet", substring = true)).assertExists()
        compose.onNodeWithText("Go online").assertExists()
        compose.assertWeaveA11y()

        compose.onNodeWithText("Go online").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Chai with Ananya").assertExists()
        assertTrue(state.online)
        compose.assertWeaveA11y()

        openMenu()
        compose.onNodeWithText("Show an empty cache").performClick()
        compose.waitForIdle()
        pressBack()
        compose.onNodeWithText("Chai with Ananya").assertExists()
    }

    @Test
    fun tooManyRequestsWaitsOutTheCountdownThenWorks() {
        val state = OfflineSyncState()
        compose.setWeaveContent(reduceMotion = true) {
            OfflineSyncFlow(state = state, syncDelayMillis = 0, saveDelayMillis = 0, rateLimitMillis = 600)
        }
        compose.waitForIdle()
        openMenu()
        compose.onNodeWithText("Too many requests").performClick()
        compose.waitForIdle()
        assertTrue(compose.onAllNodesWithText("Too many requests").fetchSemanticsNodes().isNotEmpty())
        compose.assertWeaveA11y()
        val primary = compose.onNodeWithText("Try again")
        primary.assertIsNotEnabled()

        // The status screen reads the real clock for its countdown, so the test waits real time out.
        var waitedMillis = 0
        while (waitedMillis < 3_000) {
            try {
                primary.assertIsEnabled()
                break
            } catch (_: AssertionError) {
                Thread.sleep(100)
                waitedMillis += 100
                compose.mainClock.advanceTimeBy(200)
                compose.waitForIdle()
            }
        }
        primary.assertIsEnabled()
        primary.performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Chai with Ananya").assertExists()
        compose.assertWeaveA11y()
    }

    @Test
    fun rotationKeepsOfflinePendingAndTheTypedEdit() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            WeaveTheme(TestThemes.default) {
                OfflineSyncFlow(syncDelayMillis = 0, saveDelayMillis = 0)
            }
        }
        compose.waitForIdle()
        openMenu()
        compose.onNodeWithText("Go offline").performClick()
        compose.waitForIdle()
        editFirstNoteWithBody("Edited offline, restored after rotation")
        compose.onNodeWithText("1 pending").assertExists()

        restoration.emulateSavedInstanceStateRestore()
        compose.waitForIdle()
        compose.onNodeWithText("You're offline").assertExists()
        compose.onNodeWithText("1 pending").assertExists()
        compose.onNode(hasText("Edited offline, restored after rotation", substring = true)).assertExists()

        compose.onNodeWithText("Electricity bill ₹1,240").performClick()
        compose.waitForIdle()
        val billBody = compose.onNode(hasSetTextAction() and hasAnyAncestor(isDialog()) and hasText("TNEB due 28 Dec · pay from the UPI app"))
        billBody.performTextReplacement("Typed but not saved yet")
        compose.waitForIdle()
        restoration.emulateSavedInstanceStateRestore()
        compose.waitForIdle()
        compose.onNode(hasText("Typed but not saved yet", substring = true)).assertExists()
        compose.assertWeaveA11y()
    }

    @Test
    fun notesScreenInEveryTheme() = compose.weaveSnapshot(
        "OfflineSyncFlow",
        weaveVariants(TestThemes.all),
    ) { OfflineSyncFlow() }

    @Test
    fun notesScreenOnATablet() = compose.weaveSnapshot(
        "OfflineSyncFlow",
        weaveVariants(listOf(TestThemes.default), fontScales = listOf(1f), widths = listOf(WeaveTestWidth.Tablet)),
    ) { OfflineSyncFlow() }

    @Test
    fun offlineNotesPictures() = compose.weaveSnapshot(
        "OfflineSyncFlow/offline",
        weaveVariants(listOf(TestThemes.default), fontScales = listOf(1f, 2f)),
    ) { OfflineAtOffline() }

    @Test
    fun pendingNotesPictures() = compose.weaveSnapshot(
        "OfflineSyncFlow/pending",
        weaveVariants(listOf(TestThemes.default), fontScales = listOf(1f, 2f)),
    ) { OfflineAtPending() }

    @Test
    fun failedSyncPictures() = compose.weaveSnapshot(
        "OfflineSyncFlow/failed",
        weaveVariants(listOf(TestThemes.default), fontScales = listOf(1f, 2f)),
    ) { OfflineAtFailed() }

    @Test
    fun emptyCachePictures() = compose.weaveSnapshot(
        "OfflineSyncFlow/emptyCache",
        weaveVariants(listOf(TestThemes.default), fontScales = listOf(1f, 2f)),
    ) { OfflineAtEmptyCache() }

    @Test
    fun rateLimitedPictures() = compose.weaveSnapshot(
        "OfflineSyncFlow/rateLimited",
        weaveVariants(listOf(TestThemes.default), fontScales = listOf(1f, 2f)),
    ) { OfflineAtRateLimited() }

    @Test
    fun editFormPictures() = compose.weaveWindowSnapshot(
        "OfflineSyncFlow/editForm",
        weaveVariants(listOf(TestThemes.default), fontScales = listOf(1f, 2f)),
    ) { OfflineAtEdit() }
}

/** The flow offline with its saved notes, for its picture. */
@Composable
private fun OfflineAtOffline() {
    val state = remember { OfflineSyncState().apply { goOffline() } }
    OfflineSyncFlow(state = state)
}

/** The flow offline with one edit waiting, for its picture. */
@Composable
private fun OfflineAtPending() {
    val state = remember {
        OfflineSyncState().apply {
            goOffline()
            beginEdit(1)
            requestSave("Chai with Ananya", "Ask Ananya about the Mysore trip photos")
            finishSave()
        }
    }
    OfflineSyncFlow(state = state)
}

/** The flow back online with its first sync failed, for its picture. */
@Composable
private fun OfflineAtFailed() {
    val state = remember {
        OfflineSyncState().apply {
            goOffline()
            beginEdit(1)
            requestSave("Chai with Ananya", "Ask Ananya about the Mysore trip photos")
            finishSave()
            goOnline()
            finishSync()
        }
    }
    OfflineSyncFlow(state = state)
}

/** The flow on its empty-cache status screen, for its picture. */
@Composable
private fun OfflineAtEmptyCache() {
    val state = remember { OfflineSyncState().apply { showEmptyCache() } }
    OfflineSyncFlow(state = state)
}

/** The flow on its rate-limited status screen, for its picture. */
@Composable
private fun OfflineAtRateLimited() {
    val state = remember { OfflineSyncState().apply { showRateLimited(30_000) } }
    OfflineSyncFlow(state = state)
}

/** The flow with its edit form open, for its picture. */
@Composable
private fun OfflineAtEdit() {
    val state = remember { OfflineSyncState().apply { beginEdit(1) } }
    OfflineSyncFlow(state = state)
}
