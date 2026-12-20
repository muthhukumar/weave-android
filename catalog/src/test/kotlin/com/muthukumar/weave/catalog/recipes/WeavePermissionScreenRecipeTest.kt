package com.muthukumar.weave.catalog.recipes

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.muthukumar.weave.catalog.setWeaveContent
import com.muthukumar.weave.catalog.weaveRenderCheck
import com.muthukumar.weave.testing.assertWeaveA11y
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The permission recipe renders everywhere and its chooser shows all four states with simulated actions. */
@RunWith(RobolectricTestRunner::class)
class WeavePermissionScreenRecipeTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { WeavePermissionScreenRecipe() }

    @Test
    fun allFourStatesCanBeChosenAndEachShowsItsOwnCopyAndActions() {
        compose.setWeaveContent(reduceMotion = true) { WeavePermissionScreenRecipe() }
        compose.waitForIdle()
        compose.onNodeWithText("Stay on top of your bills").assertExists()
        compose.onNodeWithText("Allow").assertExists()
        compose.onNodeWithText("Not now").assertExists()

        compose.onNodeWithText("Denied").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Allow it now, or continue without it.", substring = true).assertExists()
        compose.onNodeWithText("Allow").assertExists()

        compose.onNodeWithText("Blocked").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Open settings").assertExists()
        compose.onNodeWithText("Allow").assertDoesNotExist()
        compose.onNodeWithText("Not now").assertExists()

        compose.onNodeWithText("Granted").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Permission granted").assertExists()
        compose.onNodeWithText("You're all set.").assertExists()
        compose.onNodeWithText("Open settings").assertDoesNotExist()
        compose.onNodeWithText("Not now").assertDoesNotExist()

        compose.onNodeWithText("Not asked").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Allow").assertExists()
        compose.assertWeaveA11y()
    }

    @Test
    fun allowAndOpenSettingsAreSimulatedWithoutAskingAndroid() {
        compose.setWeaveContent(reduceMotion = true) { WeavePermissionScreenRecipe() }
        compose.waitForIdle()
        compose.onNodeWithText("Allow").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Permission granted").assertExists()
        compose.onNodeWithText("You're all set.").assertExists()

        compose.onNodeWithText("Blocked").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Open settings").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Permission granted").assertExists()
        compose.onNodeWithText("You're all set.").assertExists()
        assertEquals(
            "the recipe has no real permission dialog or system settings activity",
            0,
            compose.onAllNodesWithText("Allow").fetchSemanticsNodes().size,
        )
        compose.assertWeaveA11y()
    }
}
