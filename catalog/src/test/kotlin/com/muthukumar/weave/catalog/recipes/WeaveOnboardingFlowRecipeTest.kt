package com.muthukumar.weave.catalog.recipes

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.muthukumar.weave.catalog.setWeaveContent
import com.muthukumar.weave.catalog.weaveRenderCheck
import com.muthukumar.weave.testing.assertWeaveA11y
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The onboarding flow recipe renders everywhere and walks from the three pages into the simulated permission. */
@RunWith(RobolectricTestRunner::class)
class WeaveOnboardingFlowRecipeTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { WeaveOnboardingFlowRecipe() }

    @Test
    fun finishesTheThreePagesIntoPermissionAndAllowNeverAsksAndroid() {
        compose.setWeaveContent(reduceMotion = true) { WeaveOnboardingFlowRecipe() }
        compose.waitForIdle()
        compose.onNodeWithText("Know where every rupee goes").assertExists()
        compose.onNodeWithText("Next").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Plan the month together").assertExists()
        compose.onNodeWithText("Next").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Never miss a due date").assertExists()
        compose.onNodeWithText("Get started").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Stay on top of your bills").assertExists()
        compose.onNodeWithText("Allow").assertExists()
        compose.onNodeWithText("Not now").assertExists()
        // Allow is simulated in the recipe, so a real permission prompt never opens and the flow can move on.
        compose.onNodeWithText("Allow").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("You're ready to budget").assertExists()
        compose.assertWeaveA11y()
    }

    @Test
    fun skippingOnboardingStillShowsThePermissionAndNotNowMovesOn() {
        compose.setWeaveContent(reduceMotion = true) { WeaveOnboardingFlowRecipe() }
        compose.waitForIdle()
        compose.onNodeWithText("Skip").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Stay on top of your bills").assertExists()
        compose.onNodeWithText("Not now").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("You're ready to budget").assertExists()
        compose.assertWeaveA11y()
    }

    @Test
    fun theRecipeCopyShowsRupeesHindiAndThreeSteps() {
        compose.setWeaveContent(reduceMotion = true) { WeaveOnboardingFlowRecipe() }
        compose.waitForIdle()
        assertTrue(
            "rupee amounts are shown in the first page",
            compose.onAllNodesWithText("₹18,500", substring = true).fetchSemanticsNodes().isNotEmpty(),
        )
        compose.onNodeWithText("Next").performClick()
        compose.waitForIdle()
        assertTrue(
            "Hindi copy is shown on the second page",
            compose.onAllNodesWithText("दवाई और बिजली बिल", substring = true).fetchSemanticsNodes().isNotEmpty(),
        )
    }
}
