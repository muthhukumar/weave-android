package com.muthukumar.weave.catalog.recipes

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import com.muthukumar.weave.catalog.setWeaveContent
import com.muthukumar.weave.catalog.weaveRenderCheck
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveFrames
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The launch screen recipe renders everywhere and its fake loading time hands over from brand to content. */
@RunWith(RobolectricTestRunner::class)
class WeaveLaunchScreenRecipeTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { WeaveLaunchScreenRecipe() }

    @Test
    fun brandWaitsForTheRecipesFakeLoadingTimeThenShowsTheHomeContent() {
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = true) { WeaveLaunchScreenRecipe() }
        compose.weaveFrames(3) { }
        compose.onNodeWithText("Seva").assertExists()
        assertEquals(
            "the home content is not composed before the fake load finishes",
            0,
            compose.onAllNodesWithText("Good morning, Ananya").fetchSemanticsNodes().size,
        )
        compose.mainClock.advanceTimeBy(LAUNCH_LOAD_MILLIS + 100)
        compose.weaveFrames(10) { }
        compose.onNodeWithText("Good morning, Ananya").assertExists()
        compose.onNodeWithText("₹18,500 left to spend this month.").assertExists()
        compose.assertWeaveA11y()
        compose.mainClock.autoAdvance = true
    }
}
