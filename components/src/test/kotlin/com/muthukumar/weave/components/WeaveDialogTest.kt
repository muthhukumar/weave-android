package com.muthukumar.weave.components

import androidx.activity.ComponentDialog
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveOverlayWindow
import com.muthukumar.weave.WeaveScrimAndPanel
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.testing.weaveWindowSnapshot
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.shadows.ShadowDialog

/** The dialog: its window, its exit, and the button that confirms. */
@RunWith(RobolectricTestRunner::class)
class WeaveDialogTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun dialogWindow() = compose.weaveWindowSnapshot("WeaveDialog", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        WeaveDialog(true, {}, "Delete project?", text = "Its 12 tasks go too.", confirmText = "Delete", onConfirm = {}, danger = true)
    }
    /** Every modal window leaves the system's window animation and dim off: the scrim and the motion are Weave's. */
    @Test
    fun overlayWindowsTurnOffSystemAnimationAndDim() {
        var which by mutableStateOf(0)
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveDialog(which == 0, {}, "Dialog")
                WeaveSheet(which == 1, {}, title = "Sheet") {}
                WeaveFullScreenSheet(which == 2, {}, "Full", null, {}) {}
            }
        }
        for (i in 0..2) {
            which = i
            compose.waitForIdle()
            val attributes = ShadowDialog.getLatestDialog().window!!.attributes
            assertEquals("window animation of overlay $i", 0, attributes.windowAnimations)
            assertEquals("dim of overlay $i", 0f, attributes.dimAmount, 0f)
        }
    }
    /**
     * A closing dialog plays its exit: its window stays up while the card fades and shrinks a little, frame by
     * frame, and only goes once it is invisible. It never slides.
     */
    @Test
    fun dialogStaysMountedThroughItsExit() {
        var visible by mutableStateOf(true)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = false) { WeaveDialog(visible, { visible = false }, "Delete project?", Modifier.testTag("card")) }
        }
        compose.mainClock.advanceTimeBy(2_000)
        val rest = compose.onNodeWithTag("card").fetchSemanticsNode().boundsInRoot
        visible = false
        Snapshot.sendApplyNotifications()
        val exit = mutableListOf<Rect>()
        repeat(120) {
            compose.mainClock.advanceTimeByFrame()
            compose.onAllNodesWithTag("card").fetchSemanticsNodes().singleOrNull()?.let { exit += it.boundsInRoot }
        }
        assertTrue("only ${exit.size} exit frames", exit.size >= 8)
        compose.onNodeWithTag("card").assertDoesNotExist()
        for (frame in exit) {
            assertEquals("stays centred", rest.center.y, frame.center.y, 1f)
            assertTrue("scales to ${frame.width / rest.width}", frame.width / rest.width in 0.965f..1.001f)
        }
        assertTrue("shrinks as it leaves", exit.last().width < rest.width)
    }
    /** A window that says Back is not its business swallows the press: the window stays and nothing is dismissed. */
    @Test
    fun aWindowWithDismissOnBackOffSwallowsBack() {
        var dismissed = 0
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveOverlayWindow(true, { dismissed++ }, dismissOnBack = false) { transition ->
                    WeaveScrimAndPanel(transition, null, Alignment.Center, Weave.motion.dialog()) {
                        WeaveSurface(Modifier.size(120.dp).testTag("card")) {}
                    }
                }
            }
        }
        compose.waitForIdle()
        (ShadowDialog.getLatestDialog() as ComponentDialog).onBackPressedDispatcher.onBackPressed()
        compose.waitForIdle()
        assertEquals(0, dismissed)
        compose.onNodeWithTag("card").assertExists()
    }

    @Test
    fun backReachesOnDismissRequestByDefault() {
        var dismissed = 0
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveOverlayWindow(true, { dismissed++ }) { transition ->
                    WeaveScrimAndPanel(transition, null, Alignment.Center, Weave.motion.dialog()) { WeaveText("Body") }
                }
            }
        }
        compose.waitForIdle()
        (ShadowDialog.getLatestDialog() as ComponentDialog).onBackPressedDispatcher.onBackPressed()
        assertEquals(1, dismissed)
    }

    /** The frame a closing window leaves on, measured on the code the primitives were moved from: it may not grow. */
    @Test
    fun aClosingDialogLeavesOnTheFrameItAlwaysHas() {
        var visible by mutableStateOf(true)
        compose.mainClock.autoAdvance = false
        compose.setContent { NorthstarTheme(reduceMotion = false) { WeaveDialog(visible, { visible = false }, "Delete project?") } }
        compose.mainClock.advanceTimeBy(2_000)
        compose.mainClock.advanceTimeByFrame()
        visible = false
        Snapshot.sendApplyNotifications()
        assertEquals(13, framesUntilGone(isDialog()))
    }

    private fun framesUntilGone(window: SemanticsMatcher): Int {
        var frames = 0
        while (compose.onAllNodes(window, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() && frames < 500) {
            compose.mainClock.advanceTimeByFrame()
            frames++
        }
        return frames
    }

    @Test
    fun dialogConfirms() {
        var confirmed = false
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveDialog(true, {}, "Delete project?", text = "Its tasks go too.", confirmText = "Delete", onConfirm = { confirmed = true }, danger = true)
            }
        }
        compose.onNodeWithText("Its tasks go too.").assertExists()
        compose.onNodeWithText("Delete").performClick()
        assertTrue(confirmed)
    }
}
