package com.muthukumar.weave.components

import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The thinking dots rest on the words' centreline. */
@RunWith(RobolectricTestRunner::class)
class WeaveThinkingTest {
    @get:Rule val compose = createComposeRule()

    /** The dots rest level with the words: both are centred on one line, in one word or while the verb changes. */
    @Test
    fun thinkingDotsShareTheWordsCentreline() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = true) { WeaveThinking(Modifier.testTag("row"), verbs = listOf("Thinking")) }
        }
        compose.mainClock.advanceTimeBy(500)
        val dots = compose.onNodeWithTag(THINKING_DOTS_TAG, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val text = compose.onNodeWithText("Thinking").fetchSemanticsNode().boundsInRoot
        assertEquals("dots and text boxes (1 px = 1 dp)", text.center.y, dots.center.y, 1f)
        // And what is painted: the resting dots' own middle, not just their canvas.
        val pixels = compose.onNodeWithTag(THINKING_DOTS_TAG, useUnmergedTree = true).captureToImage().toPixelMap()
        val ground = pixels[pixels.width - 1, 0]
        val third = pixels.width * 5 / 6 // the last dot: it has not started to hop at the start of the clock
        val painted = (0 until pixels.height).filter { y -> (third until pixels.width).any { x -> pixels[x, y] != ground } }
        assertEquals("painted rows $painted", pixels.height / 2f, (painted.first() + painted.last() + 1) / 2f, 1f)
    }
}
