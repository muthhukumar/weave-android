package com.muthukumar.weave.catalog.recipes

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.muthukumar.weave.catalog.setWeaveContent
import com.muthukumar.weave.catalog.weaveRenderCheck
import com.muthukumar.weave.testing.assertWeaveA11y
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The person profile recipe composes in every theme, switches tabs, follows and opens the photo dialog. */
@RunWith(RobolectricTestRunner::class)
class WeaveProfileScreenRecipeTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { WeaveProfileScreenRecipe() }

    @Test
    fun tabsFollowAndPhotoDialogWork() {
        compose.setWeaveContent(reduceMotion = true) { WeaveProfileScreenRecipe() }
        compose.waitForIdle()
        compose.onNodeWithText("Tried the new filter coffee at Mylapore — ₹120 well spent.").assertExists()
        compose.onNodeWithText("Likes").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Divya Ramesh").assertExists()
        compose.onNodeWithText("Posts").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Follow").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Following").assertExists()
        compose.onNodeWithContentDescription("Change photo").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Change profile photo").assertExists()
        compose.onNodeWithText("Cancel").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Change profile photo").assertDoesNotExist()
        compose.assertWeaveA11y()
    }
}
