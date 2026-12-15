package com.muthukumar.weave.catalog.recipes

import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import com.muthukumar.weave.catalog.setWeaveContent
import com.muthukumar.weave.catalog.weaveRenderCheck
import com.muthukumar.weave.testing.assertWeaveA11y
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The lock screen recipe: PIN 2580, the wrong-PIN error, the passphrase switch and unlocking. */
@RunWith(RobolectricTestRunner::class)
class WeaveLockScreenRecipeTest {
    @get:Rule val compose = createComposeRule()

    private fun digit(d: String) = compose.onNode(hasText(d) and hasClickAction())

    private fun tapPin(pin: String) {
        for (d in pin) {
            digit(d.toString()).performClick()
            compose.waitForIdle()
        }
    }

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { WeaveLockScreenRecipe() }

    @Test
    fun pin2580UnlocksAndWrongPinShowsTheError() {
        var unlocked = 0
        compose.setWeaveContent(reduceMotion = true) { WeaveLockScreenRecipe(onUnlocked = { unlocked++ }) }
        compose.waitForIdle()
        tapPin("1111")
        compose.onNodeWithText("Wrong PIN. Try again.").assertExists()
        tapPin(recipeLockPin)
        compose.onNodeWithText("Unlocked").assertExists()
        assertEquals(1, unlocked)
        compose.onNodeWithText("Lock again").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Locked").assertExists()
        compose.assertWeaveA11y()
    }

    @Test
    fun switchingToThePassphraseUnlocksWithTheRecipePassphrase() {
        var unlocked = 0
        compose.setWeaveContent(reduceMotion = true) { WeaveLockScreenRecipe(onUnlocked = { unlocked++ }) }
        compose.waitForIdle()
        compose.onNodeWithText("Use passphrase").performClick()
        compose.waitForIdle()
        val field = compose.onNode(hasSetTextAction(), useUnmergedTree = true)
        field.performTextInput("wrong")
        compose.onNodeWithText("Unlock").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("That passphrase doesn't match. Try again.").assertExists()
        field.performTextClearance()
        field.performTextInput(recipeLockPassphrase)
        compose.onNodeWithText("Unlock").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Unlocked").assertExists()
        assertEquals(1, unlocked)
        compose.assertWeaveA11y()
    }

    @Test
    fun theSwitchGoesBackToThePin() {
        compose.setWeaveContent(reduceMotion = true) { WeaveLockScreenRecipe() }
        compose.waitForIdle()
        compose.onNodeWithText("Use passphrase").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Use PIN").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Use passphrase").assertExists()
        tapPin(recipeLockPin)
        compose.onNodeWithText("Unlocked").assertExists()
    }
}
