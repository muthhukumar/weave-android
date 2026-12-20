package com.muthukumar.weave.components

import androidx.activity.ComponentDialog
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.down
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.up
import androidx.compose.ui.unit.dp
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.shadows.ShadowDialog

/** Dismissing a modal sheet or full-screen sheet: the scrim only ever gets lighter until the overlay is gone. */
@RunWith(RobolectricTestRunner::class)
class WeaveSheetDismissScrimTest {
    @get:Rule val compose = createComposeRule()

    @Composable
    private fun Sheet(
        open: Boolean,
        onDismiss: () -> Unit,
        detents: Set<WeaveSheetDetent> = setOf(WeaveSheetDetent.Half),
    ) {
        NorthstarTheme(reduceMotion = false) {
            WeaveSheet(open, onDismiss, Modifier.testTag("panel"), title = "Sheet", detents = detents) {
                Box(Modifier.fillMaxWidth().height(600.dp))
            }
        }
    }

    private fun dialogPresent(): Boolean =
        compose.onAllNodes(isDialog()).fetchSemanticsNodes().isNotEmpty()

    private fun scrimCoverage(): Float {
        val map = compose.onNode(isDialog()).captureToImage().toPixelMap()
        // Outside the panel at (4,4), the dialog draws the scrim over the page. Its alpha is how much the page is dimmed.
        return map[4, 4].alpha
    }

    private fun rootHeight(): Float = compose.onNode(isDialog()).fetchSemanticsNode().boundsInRoot.height

    private fun visibleHeight(): Float = rootHeight() - compose.onNodeWithTag("panel").fetchSemanticsNode().boundsInRoot.top

    private fun panel() = compose.onNodeWithTag("panel")

    private fun panelWidth(): Float = panel().fetchSemanticsNode().boundsInRoot.width

    private fun settleOpen() {
        compose.mainClock.autoAdvance = false
        repeat(60) { compose.mainClock.advanceTimeByFrame() }
    }

    private fun advanceFrames(count: Int = 180) {
        repeat(count) { compose.mainClock.advanceTimeByFrame() }
    }

    /** Samples the drawn page on every frame from [action] until the overlay has left composition. */
    private fun pageFramesUntilGone(action: () -> Unit): List<Float> {
        action()
        val values = mutableListOf<Float>()
        fun sample() {
            if (dialogPresent()) values += scrimCoverage()
        }
        sample()
        var guard = 0
        while (dialogPresent() && guard++ < 240) {
            compose.mainClock.advanceTimeByFrame()
            sample()
        }
        assertTrue("the overlay left composition within 240 frames", guard < 240)
        return values
    }

    private fun assertOnlyLightens(values: List<Float>, what: String) {
        assertTrue("$what: sampled only ${values.size} frames: $values", values.size >= 2)
        values.zipWithNext().forEachIndexed { index, (before, after) ->
            assertTrue(
                "$what: frame ${index + 1} got darker ($before -> $after) in $values",
                after <= before + 0.004f,
            )
        }
        assertTrue("$what: the page never got lighter: $values", values.last() <= values.first() - 0.01f)
    }

    @Test
    fun hardFlingOnlyLightensTheScrimUntilTheOverlayLeaves() {
        var open by mutableStateOf(true)
        var dismissals = 0
        compose.setContent { Sheet(open, { dismissals++; open = false }) }
        settleOpen()
        val width = panelWidth()
        panel().performTouchInput {
            down(Offset(width / 2f, 40f))
            moveBy(Offset(0f, 40f), 10)
            moveBy(Offset(0f, 40f), 10)
        }
        val frames = pageFramesUntilGone { panel().performTouchInput { up() } }
        assertOnlyLightens(frames, "hard fling")
        assertEquals("the fling dismissed once", 1, dismissals)
        assertTrue("the sheet window left composition", !dialogPresent())
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }

    @Test
    fun slowDragPastTheThresholdOnlyLightensTheScrimUntilTheOverlayLeaves() {
        var open by mutableStateOf(true)
        var dismissals = 0
        compose.setContent { Sheet(open, { dismissals++; open = false }) }
        settleOpen()
        val width = panelWidth()
        panel().performTouchInput {
            down(Offset(width / 2f, 30f))
            repeat(20) { moveBy(Offset(0f, 13f), 40) }
        }
        val frames = pageFramesUntilGone { panel().performTouchInput { up() } }
        assertOnlyLightens(frames, "slow drag past the threshold")
        assertEquals("the drag dismissed once", 1, dismissals)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }

    @Test
    fun closeButtonOnlyLightensTheScrimUntilTheOverlayLeaves() {
        var open by mutableStateOf(true)
        var dismissals = 0
        compose.setContent { Sheet(open, { dismissals++; open = false }) }
        settleOpen()
        val frames = pageFramesUntilGone { compose.onNodeWithContentDescription("Close").performClick() }
        assertOnlyLightens(frames, "the close button")
        assertEquals(1, dismissals)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }

    @Test
    fun scrimTapOnlyLightensTheScrimUntilTheOverlayLeaves() {
        var open by mutableStateOf(true)
        var dismissals = 0
        compose.setContent { Sheet(open, { dismissals++; open = false }) }
        settleOpen()
        val frames = pageFramesUntilGone {
            compose.onNode(isDialog()).performTouchInput { click(Offset(4f, 4f)) }
        }
        assertOnlyLightens(frames, "a scrim tap")
        assertEquals(1, dismissals)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }

    @Test
    fun systemBackOnlyLightensTheScrimUntilTheOverlayLeaves() {
        var open by mutableStateOf(true)
        var dismissals = 0
        compose.setContent { Sheet(open, { dismissals++; open = false }) }
        settleOpen()
        val frames = pageFramesUntilGone {
            (ShadowDialog.getLatestDialog() as ComponentDialog).onBackPressedDispatcher.onBackPressed()
        }
        assertOnlyLightens(frames, "system Back")
        assertEquals(1, dismissals)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }

    @Test
    fun hardFlingFromFullOnlyLightensTheScrimUntilTheOverlayLeaves() {
        var open by mutableStateOf(true)
        var dismissals = 0
        compose.setContent { Sheet(open, { dismissals++; open = false }, setOf(WeaveSheetDetent.Half, WeaveSheetDetent.Full)) }
        settleOpen()
        compose.onNodeWithTag(SHEET_HANDLE_TAG).performSemanticsAction(SemanticsActions.Expand) { it() }
        Snapshot.sendApplyNotifications()
        advanceFrames()
        assertTrue("the sheet is at Full: " + visibleHeight(), visibleHeight() > 500f)
        val width = panelWidth()
        panel().performTouchInput {
            down(Offset(width / 2f, 30f))
            repeat(4) { moveBy(Offset(0f, 120f), 8) }
        }
        val frames = pageFramesUntilGone { panel().performTouchInput { up() } }
        assertOnlyLightens(frames, "a hard fling from Full")
        assertEquals(1, dismissals)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }

    @Test
    fun fullScreenSheetCloseOnlyLightensTheScrimUntilTheOverlayLeaves() {
        var open by mutableStateOf(true)
        var dismissals = 0
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                WeaveFullScreenSheet(open, { dismissals++; open = false }, "New task", "Create", {}) {
                    WeaveText("Form")
                }
            }
        }
        settleOpen()
        val frames = pageFramesUntilGone { compose.onNodeWithContentDescription("Close").performClick() }
        assertOnlyLightens(frames, "the full-screen sheet's close button")
        assertEquals(1, dismissals)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }

    @Test
    fun refusedFlingBringsTheSheetAndScrimBackTogetherOnTheGentleSpring() {
        var open by mutableStateOf(true)
        var dismissals = 0
        compose.setContent { Sheet(open, { dismissals++ }) }
        settleOpen()
        val width = panelWidth()
        val fullScrim = scrimCoverage()
        panel().performTouchInput {
            down(Offset(width / 2f, 40f))
            moveBy(Offset(0f, 40f), 10)
            moveBy(Offset(0f, 40f), 10)
        }
        panel().performTouchInput { up() }
        val heights = mutableListOf<Float>()
        val alphas = mutableListOf<Float>()
        var guard = 0
        while (guard++ < 240) {
            compose.mainClock.advanceTimeByFrame()
            heights += visibleHeight()
            alphas += scrimCoverage()
            if (dismissals > 0 && heights.size > 10 && heights.last() >= 318f && alphas.last() >= fullScrim * 0.98f) break
        }
        assertEquals("the refused dismissal was reported once", 1, dismissals)
        assertEquals("the sheet returned to its stop", 320f, heights.last(), 2f)
        assertTrue("the scrim returned to full: " + alphas.last() + " of " + fullScrim, alphas.last() >= fullScrim * 0.98f)
        val reachedBottom = heights.indexOfFirst { it <= 0.5f }
        assertTrue("the sheet fell to the bottom first: $heights", reachedBottom >= 0)
        val restoreStart = heights.drop(reachedBottom).indexOfFirst { it > 0.5f }.let { offset ->
            if (offset >= 0) reachedBottom + offset else -1
        }
        assertTrue("the sheet started back: $heights", restoreStart >= 0)
        val restoreHeights = heights.drop(restoreStart).takeWhile { it < 315f }
        val restoreAlphas = alphas.drop(restoreStart).take(restoreHeights.size)
        assertTrue("height and scrim come back over several frames: $restoreHeights", restoreHeights.distinct().size >= 4)
        assertTrue(
            "the scrim restores alongside the sheet: $restoreAlphas",
            restoreAlphas.any { it > fullScrim * 0.05f && it < fullScrim * 0.95f },
        )
        restoreHeights.forEachIndexed { index, h ->
            val expected = fullScrim * (h / 320f)
            val actual = restoreAlphas.getOrNull(index) ?: -1f
            assertTrue(
                "scrim follows the sheet on gentle at frame $index: height $h ($expected) scrim $actual",
                abs(actual - expected) <= 0.03f,
            )
        }
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }

    @Test
    fun reopeningAtOnceAfterAFlingShowsTheSheetAndFullScrimAgain() {
        var open by mutableStateOf(true)
        var dismissals = 0
        compose.setContent { Sheet(open, { dismissals++; open = false }) }
        settleOpen()
        val width = panelWidth()
        panel().performTouchInput {
            down(Offset(width / 2f, 40f))
            moveBy(Offset(0f, 40f), 10)
            moveBy(Offset(0f, 40f), 10)
        }
        val fullScrim = scrimCoverage()
        panel().performTouchInput { up() }
        var guard = 0
        while (dismissals == 0 && guard++ < 180) compose.mainClock.advanceTimeByFrame()
        assertEquals(1, dismissals)
        compose.mainClock.advanceTimeByFrame()
        assertTrue("the overlay is still leaving when it is asked back", dialogPresent())
        open = true
        Snapshot.sendApplyNotifications()
        advanceFrames()
        assertTrue("the reopened sheet stays composed", dialogPresent())
        assertEquals("the reopened sheet is at its stop", 320f, visibleHeight(), 2f)
        assertTrue("the reopened scrim is full: " + scrimCoverage(), scrimCoverage() >= fullScrim * 0.98f)
        assertEquals("reopening does not dismiss again", 1, dismissals)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }
}
