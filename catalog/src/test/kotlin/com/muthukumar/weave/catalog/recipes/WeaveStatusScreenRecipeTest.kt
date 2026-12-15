package com.muthukumar.weave.catalog.recipes

import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.muthukumar.weave.catalog.setWeaveContent
import com.muthukumar.weave.catalog.weaveRenderCheck
import com.muthukumar.weave.testing.assertWeaveA11y
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The status screen recipe: stepping through every kind, the short countdown, usage and details. */
@RunWith(RobolectricTestRunner::class)
class WeaveStatusScreenRecipeTest {
    @get:Rule val compose = createComposeRule()

    private var view: View? = null

    private fun nodeInfo(node: SemanticsNode): AccessibilityNodeInfo {
        val provider = requireNotNull(view?.accessibilityNodeProvider) { "no accessibility provider" }
        return requireNotNull(provider.createAccessibilityNodeInfo(node.id)) { "the node is not in the Android tree" }
    }

    private fun nextKind() {
        compose.onNodeWithText("Next kind").performClick()
        compose.waitForIdle()
    }

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { WeaveStatusScreenRecipe(rateLimitMillis = 0L) }

    @Test
    fun steppingShowsEveryKindAndThePrimaryStepsForward() {
        compose.setWeaveContent(reduceMotion = true) {
            view = LocalView.current
            WeaveStatusScreenRecipe(rateLimitMillis = 0L)
        }
        compose.waitForIdle()
        val titles = listOf(
            "Something went wrong",
            "You're offline",
            "Done",
            "Nothing here yet",
            "We'll be back soon",
            "Page not found",
            "You don't have access",
            "Too many requests",
            "You've used this month's limit",
            "Update required",
        )
        for (index in titles.indices) {
            if (index > 0) nextKind()
            // The top bar's faded title is not offered; the state's heading is the one that is said.
            assertTrue(
                "kind " + index + " shows its title",
                compose.onAllNodesWithText(titles[index], useUnmergedTree = true).fetchSemanticsNodes()
                    .any { it.layoutInfo.isPlaced && !it.boundsInRoot.isEmpty },
            )
            assertTrue(
                "the gallery label names the kind",
                compose.onAllNodes(hasText("of 10", substring = true)).fetchSemanticsNodes().isNotEmpty(),
            )
        }
        compose.onNodeWithText("Previous").performClick()
        compose.waitForIdle()
        assertTrue(
            "Previous returns to QuotaReached",
            compose.onAllNodesWithText("You've used this month's limit", useUnmergedTree = true).fetchSemanticsNodes()
                .any { it.layoutInfo.isPlaced && !it.boundsInRoot.isEmpty },
        )
        compose.onNodeWithContentDescription("Back").performClick()
        compose.waitForIdle()
        assertTrue(
            "Back in the recipe returns to the first kind",
            compose.onAllNodesWithText("Something went wrong", useUnmergedTree = true).fetchSemanticsNodes()
                .any { it.layoutInfo.isPlaced && !it.boundsInRoot.isEmpty },
        )
        compose.assertWeaveA11y()
    }

    @Test
    fun rateLimitedShowsARealCountdownThatTestsCanShorten() {
        compose.setWeaveContent(reduceMotion = true) {
            view = LocalView.current
            WeaveStatusScreenRecipe(rateLimitMillis = 3_600_000L)
        }
        compose.waitForIdle()
        repeat(7) { nextKind() }
        compose.onNode(hasText("Try again in", substring = true)).assertExists()
        assertFalse(
            "the primary waits for the countdown",
            nodeInfo(compose.onNodeWithText("Try again").fetchSemanticsNode()).isEnabled,
        )
        compose.assertWeaveA11y()
    }

    @Test
    fun aZeroCountdownIsUsableAtOnce() {
        compose.setWeaveContent(reduceMotion = true) {
            view = LocalView.current
            WeaveStatusScreenRecipe(rateLimitMillis = 0L)
        }
        compose.waitForIdle()
        repeat(7) { nextKind() }
        assertTrue(
            nodeInfo(compose.onNodeWithText("Try again").fetchSemanticsNode()).isEnabled,
        )
        compose.assertWeaveA11y()
    }

    @Test
    fun quotaShowsTheUsageBarAndErrorShowsItsDetails() {
        compose.setWeaveContent(reduceMotion = true) {
            view = LocalView.current
            WeaveStatusScreenRecipe(rateLimitMillis = 0L)
        }
        compose.waitForIdle()
        repeat(8) { nextKind() }
        compose.onNodeWithText("₹4,600 of ₹5,000 used · resets 1 Jan").assertExists()
        compose.onNodeWithText("See plans").assertExists()
        nextKind()
        nextKind()
        compose.onNodeWithText("Show details").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("UnknownHostException: api.saanvi.in · GET /tasks · 98765 43210").assertExists()
        assertEquals(
            "the Error secondary is offered",
            1,
            compose.onAllNodesWithText("Work offline").fetchSemanticsNodes().size,
        )
        compose.assertWeaveA11y()
    }
}