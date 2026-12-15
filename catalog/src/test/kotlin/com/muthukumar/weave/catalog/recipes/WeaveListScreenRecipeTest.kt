package com.muthukumar.weave.catalog.recipes

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import com.muthukumar.weave.catalog.setWeaveContent
import com.muthukumar.weave.catalog.weaveRenderCheck
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The list screen recipe renders everywhere, and its rows, swipes and undo work. */
@RunWith(RobolectricTestRunner::class)
class WeaveListScreenRecipeTest {
    @get:Rule val compose = createComposeRule()

    private fun frames(count: Int) = repeat(count) { compose.mainClock.advanceTimeByFrame() }

    private fun waitForText(text: String, timeoutFrames: Int = 60) {
        var left = timeoutFrames
        while (left > 0 && compose.onAllNodesWithText(text).fetchSemanticsNodes().isEmpty()) {
            compose.mainClock.advanceTimeByFrame()
            left--
        }
        assertTrue("expected the screen to show \"$text\"", compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty())
    }

    private fun swipeLeft(tag: String, endFraction: Float) {
        compose.onNodeWithTag(tag).performTouchInput {
            down(Offset(width * 0.95f, height / 2f))
            val steps = 8
            repeat(steps) { index ->
                moveTo(Offset(width * (0.95f - (0.95f - endFraction) * (index + 1) / steps), height / 2f), delayMillis = 8)
            }
            up()
        }
    }

    private fun swipeRight(tag: String, endFraction: Float) {
        compose.onNodeWithTag(tag).performTouchInput {
            down(Offset(width * 0.05f, height / 2f))
            val steps = 8
            repeat(steps) { index ->
                moveTo(Offset(width * (0.05f + (endFraction - 0.05f) * (index + 1) / steps), height / 2f), delayMillis = 8)
            }
            up()
        }
    }

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { WeaveListScreenRecipe() }

    @Test
    fun tappingARowTogglesItDone() {
        compose.setWeaveContent(reduceMotion = true) { WeaveListScreenRecipe() }
        compose.waitForIdle()
        compose.onNodeWithText("Pay TNEB electricity bill").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Done · Today · ₹1,240").assertExists()
        compose.onNodeWithText("Pay TNEB electricity bill").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Today · ₹1,240").assertExists()
    }

    @Test
    fun swipingLeftDeletesWithUndo() {
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = true) { WeaveListScreenRecipe() }
        compose.waitForIdle()
        frames(2)
        swipeLeft("recipe-task-2", 0.05f)
        waitForText("Deleted “Book dentist appointment”")
        compose.mainClock.advanceTimeBy(200)
        compose.onNodeWithText("Book dentist appointment").assertDoesNotExist()
        compose.onNodeWithText("Undo").performClick()
        compose.mainClock.advanceTimeBy(300)
        waitForText("Book dentist appointment")
        compose.onNodeWithText("Deleted “Book dentist appointment”").assertDoesNotExist()
    }

    @Test
    fun swipingRightCompletesWithUndo() {
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = true) { WeaveListScreenRecipe() }
        compose.waitForIdle()
        frames(2)
        swipeRight("recipe-task-4", 0.95f)
        waitForText("Marked “Call Amma” done")
        compose.mainClock.advanceTimeBy(200)
        compose.onNodeWithText("Done · Tomorrow").assertExists()
        compose.onNodeWithText("Undo").performClick()
        compose.mainClock.advanceTimeBy(300)
        frames(2)
        compose.onNodeWithText("Done · Tomorrow").assertDoesNotExist()
        compose.onNodeWithText("Undo").assertDoesNotExist()
    }
}