package com.muthukumar.weave.catalog.recipes

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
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

/** The expense detail recipe composes in every theme and its menu, delete dialog and paid action work. */
@RunWith(RobolectricTestRunner::class)
class WeaveDetailScreenRecipeTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { WeaveDetailScreenRecipe() }

    @Test
    fun deleteMenuOpensTheDeleteDialogAndConfirmingGoesBack() {
        var backs = 0
        compose.setWeaveContent(reduceMotion = true) { WeaveDetailScreenRecipe(onBack = { backs++ }) }
        compose.waitForIdle()
        compose.onNodeWithContentDescription("More actions").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Delete").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Delete expense?").assertExists()
        compose.onNodeWithText("Delete expense?").assertExists()
        compose.onNodeWithText("Delete").performClick()
        compose.waitForIdle()
        assertEquals("deleting confirms and goes back once", 1, backs)
        compose.assertWeaveA11y()
    }

    @Test
    fun markPaidUpdatesTheBottomBar() {
        compose.setWeaveContent(reduceMotion = true) { WeaveDetailScreenRecipe() }
        compose.waitForIdle()
        compose.onNodeWithText("Mark paid").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Paid").assertExists()
        compose.onNodeWithText("Mark paid").assertDoesNotExist()
        compose.assertWeaveA11y()
    }
}
