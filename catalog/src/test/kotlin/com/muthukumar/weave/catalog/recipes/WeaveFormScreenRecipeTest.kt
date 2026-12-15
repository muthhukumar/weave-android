package com.muthukumar.weave.catalog.recipes

import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.catalog.TestThemes
import com.muthukumar.weave.catalog.setWeaveContent
import com.muthukumar.weave.catalog.weaveRenderCheck
import com.muthukumar.weave.testing.assertWeaveA11y
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The form screen recipe renders everywhere, and its fields, pickers, reminder rule and saving work. */
@RunWith(RobolectricTestRunner::class)
class WeaveFormScreenRecipeTest {
    @get:Rule val compose = createComposeRule()

    private fun titleField() = compose.onAllNodes(hasSetTextAction())[0]
    private fun notesField() = compose.onAllNodes(hasSetTextAction())[1]

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { WeaveFormScreenRecipe() }

    @Test
    fun aTitleIsRequiredAndSavingAddsTheTaskBehindTheClosedSheet() {
        compose.setWeaveContent(reduceMotion = true) { WeaveFormScreenRecipe() }
        compose.waitForIdle()
        compose.onNodeWithText("Save").performClick()
        compose.waitForIdle()
        assertTrue(compose.onAllNodesWithText("Give the task a title").fetchSemanticsNodes().size >= 2)
        titleField().performTextInput("Pay electricity bill ₹1,240")
        compose.waitForIdle()
        assertEquals("the error leaves when the title is typed", 0, compose.onAllNodesWithText("Give the task a title").fetchSemanticsNodes().size)
        compose.onNodeWithText("Save").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Pay electricity bill ₹1,240").assertExists()
        assertEquals("the form closed", 0, compose.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().size)
        compose.assertWeaveA11y()
    }

    @Test
    fun theListOptionSheetOpensOverTheFormAndComesBack() {
        compose.setWeaveContent(reduceMotion = true) { WeaveFormScreenRecipe() }
        compose.waitForIdle()
        compose.onNodeWithTag("task-list").performClick()
        compose.waitForIdle()
        compose.onNode(hasText("List") and androidx.compose.ui.test.SemanticsMatcher.keyIsDefined(androidx.compose.ui.semantics.SemanticsProperties.Heading), useUnmergedTree = true).assertExists()
        compose.onNodeWithText("Errands").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Errands").assertExists()
        compose.onNodeWithTag("task-title").assertExists()
        compose.assertWeaveA11y()
    }

    @Test
    fun theDatePickerOpensOverTheFormAndComesBack() {
        compose.setWeaveContent(reduceMotion = true) { WeaveFormScreenRecipe() }
        compose.waitForIdle()
        compose.onNodeWithTag("task-due").performClick()
        compose.waitForIdle()
        compose.onNode(hasText("Due date") and androidx.compose.ui.test.SemanticsMatcher.keyIsDefined(androidx.compose.ui.semantics.SemanticsProperties.Heading), useUnmergedTree = true).assertExists()
        compose.onNodeWithText("Done").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Done").assertDoesNotExist()
        compose.onNodeWithTag("task-title").assertExists()
        compose.onNodeWithTag("task-due").assertExists()
        compose.assertWeaveA11y()
    }

    @Test
    fun quickPicksSetTheDueDateAndTheReminderSectionAppearsOnlyWithOne() {
        compose.setWeaveContent(reduceMotion = true) { WeaveFormScreenRecipe() }
        compose.waitForIdle()
        assertTrue("no reminder section without a due date", compose.onAllNodesWithText("Remind me").fetchSemanticsNodes().isEmpty())
        compose.onNodeWithTag("quick-Tomorrow").performScrollTo().performClick()
        compose.waitForIdle()
        assertTrue("the field shows Tomorrow", compose.onAllNodesWithText("Tomorrow").fetchSemanticsNodes().size >= 2)
        assertTrue("the reminder section appears with a due date", compose.onAllNodesWithText("Remind me").fetchSemanticsNodes().isNotEmpty())
        compose.onNodeWithTag("quick-Next week").performScrollTo().performClick()
        compose.waitForIdle()
        assertTrue(compose.onAllNodesWithText("Remind me").fetchSemanticsNodes().isNotEmpty())
        compose.onNodeWithTag("quick-Today").performScrollTo().performClick()
        compose.waitForIdle()
        assertTrue("the field shows Today", compose.onAllNodesWithText("Today").fetchSemanticsNodes().size >= 2)
        compose.assertWeaveA11y()
    }

    @Test
    fun theRepeatOptionSheetPicksDailyAndKeepsTheForm() {
        compose.setWeaveContent(reduceMotion = true) { WeaveFormScreenRecipe() }
        compose.waitForIdle()
        compose.onNodeWithTag("task-repeat").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Daily").performClick()
        compose.waitForIdle()
        compose.onAllNodesWithText("Daily").fetchSemanticsNodes().let { assertTrue(it.isNotEmpty()) }
        compose.onNodeWithTag("task-title").assertExists()
        compose.assertWeaveA11y()
    }

    @Test
    fun aReminderAfterTheDueDateIsRefusedThenFixedAndTheTaskIsSaved() {
        compose.setWeaveContent(reduceMotion = true) { WeaveFormScreenRecipe() }
        compose.waitForIdle()
        val hindi = "दवाई शाम को लेनी है"
        titleField().performTextInput(hindi)
        compose.onNodeWithTag("quick-Today").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Remind me").assertExists()
        compose.onNodeWithTag("task-remind").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithText("On the due date").assertExists()
        compose.onNodeWithText("Day after").performScrollTo().performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Save").performClick()
        compose.waitForIdle()
        assertTrue("the reminder error shows inline and in the summary", compose.onAllNodesWithText("Choose a reminder before the due date").fetchSemanticsNodes().size >= 2)
        assertTrue("the sheet is still open", compose.onAllNodes(hasSetTextAction()).fetchSemanticsNodes().isNotEmpty())
        compose.onNodeWithText("Day before").performScrollTo().performClick()
        compose.waitForIdle()
        assertEquals("the error leaves when fixed", 0, compose.onAllNodesWithText("Choose a reminder before the due date").fetchSemanticsNodes().size)
        compose.onNodeWithText("Save").performClick()
        compose.waitForIdle()
        compose.onNodeWithText(hindi).assertExists()
        compose.assertWeaveA11y()
    }

    @Test
    fun tamilTitleWithRupeesAndPhoneNumberInNotesSaves() {
        compose.setWeaveContent(reduceMotion = true) { WeaveFormScreenRecipe() }
        compose.waitForIdle()
        titleField().performTextInput("கடைக்கு பால் வாங்க")
        notesField().performTextInput("98765 43210 · ₹1,240 · Pay by UPI")
        compose.waitForIdle()
        compose.onNodeWithText("Save").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("கடைக்கு பால் வாங்க").assertExists()
        compose.onNodeWithText("Personal").assertExists()
        compose.assertWeaveA11y()
    }

    @Test
    fun savingAgainAfterClosingStartsWithACleanFormAndDiscardAsksFirst() {
        compose.setWeaveContent(reduceMotion = true) { WeaveFormScreenRecipe() }
        compose.waitForIdle()
        titleField().performTextInput("Call Amma")
        compose.onNodeWithContentDescription("Close").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Discard changes?").assertExists()
        compose.onNodeWithText("Cancel").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Call Amma").assertExists()
        compose.onNodeWithContentDescription("Close").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Discard").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Call Amma").assertDoesNotExist()
        compose.onNodeWithText("New task").performClick()
        compose.waitForIdle()
        assertTrue("the title field is fresh again", compose.onAllNodes(hasText("Call Amma")).fetchSemanticsNodes().isEmpty())
        titleField().performTextInput("Book plumber")
        compose.waitForIdle()
        compose.onNodeWithText("Save").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Book plumber").assertExists()
    }

    @Test
    fun aRotationKeepsThePickedListAndDateNotOnlyTheText() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent { WeaveTheme(TestThemes.default) { WeaveFormScreenRecipe() } }
        compose.onNodeWithTag("task-list").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Errands").performClick()
        compose.onNodeWithTag("quick-Tomorrow").performScrollTo().performClick()
        compose.waitForIdle()
        restoration.emulateSavedInstanceStateRestore()
        compose.waitForIdle()
        compose.onNodeWithText("Errands").assertExists()
        assertTrue("the field shows Tomorrow", compose.onAllNodesWithText("Tomorrow").fetchSemanticsNodes().size >= 2)
    }
}
