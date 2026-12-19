package com.muthukumar.weave.catalog.recipes

import androidx.activity.ComponentDialog
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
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
import org.robolectric.shadows.ShadowDialog

/** The settings recipe renders everywhere: search, dependent switches, appearance, data connections and delete. */
@RunWith(RobolectricTestRunner::class)
class WeaveSettingsScreenRecipeTest {
    @get:Rule val compose = createComposeRule()

    private fun scrollTo(text: String) {
        compose.onNode(hasScrollAction()).performScrollToNode(hasText(text))
        compose.waitForIdle()
    }

    private val field = hasSetTextAction() and hasAnyAncestor(isDialog())

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { WeaveSettingsScreenRecipe() }

    @Test
    fun searchFiltersSectionsAndRowsKeepsFocusShowsEmptyAndBackClearsFirst() {
        var backs = 0
        compose.setWeaveContent(reduceMotion = true) { WeaveSettingsScreenRecipe(onBack = { backs++ }) }
        compose.waitForIdle()
        compose.onNode(hasSetTextAction()).performTextInput("quiet")
        compose.waitForIdle()
        compose.onNode(hasSetTextAction()).assertIsFocused()
        compose.onNodeWithText("Quiet hours").assertExists()
        compose.onNodeWithText("Ananya Iyer").assertDoesNotExist()
        compose.onNodeWithText("Google Drive").assertDoesNotExist()

        compose.onNode(hasSetTextAction()).performTextInput("zzz")
        compose.waitForIdle()
        compose.onNode(hasSetTextAction()).assertIsFocused()
        compose.onNodeWithText("No settings match").assertExists()
        compose.assertWeaveA11y()

        compose.onNodeWithContentDescription("Back").performClick()
        compose.waitForIdle()
        assertEquals("Back cleared the search, not the screen", 0, backs)
        compose.onNodeWithText("Ananya Iyer").assertExists()
        compose.onNodeWithText("No settings match").assertDoesNotExist()

        compose.onNode(hasSetTextAction()).performTextInput("Data")
        compose.waitForIdle()
        for (row in listOf("Google Drive", "UPI payment alerts", "Import from file", "Export data")) {
            compose.onNodeWithText(row).assertExists()
        }
        compose.onNodeWithText("Ananya Iyer").assertDoesNotExist()

        compose.onNodeWithContentDescription("Back").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Ananya Iyer").assertExists()
        assertEquals("the cleared field takes the next search", 0, backs)

        compose.onNodeWithContentDescription("Back").performClick()
        compose.waitForIdle()
        assertEquals(1, backs)
    }

    @Test
    fun notificationRowsAreWholeRowSwitchesWithDependentRowsDisabledAndNoJump() {
        compose.setWeaveContent(reduceMotion = true) { WeaveSettingsScreenRecipe() }
        compose.waitForIdle()
        val master = compose.onNode(
            hasText("Notifications") and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch),
        )
        val quiet = compose.onNodeWithText("Quiet hours")
        val summary = compose.onNodeWithText("Daily summary")
        master.assertIsOn()
        quiet.assertIsOff().assertIsEnabled()
        summary.assertIsOn().assertIsEnabled()

        val switches = compose.onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Switch))
            .fetchSemanticsNodes()
            .filter { !it.config.contains(SemanticsProperties.HideFromAccessibility) }
        assertEquals("three visible switch rows, not the hidden inner thumbs", 3, switches.size)
        assertTrue(
            "each row names itself",
            switches.all { node ->
                node.config.getOrNull(SemanticsProperties.Text)?.joinToString(" ") { it.text }?.isNotBlank() == true
            },
        )

        quiet.performClick()
        compose.waitForIdle()
        quiet.assertIsOn()

        val summaryTop = summary.getBoundsInRoot().top.value
        master.performClick()
        compose.waitForIdle()
        master.assertIsOff()
        quiet.assertIsNotEnabled().assertIsOn()
        summary.assertIsNotEnabled().assertIsOn()
        quiet.performTouchInput { click() }
        compose.waitForIdle()
        quiet.assertIsOn()
        assertEquals("disabling rows does not move the list", summaryTop, summary.getBoundsInRoot().top.value, 1f)

        master.performClick()
        compose.waitForIdle()
        quiet.assertIsEnabled()
        summary.assertIsEnabled()
        compose.assertWeaveA11y()
    }

    @Test
    fun appearanceDataConnectionsAndImportExportWork() {
        compose.setWeaveContent(reduceMotion = true) { WeaveSettingsScreenRecipe() }
        compose.waitForIdle()
        compose.onNodeWithText("System").assertIsSelected()
        compose.onNodeWithText("Dark").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Dark").assertIsSelected()
        compose.onNodeWithText("System").assertIsNotSelected()

        scrollTo("Google Drive")
        compose.onNodeWithText("Connected · Backups on").assertExists()
        compose.onNodeWithText("Disconnect").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Disconnected · Not connected").assertExists()
        compose.mainClock.advanceTimeBy(1_000)
        compose.onNodeWithText("Connect").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Connected · Backups on").assertExists()

        scrollTo("UPI payment alerts")
        compose.onNodeWithText("Needs attention · Reconnect to get alerts").assertExists()
        compose.onNodeWithText("Fix").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Connected · Alerts on").assertExists()

        scrollTo("Export data")
        compose.onNodeWithText("Import from file").assertExists()
        compose.onNodeWithText("Export data").assertExists()
        compose.onNodeWithText("Export data").performClick()
        compose.waitForIdle()
        compose.assertWeaveA11y()
    }

    @Test
    fun deleteAccountTakesTrimmedLowercaseDeleteOnceAndAcceptsNoOtherText() {
        var deleted = 0
        compose.setWeaveContent(reduceMotion = true) { WeaveSettingsScreenRecipe(onDeleteAccount = { deleted++ }) }
        compose.waitForIdle()
        scrollTo("Delete account")
        compose.onNodeWithText("Delete account").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Delete account?").assertExists()
        compose.onNodeWithText("Delete").assertIsNotEnabled()
        compose.onNode(field).performTextInput("delete")
        compose.waitForIdle()
        compose.onNodeWithText("Delete").assertIsEnabled()
        compose.assertWeaveA11y()
        compose.onNodeWithText("Delete").performClick()
        compose.waitForIdle()
        assertEquals(1, deleted)
        compose.onNodeWithText("Delete account?").assertDoesNotExist()
        compose.assertWeaveA11y()
    }

    @Test
    fun deleteAccountAcceptsSurroundingSpacesAndSmallLetters() {
        var deleted = 0
        compose.setWeaveContent(reduceMotion = true) { WeaveSettingsScreenRecipe(onDeleteAccount = { deleted++ }) }
        compose.waitForIdle()
        scrollTo("Delete account")
        compose.onNodeWithText("Delete account").performClick()
        compose.waitForIdle()
        compose.onNode(field).performTextInput("  delete  ")
        compose.waitForIdle()
        compose.onNodeWithText("Delete").assertIsEnabled()
        compose.onNodeWithText("Delete").performClick()
        compose.waitForIdle()
        assertEquals(1, deleted)
    }

    @Test
    fun deleteAccountTwoQuickTapsActOnceAndTapsWhileLeavingDoNothing() {
        var deleted = 0
        compose.setWeaveContent(reduceMotion = true) { WeaveSettingsScreenRecipe(onDeleteAccount = { deleted++ }) }
        compose.waitForIdle()
        scrollTo("Delete account")
        compose.onNodeWithText("Delete account").performClick()
        compose.waitForIdle()
        compose.onNode(field).performTextInput("DELETE")
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        val confirm = compose.onNodeWithText("Delete")
        confirm.performTouchInput { click() }
        confirm.performTouchInput { click() }
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeBy(2_000)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        assertEquals(1, deleted)
        compose.onNodeWithText("Delete account?").assertDoesNotExist()
    }

    @Test
    fun cancelAndBackClearTheTypedWord() {
        var deleted = 0
        compose.setWeaveContent(reduceMotion = true) { WeaveSettingsScreenRecipe(onDeleteAccount = { deleted++ }) }
        compose.waitForIdle()
        scrollTo("Delete account")

        compose.onNodeWithText("Delete account").performClick()
        compose.waitForIdle()
        compose.onNode(field).performTextInput("DELETE")
        compose.waitForIdle()
        compose.onNodeWithText("Delete").assertIsEnabled()
        compose.onNodeWithText("Cancel").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Delete account?").assertDoesNotExist()

        compose.onNodeWithText("Delete account").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Delete").assertIsNotEnabled()
        compose.onNode(field).performTextInput("DELETE")
        compose.waitForIdle()
        compose.onNodeWithText("Delete").assertIsEnabled()
        compose.runOnUiThread {
            (ShadowDialog.getLatestDialog() as ComponentDialog).onBackPressedDispatcher.onBackPressed()
        }
        compose.waitForIdle()
        compose.onNodeWithText("Delete account?").assertDoesNotExist()

        compose.onNodeWithText("Delete account").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Delete").assertIsNotEnabled()
        assertEquals(0, deleted)
    }

    /** The word and the red button stay as they are until the dialog is gone. */
    @Test
    fun theTypedWordStaysWhileTheDialogLeaves() {
        compose.setWeaveContent(reduceMotion = false) { WeaveSettingsScreenRecipe() }
        compose.waitForIdle()
        scrollTo("Delete account")
        compose.onNodeWithText("Delete account").performClick()
        compose.waitForIdle()
        compose.onNode(field).performTextInput("DELETE")
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        compose.onNodeWithText("Cancel").performClick()
        repeat(3) {
            compose.mainClock.advanceTimeByFrame()
            compose.onNodeWithText("DELETE").assertExists()
        }
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        compose.onNodeWithText("Delete account?").assertDoesNotExist()
    }

    @Test
    fun rotationKeepsTheSearchAndTheSwitches() {
        val restoration = StateRestorationTester(compose)
        restoration.setContent { WeaveTheme(TestThemes.default) { WeaveSettingsScreenRecipe() } }
        compose.waitForIdle()
        compose.onNode(hasSetTextAction()).performTextInput("quiet")
        compose.waitForIdle()
        compose.onNodeWithText("Quiet hours").performClick()
        compose.waitForIdle()
        restoration.emulateSavedInstanceStateRestore()
        compose.waitForIdle()
        compose.onNodeWithText("Google Drive").assertDoesNotExist()
        compose.onNodeWithText("Quiet hours").assertIsOn()
    }
}
