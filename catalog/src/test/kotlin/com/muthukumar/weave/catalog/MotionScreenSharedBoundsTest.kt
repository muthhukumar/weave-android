package com.muthukumar.weave.catalog

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasAnySibling
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The shared bounds demo really travels: its rest card is small, its detail fills the stage, and the bounds change. */
@RunWith(RobolectricTestRunner::class)
class MotionScreenSharedBoundsTest {
    @get:Rule val compose = createComposeRule()

    private fun openSharedBounds(reduced: Boolean) {
        val settings = CatalogSettings().apply { reduceMotion = reduced }
        compose.setWeaveContent(reduceMotion = reduced) { MotionScreen(settings, onSettings = {}) }
        compose.waitForIdle()
        compose.onNode(hasScrollToIndexAction()).performScrollToIndex(1 + motionVocabulary.indexOfFirst { it.name == "sharedBounds" })
        compose.waitForIdle()
    }

    /** The drawn card in the demo stage: its pixels differ from the stage's background ground. */
    private fun cardBounds(): Rect? {
        val image = compose.onNodeWithTag("sharedBounds").captureToImage().toPixelMap()
        // Light mode: the card's ground is surface (#FFFFFF), brighter than the stage's background (#F5F5F5).
        fun isCard(c: Color) = c.alpha > 0.99f && c.red > 0.99f && c.green > 0.99f && c.blue > 0.99f
        // The stage's rounded corners show the card behind it; scan inside that rim.
        val rim = 12
        var left = image.width
        var top = image.height
        var right = -1
        var bottom = -1
        for (y in rim until image.height - rim) for (x in rim until image.width - rim) {
            if (isCard(image[x, y])) {
                if (x < left) left = x
                if (x > right) right = x
                if (y < top) top = y
                if (y > bottom) bottom = y
            }
        }
        return if (right < left) null else Rect(left.toFloat(), top.toFloat(), (right + 1).toFloat(), (bottom + 1).toFloat())
    }

    private fun play() =
        compose.onNode(hasText("Play") and hasAnySibling(hasText("sharedBounds"))).performClick()

    @Test
    fun restCardIsSmallAndGrowsIntoItsFullDetail() {
        openSharedBounds(reduced = false)
        val rest = cardBounds() ?: error("the rest card draws")
        compose.mainClock.autoAdvance = false
        play()
        val widths = mutableListOf<Float>()
        val heights = mutableListOf<Float>()
        repeat(60) {
            compose.mainClock.advanceTimeByFrame()
            cardBounds()?.let { widths += it.width; heights += it.height }
        }
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        val detail = cardBounds() ?: error("the detail card draws")
        assertTrue("the rest card is smaller than its detail: $rest vs $detail", rest.width < detail.width * 0.75f)
        assertTrue("the rest card is shorter than its detail: $rest vs $detail", rest.height < detail.height * 0.75f)
        assertTrue("the card's width moves through the middle: $widths", widths.any { it > rest.width + 1f && it < detail.width - 1f })
        assertTrue("the card's height moves through the middle: $heights", heights.any { it > rest.height + 1f && it < detail.height - 1f })
    }

    @Test
    fun reduceMotionSnapsTheBounds() {
        openSharedBounds(reduced = true)
        val rest = cardBounds() ?: error("the rest card draws")
        compose.mainClock.autoAdvance = false
        play()
        val widths = mutableListOf<Float>()
        val heights = mutableListOf<Float>()
        repeat(20) {
            compose.mainClock.advanceTimeByFrame()
            cardBounds()?.let { widths += it.width; heights += it.height }
        }
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        val detail = cardBounds() ?: error("the detail card draws")
        assertTrue("the rest card is smaller than its detail: $rest vs $detail", rest.width < detail.width * 0.75f)
        assertFalse("reduce motion does not travel through a middle width: $widths", widths.any { it > rest.width + 1f && it < detail.width - 1f })
        assertFalse("reduce motion does not travel through a middle height: $heights", heights.any { it > rest.height + 1f && it < detail.height - 1f })
    }
}
