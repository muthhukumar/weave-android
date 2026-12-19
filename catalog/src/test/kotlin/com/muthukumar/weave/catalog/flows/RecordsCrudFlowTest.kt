package com.muthukumar.weave.catalog.flows

import androidx.activity.ComponentActivity
import androidx.activity.ComponentDialog
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.compose.ui.test.performTouchInput
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.catalog.TestThemes
import com.muthukumar.weave.catalog.flows.fake.BillFilter
import com.muthukumar.weave.catalog.flows.fake.BillSort
import com.muthukumar.weave.catalog.flows.fake.RecordsCrudState
import com.muthukumar.weave.catalog.setWeaveContent
import com.muthukumar.weave.catalog.weaveRenderCheck
import com.muthukumar.weave.testing.WeaveTestWidth
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveFrames
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.testing.weaveWindowSnapshot
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.shadows.ShadowDialog

/** F1 Records CRUD: the whole journey by the words on screen, plus its pictures and wrong turns. */
@RunWith(RobolectricTestRunner::class)
class RecordsCrudFlowTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val noon: Instant = Instant.parse("2026-12-15T12:00:00Z")

    private fun framesIfStopped(count: Int = 3) {
        if (!compose.mainClock.autoAdvance) compose.weaveFrames(count) { }
    }

    private fun pressBack() {
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
    }

    /** The edit form is a window of its own, and Android gives Back to the window on top. */
    private fun pressBackInTheForm() {
        val form = ShadowDialog.getShownDialogs().last { it.isShowing } as ComponentDialog
        compose.runOnUiThread { form.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
    }

    private fun scrollTo(text: String) {
        compose.onNode(hasScrollAction()).performScrollToNode(hasText(text))
        framesIfStopped()
        compose.waitForIdle()
    }

    /** Opens a bill by the words on its row, scrolling the list to it first as a person would. */
    private fun openBill(title: String) {
        if (compose.onAllNodesWithText(title).fetchSemanticsNodes().isEmpty()) scrollTo(title)
        compose.onNodeWithText(title).performClick()
        framesIfStopped()
        compose.waitForIdle()
    }

    /** The edit form title field: the first text field on the form screen. */
    private fun titleField() = compose.onAllNodes(hasSetTextAction())[0]

    private fun deleteOpenBillByDialog() {
        compose.onNodeWithText("Delete").performClick()
        framesIfStopped(4)
        compose.onNode(hasText("Delete") and hasAnyAncestor(isDialog())).performClick()
        framesIfStopped(4)
    }

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { RecordsCrudFlow(saveDelayMillis = 0) }

    @Test
    fun theWholeJourneySearchFilterSortEditDeleteUndoArchiveUndo() {
        val state = RecordsCrudState { noon }
        compose.setWeaveContent(reduceMotion = true) {
            RecordsCrudFlow(state = state, saveDelayMillis = 0)
        }
        compose.waitForIdle()
        compose.onNodeWithText("Rent").assertExists()
        compose.onNodeWithText("December 2026").assertExists()
        compose.onNodeWithText("Electricity bill ₹1,240").assertExists()
        compose.assertWeaveA11y()

        // Search in Tamil finds the Tamil bill and nothing else; clearing brings the list back.
        val search = compose.onNode(hasSetTextAction())
        search.performTextInput("மளிகை")
        compose.waitForIdle()
        compose.onNodeWithText("பால் மற்றும் மளிகை").assertExists()
        compose.onNodeWithText("Rent").assertDoesNotExist()
        search.performTextClearance()
        compose.waitForIdle()
        compose.onNodeWithText("Rent").assertExists()

        // The filter sheet shows only due bills; the sort sheet's choice is kept in the state.
        compose.onNodeWithContentDescription("Filter bills").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Filter bills").assertExists()
        compose.onNodeWithText("Due").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Done").performClick()
        compose.waitForIdle()
        assertEquals(BillFilter.Due, state.filter)
        compose.onNodeWithText("Phone recharge").assertDoesNotExist()
        compose.onNodeWithContentDescription("Filter bills").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("All bills").performClick()
        compose.onNodeWithText("Done").performClick()
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Sort bills").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Amount: high to low").performClick()
        compose.waitForIdle()
        assertEquals(BillSort.AmountHigh, state.sort)
        compose.onNodeWithContentDescription("Sort bills").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Due date first").performClick()
        compose.waitForIdle()

        // Detail, then an edit whose blank title is refused and whose fixed title saves.
        openBill("Rent")
        compose.onNodeWithText("Details").assertExists()
        compose.onNodeWithText("Meena").assertExists()
        assertTrue(compose.onAllNodesWithText("₹18,500").fetchSemanticsNodes().isNotEmpty())
        compose.assertWeaveA11y()
        compose.onNodeWithContentDescription("Edit bill").performClick()
        compose.waitForIdle()
        compose.assertWeaveA11y()
        val title = titleField()
        title.performTextClearance()
        compose.waitForIdle()
        compose.onNodeWithText("Save").performClick()
        compose.waitForIdle()
        assertTrue(compose.onAllNodesWithText("Give the bill a title").fetchSemanticsNodes().isNotEmpty())
        compose.assertWeaveA11y()
        title.performTextInput("Rent for Ananya")
        compose.onNodeWithText("Save").performClick()
        compose.waitForIdle()
        assertTrue(compose.onAllNodesWithText("Rent for Ananya").fetchSemanticsNodes().isNotEmpty())
        compose.assertWeaveA11y()
        compose.onNodeWithContentDescription("Back").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Rent for Ananya").assertExists()
        // The search text and filter survived the round trip to the detail and back.
        assertEquals("", state.query)
        assertEquals(BillFilter.All, state.filter)

        // Delete with its dialog, then Undo puts the bill back where it stood. The clock stops while the
        // snackbar is up, or the wait for idle would run its eight seconds out before the tap.
        openBill("Electricity bill ₹1,240")
        compose.mainClock.autoAdvance = false
        compose.onNodeWithText("Delete").performClick()
        compose.weaveFrames(4) { }
        compose.onNode(hasText("Delete") and hasAnyAncestor(isDialog())).performClick()
        compose.mainClock.advanceTimeBy(300)
        compose.onNode(hasText("Deleted", substring = true)).assertExists()
        compose.assertWeaveA11y()
        compose.onNodeWithText("Undo").performClick()
        compose.mainClock.advanceTimeBy(300)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        compose.onNodeWithText("Electricity bill ₹1,240").assertExists()
        assertEquals(5, state.bills.indexOfFirst { it.id == 6 })

        // Long-press selects, two more taps choose, Archive takes three away with one Undo.
        compose.onNodeWithTag("bill-1").performTouchInput { longClick() }
        compose.waitForIdle()
        compose.onNodeWithContentDescription("1 selected").assertExists()
        compose.onNodeWithTag("bill-2").performTouchInput { click() }
        compose.waitForIdle()
        compose.onNodeWithTag("bill-3").performTouchInput { click() }
        compose.waitForIdle()
        compose.onNodeWithContentDescription("3 selected").assertExists()
        compose.assertWeaveA11y()
        compose.mainClock.autoAdvance = false
        compose.onNodeWithText("Archive").performClick()
        compose.mainClock.advanceTimeBy(300)
        compose.onNode(hasText("Archived 3 bills", substring = true)).assertExists()
        compose.onNodeWithText("Rent for Ananya").assertDoesNotExist()
        compose.onNodeWithText("Undo").performClick()
        compose.mainClock.advanceTimeBy(300)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        compose.onNodeWithText("Rent for Ananya").assertExists()
        assertEquals(9, state.bills.size)
        compose.assertWeaveA11y()
    }

    @Test
    fun twoQuickTapsOnSaveDeleteAndArchiveActOnce() {
        val state = RecordsCrudState { noon }
        compose.setWeaveContent(reduceMotion = true) {
            RecordsCrudFlow(state = state, saveDelayMillis = 60_000)
        }
        compose.waitForIdle()
        compose.onNodeWithText("Rent").performClick()
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Edit bill").performClick()
        compose.waitForIdle()
        titleField().performTextReplacement("Rent saved once only")
        compose.mainClock.autoAdvance = false
        compose.onNodeWithText("Save").performTouchInput {
            click()
            click()
        }
        compose.mainClock.advanceTimeByFrame()
        assertTrue("the first tap started the one save", state.saving)
        compose.mainClock.autoAdvance = true
        compose.mainClock.advanceTimeBy(61_000)
        compose.waitForIdle()
        assertEquals(1, state.bills.count { it.title == "Rent saved once only" })
        assertTrue(compose.onAllNodesWithText("Rent saved once only").fetchSemanticsNodes().isNotEmpty())

        // Two quick taps on the dialog's Delete delete once; the same bill by any path afterwards does nothing.
        compose.onNodeWithText("Delete").performClick()
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        compose.onNode(hasText("Delete") and hasAnyAncestor(isDialog())).performTouchInput {
            click()
            click()
        }
        compose.mainClock.advanceTimeBy(300)
        assertEquals(1, state.pendingUndo?.bills?.size)
        assertEquals(8, state.bills.size)
        assertFalse(state.deleteBill(1))
        assertEquals(8, state.bills.size)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()

        // Archive by two quick taps archives the selection once.
        compose.onNodeWithTag("bill-2").performTouchInput { longClick() }
        compose.waitForIdle()
        compose.onNodeWithTag("bill-3").performTouchInput { click() }
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        compose.onNodeWithText("Archive").performTouchInput {
            click()
            click()
        }
        compose.mainClock.advanceTimeByFrame()
        assertEquals(2, state.pendingUndo?.bills?.size)
        assertEquals(6, state.bills.size)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }

    @Test
    fun undoAfterASecondDeleteBringsBackOnlyTheLast() {
        val state = RecordsCrudState { noon }
        compose.setWeaveContent(reduceMotion = true) {
            RecordsCrudFlow(state = state, saveDelayMillis = 0)
        }
        compose.waitForIdle()
        openBill("Electricity bill ₹1,240")
        compose.mainClock.autoAdvance = false
        deleteOpenBillByDialog()
        compose.mainClock.advanceTimeBy(600)
        compose.onNodeWithText("Rent").assertExists()
        openBill("Water bill")
        deleteOpenBillByDialog()
        compose.weaveFrames(4) { }
        compose.mainClock.advanceTimeBy(600)
        compose.onAllNodesWithText("Undo")[0].performClick()
        compose.weaveFrames(4) { }
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        scrollTo("Water bill")
        compose.onNodeWithText("Water bill").assertExists()
        compose.onNodeWithTag("bill-6").assertDoesNotExist()
        assertTrue(state.bills.none { it.id == 6 })
        assertTrue(state.bills.any { it.id == 9 })
    }

    @Test
    fun deletingTheBillsTheSearchFoundLeavesNoResultsAndTheListIntact() {
        val state = RecordsCrudState { noon }
        compose.setWeaveContent(reduceMotion = true) {
            RecordsCrudFlow(state = state, saveDelayMillis = 0)
        }
        compose.waitForIdle()
        val search = compose.onNode(hasSetTextAction())
        search.performTextInput("Electricity")
        compose.waitForIdle()
        compose.onNodeWithText("Electricity bill ₹1,240").assertExists()
        compose.onNodeWithText("Electricity bill ₹1,240").performClick()
        compose.waitForIdle()
        deleteOpenBillByDialog()
        compose.onNodeWithText("No bills match").assertExists()
        assertEquals("Electricity", state.query)
        search.performTextClearance()
        compose.waitForIdle()
        compose.onNodeWithText("Rent").assertExists()
        compose.onNodeWithText("Electricity bill ₹1,240").assertDoesNotExist()
    }

    @Test
    fun leavingTheFormWithUnsavedChangesAsksFirst() {
        val state = RecordsCrudState { noon }
        compose.setWeaveContent(reduceMotion = true) {
            RecordsCrudFlow(state = state, saveDelayMillis = 0)
        }
        compose.waitForIdle()
        compose.onNodeWithText("Rent").performClick()
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Edit bill").performClick()
        compose.waitForIdle()
        titleField().performTextReplacement("Changed but unsaved")
        compose.waitForIdle()
        pressBackInTheForm()
        compose.onNodeWithText("Discard changes?").assertExists()
        compose.onNode(hasText("Cancel") and hasAnyAncestor(isDialog())).performClick()
        compose.waitForIdle()
        titleField().assert(hasText("Changed but unsaved"))
        assertEquals("Rent", state.bills.first { it.id == 1 }.title)
        pressBackInTheForm()
        compose.onNodeWithText("Discard").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Details").assertExists()
        assertEquals("Rent", state.bills.first { it.id == 1 }.title)
    }

    @Test
    fun backInTheMiddleOfOpeningABillLandsBackOnTheList() {
        val state = RecordsCrudState { noon }
        compose.setWeaveContent(reduceMotion = false) {
            RecordsCrudFlow(state = state, saveDelayMillis = 0)
        }
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        compose.onNodeWithText("Rent").performClick()
        compose.weaveFrames(3) { }
        pressBack()
        compose.weaveFrames(6) { }
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        compose.onNodeWithText("Rent").assertExists()
        compose.onNodeWithText("Rent").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Details").assertExists()
    }

    @Test
    fun pastedBlankAndVeryLongTitles() {
        val state = RecordsCrudState { noon }
        compose.setWeaveContent(reduceMotion = true) {
            RecordsCrudFlow(state = state, saveDelayMillis = 0)
        }
        compose.waitForIdle()
        compose.onNodeWithText("Rent").performClick()
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Edit bill").performClick()
        compose.waitForIdle()
        val title = titleField()
        // A pasted blank is still blank.
        title.performTextReplacement("   ")
        compose.onNodeWithText("Save").performClick()
        compose.waitForIdle()
        assertTrue(compose.onAllNodesWithText("Give the bill a title").fetchSemanticsNodes().isNotEmpty())
        assertEquals("Rent", state.bills.first { it.id == 1 }.title)
        // A very long Tamil-and-Hindi title pasted whole saves whole and wraps on the detail.
        val longTitle = "வாடகை ₹18,500 மிக மிக நீண்ட தலைப்பு दवाई और बिजली बिल Rent rent rent rent"
        title.performTextReplacement(longTitle)
        compose.onNodeWithText("Save").performClick()
        compose.waitForIdle()
        assertTrue(compose.onAllNodes(hasText("வாடகை ₹18,500 மிக மிக நீண்ட தலைப்பு", substring = true)).fetchSemanticsNodes().isNotEmpty())
        compose.assertWeaveA11y()
    }

    @Test
    fun anUndoWhoseMomentPassedIsNotShownAgainAfterARotation() {
        // The state as a rotation a minute later restores it: the offer is still in it, its moment is over.
        var fakeNow = noon
        val state = RecordsCrudState { fakeNow }
        state.deleteBill(1)
        fakeNow = noon.plusSeconds(60)
        compose.setWeaveContent(reduceMotion = true) { RecordsCrudFlow(state = state, saveDelayMillis = 0) }
        compose.waitForIdle()
        compose.onNodeWithText("Undo").assertDoesNotExist()
        assertEquals(null, state.pendingUndo)
        assertTrue(state.bills.none { it.id == 1 })
    }

    @Test
    fun rotationKeepsSearchDetailTypedEditAndUndo() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent {
            WeaveTheme(TestThemes.default) { RecordsCrudFlow(saveDelayMillis = 0) }
        }
        compose.waitForIdle()
        compose.onNode(hasSetTextAction()).performTextInput("Rent")
        compose.waitForIdle()
        compose.onNodeWithTag("bill-1").performTouchInput { click() }
        compose.waitForIdle()
        restoration.emulateSavedInstanceStateRestore()
        compose.waitForIdle()
        compose.onNodeWithText("Details").assertExists()
        compose.onNodeWithContentDescription("Edit bill").performClick()
        compose.waitForIdle()
        titleField().performTextReplacement("Typed before rotation")
        compose.waitForIdle()
        restoration.emulateSavedInstanceStateRestore()
        compose.waitForIdle()
        titleField().assert(hasText("Typed before rotation", substring = true))
        pressBackInTheForm()
        compose.onNodeWithText("Discard").performClick()
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Back").performClick()
        compose.waitForIdle()
        compose.onNode(hasSetTextAction()).assert(hasText("Rent"))
        // A deletion whose Undo was showing gets its Undo back after the turn.
        compose.onNodeWithTag("bill-1").performTouchInput { click() }
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        deleteOpenBillByDialog()
        compose.weaveFrames(4) { }
        compose.onNodeWithText("Undo").assertExists()
        restoration.emulateSavedInstanceStateRestore()
        compose.weaveFrames(6) { }
        compose.onNodeWithText("Undo").assertExists()
        compose.onNodeWithText("Undo").performClick()
        compose.weaveFrames(6) { }
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        assertTrue(compose.onAllNodesWithText("Rent").fetchSemanticsNodes().isNotEmpty())
    }

    @Test
    fun billsScreenInEveryTheme() = compose.weaveSnapshot(
        "RecordsCrudFlow",
        weaveVariants(TestThemes.all),
    ) { RecordsCrudFlow(saveDelayMillis = 0) }

    @Test
    fun billsScreenOnATablet() = compose.weaveSnapshot(
        "RecordsCrudFlow",
        weaveVariants(listOf(TestThemes.default), fontScales = listOf(1f), widths = listOf(WeaveTestWidth.Tablet)),
    ) { RecordsCrudFlow(saveDelayMillis = 0) }

    @Test
    fun detailPictures() = compose.weaveSnapshot(
        "RecordsCrudFlow/detail",
        weaveVariants(listOf(TestThemes.default), fontScales = listOf(1f, 2f)),
    ) { RecordsAtDetail() }

    @Test
    fun editPictures() = compose.weaveWindowSnapshot(
        "RecordsCrudFlow/edit",
        weaveVariants(listOf(TestThemes.default), fontScales = listOf(1f, 2f)),
    ) { RecordsAtEdit() }
}

/** The flow opened straight on the electricity bill's detail, for its picture. */
@Composable
private fun RecordsAtDetail() {
    val state = remember { RecordsCrudState().apply { openBill(6) } }
    RecordsCrudFlow(state = state, saveDelayMillis = 0)
}

/** The flow opened straight on the electricity bill's edit form, for its picture. */
@Composable
private fun RecordsAtEdit() {
    val state = remember { RecordsCrudState().apply { openBill(6); openEdit() } }
    RecordsCrudFlow(state = state, saveDelayMillis = 0)
}