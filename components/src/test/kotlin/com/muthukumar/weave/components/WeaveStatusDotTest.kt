package com.muthukumar.weave.components

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.LayoutDirection
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveStatus
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The status dot: its words, its colour, the halo and the accessibility node behind it. */
@RunWith(RobolectricTestRunner::class)
class WeaveStatusDotTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun snapshots() = compose.weaveSnapshot("WeaveStatusDot", weaveVariants(TestThemes.all)) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
            for (status in WeaveStatus.entries) WeaveStatusDot(status)
        }
    }

    /** A two-line label at the largest font scale: the dot sits on the first line, not halfway down the block. */
    @Test
    fun labels() = compose.weaveSnapshot("WeaveStatusDot_labels", weaveVariants(TestThemes.all, fontScales = listOf(2f))) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
            WeaveStatusDot(WeaveStatus.Running, label = "Reindexing the library")
            WeaveStatusDot(Weave.colors.paletteColor(1), label = "A project with a long name that wraps")
            WeaveStatusDot(WeaveStatus.Running, label = null)
        }
    }

    /** In a right-to-left language the dot leads the label from the right edge. */
    @Test
    fun rightToLeft() = compose.weaveSnapshot("WeaveStatusDot_rtl", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            WeaveStatusDot(WeaveStatus.Success, label = "Backup")
        }
    }

    @Test
    fun oneStatusSaysItsOwnWordWhenThereIsNoVisibleLabel() {
        compose.setWeaveContent(reduceMotion = true) {
            WeaveStatusDot(WeaveStatus.Failed, Modifier.testTag("dot"), label = null)
        }
        val config = compose.onNodeWithTag("dot").fetchSemanticsNode().config
        assertEquals(listOf("Failed"), config[SemanticsProperties.ContentDescription])
    }

    @Test
    fun theVisibleLabelIsSaidOnce() {
        compose.setWeaveContent(reduceMotion = true) {
            WeaveStatusDot(WeaveStatus.Success, Modifier.testTag("dot"))
        }
        val config = compose.onNodeWithTag("dot").fetchSemanticsNode().config
        assertEquals("Done", config[SemanticsProperties.Text].joinToString(" ") { it.text })
        assertNull("the status word is not repeated as a description", config.getOrNull(SemanticsProperties.ContentDescription))
        assertEquals("one node says it", 1, compose.onAllNodesWithText("Done").fetchSemanticsNodes().size)
    }

    @Test
    fun aColourDotWithoutALabelSaysNothing() {
        compose.setWeaveContent(reduceMotion = true) {
            WeaveStatusDot(Weave.colors.accent, Modifier.testTag("dot"))
        }
        val config = compose.onNodeWithTag("dot").fetchSemanticsNode().config
        assertNull(config.getOrNull(SemanticsProperties.Text))
        assertNull(config.getOrNull(SemanticsProperties.ContentDescription))
    }

    /** The halo runs off `pulse`, is read while drawing, and never recomposes the dot or its label. */
    @Test
    fun theHaloBreathesWithoutRecomposing() {
        var compositions = 0
        // The clock is held before the dot appears: a test cancels an infinite loop that starts while it may auto-advance.
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent {
            compositions++
            WeaveStatusDot(WeaveStatus.Running, Modifier.testTag("frame").padding(Weave.space.space4), label = null)
        }
        compose.mainClock.advanceTimeBy(1_000)
        val settled = compositions
        val first = compose.onNodeWithTag("frame").captureToImage().asAndroidBitmap()
        repeat(30) { compose.mainClock.advanceTimeByFrame() }
        val later = compose.onNodeWithTag("frame").captureToImage().asAndroidBitmap()
        assertTrue("the halo is drawn and moves between frames", differingPixels(first, later) > 0)
        assertEquals("no frame of the halo recomposes", settled, compositions)
    }

    /** Reduce motion is the person asking for no motion: a still dot, with no halo at all. */
    @Test
    fun reduceMotionLeavesTheDotStillAndWithoutAHalo() {
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = true) {
            WeaveStatusDot(WeaveStatus.Running, Modifier.testTag("frame").padding(Weave.space.space4), label = null)
        }
        compose.mainClock.advanceTimeBy(1_000)
        val first = compose.onNodeWithTag("frame").captureToImage().asAndroidBitmap()
        repeat(24) { compose.mainClock.advanceTimeByFrame() }
        val later = compose.onNodeWithTag("frame").captureToImage().asAndroidBitmap()
        assertEquals(0, differingPixels(first, later))
    }

    private fun differingPixels(a: Bitmap, b: Bitmap): Int {
        var count = 0
        for (y in 0 until minOf(a.height, b.height)) {
            for (x in 0 until minOf(a.width, b.width)) if (a.getPixel(x, y) != b.getPixel(x, y)) count++
        }
        return count
    }
}
