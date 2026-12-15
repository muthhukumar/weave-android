package com.muthukumar.weave.catalog.flows

import androidx.activity.ComponentActivity
import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.muthukumar.weave.catalog.flows.fake.EntryFlowState
import com.muthukumar.weave.catalog.flows.fake.EntryRoute
import com.muthukumar.weave.catalog.flows.fake.RecordsCrudState
import com.muthukumar.weave.catalog.setWeaveContent
import com.muthukumar.weave.templates.WeaveAuthMode
import com.muthukumar.weave.testing.weaveFrames
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** What the review of the records and entry flows found: each test failed on the flows as they were handed in. */
@RunWith(RobolectricTestRunner::class)
class RecordsEntryReviewTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val noon: Instant = Instant.parse("2026-12-15T12:00:00Z")

    private fun count(text: String) = compose.onAllNodes(hasText(text), useUnmergedTree = true).fetchSemanticsNodes().size

    private fun frames(count: Int) = repeat(count) {
        compose.weaveFrames(1) { }
        compose.waitForIdle()
    }

    private fun records(state: RecordsCrudState) {
        compose.setWeaveContent(reduceMotion = false) { RecordsCrudFlow(state = state, saveDelayMillis = 0) }
        compose.waitForIdle()
    }

    /** The list has its title twice (large, and small for scrolling): more means that the bill turned into a list too. */
    private fun assertOneListWhile(change: () -> Unit) {
        compose.mainClock.autoAdvance = false
        compose.runOnUiThread(change)
        val lists = List(30) {
            frames(1)
            compose.onAllNodes(hasText("Bills"), useUnmergedTree = true).fetchSemanticsNodes().size
        }
        compose.mainClock.autoAdvance = true
        assertEquals("lists on screen, frame by frame: $lists", 2, lists.max())
    }

    @Test
    fun aBillThatClosesStaysThatBillUntilItIsGone() {
        val state = RecordsCrudState { noon }.apply { openBill(1) }
        records(state)
        assertOneListWhile { state.goBack() }
    }

    @Test
    fun aDeletedBillStaysThatBillUntilItIsGone() {
        val state = RecordsCrudState { noon }.apply { openBill(1) }
        records(state)
        assertOneListWhile { state.deleteBillAndLeave(1) }
    }

    @Test
    fun theEditFormLeavesWithItsOwnMotionOverTheBill() {
        val state = RecordsCrudState { noon }.apply { openBill(1); openEdit() }
        records(state)
        assertTrue("the bill stays behind its form", count("Meena") > 0)
        compose.onNodeWithText("Edit bill").assertIsDisplayed()
        compose.mainClock.autoAdvance = false
        compose.runOnUiThread { state.cancelEdit() }
        val top = { compose.onAllNodes(hasText("Edit bill"), useUnmergedTree = true).fetchSemanticsNodes().firstOrNull()?.positionOnScreen?.y }
        val tops = List(40) { frames(1); top() }
        compose.mainClock.autoAdvance = true
        assertEquals(null, tops.last())
        assertTrue("the form moves away, it doesn't blink out: $tops", tops.filterNotNull().distinct().size > 3)
    }

    @Test
    fun anUndoThatIsStillOfferedWorksHoweverLongItStands() {
        var now = noon
        val state = RecordsCrudState { now }.apply { openBill(1) }
        records(state)
        compose.mainClock.autoAdvance = false
        compose.runOnUiThread { state.deleteBillAndLeave(1) }
        frames(30)
        // A person who needs more time gets a snackbar that stays longer than the usual eight seconds.
        now = noon.plusSeconds(20)
        compose.onNodeWithText("Undo").performClick()
        frames(4)
        compose.mainClock.autoAdvance = true
        assertTrue("the bill is back", state.bills.any { it.id == 1 })
    }

    @Test
    fun anEmptiedListStaysEmptyAfterARotation() {
        val state = RecordsCrudState { noon }
        state.archiveBills(state.bills.map { it.id })
        val saver = RecordsCrudState.saver { noon }
        val saved = with(saver) { SaverScope { true }.save(state) }
        assertEquals(0, saver.restore(saved!!)!!.bills.size)
    }

    @Test
    fun forgettingThePasswordSendsALinkAndNeverSignsIn() {
        val state = EntryFlowState { noon }.apply {
            launchReady = true
            finishOnboarding()
            authMode = WeaveAuthMode.ForgotPassword
        }
        compose.setWeaveContent(reduceMotion = true) {
            EntryFlow(state = state, launchDelayMillis = 0, submitDelayMillis = 0, verifyDelayMillis = 0)
        }
        compose.waitForIdle()
        compose.onNode(hasSetTextAction()).performTextInput("ananya@example.in")
        compose.onNode(hasText("Send reset link")).performClick()
        compose.waitForIdle()
        assertEquals(EntryRoute.Auth, state.current)
        assertEquals(WeaveAuthMode.ResetSent, state.authMode)
        compose.onNodeWithText("Check your email").assertExists()
    }

    @Test
    fun backDuringASubmitDoesNotSendItLater() {
        val state = EntryFlowState { noon }.apply {
            launchReady = true
            finishOnboarding()
            requestSubmit("Ananya", "ananya@example.in")
            goBack()
            finishOnboarding()
            finishSubmit()
        }
        assertEquals("a submit that was left behind opens nothing", EntryRoute.Auth, state.current)
    }
}
