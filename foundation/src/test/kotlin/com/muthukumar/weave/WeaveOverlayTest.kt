package com.muthukumar.weave

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import com.muthukumar.weave.preview.TemplateTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Layer 0's overlay window: when it shows and leaves, Back, the scrim, the pane title and its transition. */
@RunWith(RobolectricTestRunner::class)
class WeaveOverlayTest {
    @get:Rule val compose = createComposeRule()

    private val theme = TemplateTheme.definition
    private val light = theme.defaultLight

    @Composable
    private fun Themed(reduce: Boolean = false, content: @Composable () -> Unit) =
        WeaveTheme(theme, mode = light, reduceMotion = reduce, content = content)

    /** A window with a small panel in the middle, the shape every Weave overlay has. */
    @Composable
    private fun Window(
        visible: Boolean,
        onDismissRequest: () -> Unit = {},
        dismissOnBack: Boolean = true,
        paneTitle: String? = null,
        onScrimClick: (() -> Unit)? = null,
        onTransition: (WeaveOverlayTransition) -> Unit = {},
        content: @Composable () -> Unit = {},
    ) {
        WeaveOverlayWindow(visible, onDismissRequest, dismissOnBack = dismissOnBack, paneTitle = paneTitle) { transition ->
            onTransition(transition)
            WeaveScrimAndPanel(transition, onScrimClick, Alignment.Center, Weave.motion.dialog()) {
                WeaveSurface(Modifier.size(120.dp).testTag("panel"), ground = Weave.colors.surface) { content() }
            }
        }
    }

    private fun windowShown() = compose.onAllNodes(isDialog()).fetchSemanticsNodes().isNotEmpty()

    /** The content of a closing overlay must not blank before it has left: the old item stays for the whole exit. */
    @Test
    fun rememberWhileOpenKeepsTheOldTextUntilTheExitHasFinished() {
        var visible by mutableStateOf(true)
        var item by mutableStateOf<String?>("Draft")
        compose.mainClock.autoAdvance = false
        compose.setContent {
            Themed {
                Window(visible, onDismissRequest = { visible = false; item = null }) {
                    val shown = rememberWhileOpen(visible, item)
                    BasicText(shown ?: "nothing")
                }
            }
        }
        compose.mainClock.advanceTimeBy(2_000)
        compose.onNodeWithText("Draft").assertExists()
        // Both change in one frame: the sheet closes while its item is already cleared.
        visible = false
        item = null
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithText("Draft").assertExists()
        compose.mainClock.advanceTimeBy(2_000)
        compose.onNodeWithText("Draft").assertDoesNotExist()
        assertTrue("the window has left too", !windowShown())
    }

    /**
     * Opening again shows the new value at once; the last one never flashes back. Tested on the function itself: a
     * window drops its content when it closes, which would hide a stale value behind a fresh `remember`.
     */
    @Test
    fun rememberWhileOpenNeverShowsTheOldValueNotEvenForOneFrame() {
        var visible by mutableStateOf(true)
        var item by mutableStateOf<String?>("Draft")
        compose.setContent {
            Themed { BasicText(rememberWhileOpen(visible, item) ?: "nothing") }
        }
        compose.onNodeWithText("Draft").assertExists()
        visible = false
        compose.waitForIdle()
        item = null
        visible = true
        compose.waitForIdle()
        compose.onNodeWithText("nothing").assertExists()
        compose.onNodeWithText("Draft").assertDoesNotExist()
    }

    @Test
    fun aPaneTitleIsSetOnlyWhenOneIsGiven() {
        compose.setContent { Themed { Window(true, paneTitle = "Sort by") } }
        compose.waitForIdle()
        val titled = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.PaneTitle), useUnmergedTree = true)
            .fetchSemanticsNodes()
        assertEquals(1, titled.size)
        assertEquals("Sort by", titled.single().config[SemanticsProperties.PaneTitle])
    }

    @Test
    fun noPaneTitleAddsNoSemantics() {
        compose.setContent { Themed { Window(true) } }
        compose.waitForIdle()
        val titled = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.PaneTitle), useUnmergedTree = true)
            .fetchSemanticsNodes()
        assertEquals(0, titled.size)
    }

    /**
     * A scrim with nothing to do still swallows the tap: a control drawn under it is not clicked and nothing closes.
     * (The control lives in the window, wrapped by the scrim, so it is really behind it.)
     */
    @Test
    fun aScrimWithoutAnActionSwallowsTheTap() {
        var clicks = 0
        var closes = 0
        compose.setContent {
            Themed {
                WeaveOverlayWindow(true, { closes++ }) { transition ->
                    Box(Modifier.fillMaxSize()) {
                        WeaveSurface(
                            WeaveAction.Click({ clicks++ }),
                            WeaveIndication.TonalRipple,
                            Modifier.fillMaxSize().testTag("behind"),
                        ) {}
                        WeaveScrimAndPanel(transition, null, Alignment.Center, Weave.motion.dialog()) {
                            WeaveSurface(Modifier.size(120.dp).testTag("panel"), ground = Weave.colors.surface) {}
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
        // The corner of the window is scrim, not panel.
        compose.onNodeWithTag("behind").performTouchInput { click(Offset(4f, 4f)) }
        compose.waitForIdle()
        assertEquals("the tap stops at the scrim", 0, clicks)
        assertEquals(0, closes)
        assertTrue("the window is still there", windowShown())
    }

    @Test
    fun aScrimWithAnActionCallsIt() {
        var closes = 0
        compose.setContent { Themed { Window(true, onScrimClick = { closes++ }) } }
        compose.waitForIdle()
        compose.onNode(isDialog()).performTouchInput { click(Offset(4f, 4f)) }
        compose.waitForIdle()
        assertEquals(1, closes)
    }

    /**
     * A panel with no scrim sits in the page's own layout: it draws nothing behind itself and takes no tap, so the
     * button under it still works. (Inside a window this would not be true: the window takes every touch.)
     */
    @Test
    fun aPanelWithoutAScrimLeavesThePageAroundItTouchableButKeepsItsOwnTaps() {
        var clicks = 0
        var shown by mutableStateOf(true)
        compose.setContent {
            Themed {
                Box(Modifier.size(120.dp)) {
                    WeaveSurface(
                        WeaveAction.Click({ clicks++ }),
                        WeaveIndication.TonalRipple,
                        Modifier.fillMaxSize().testTag("behind"),
                    ) {}
                    WeaveScrimAndPanel(rememberWeaveOverlayTransition(shown), null, Alignment.BottomCenter, Weave.motion.dialog(), scrim = false) {
                        WeaveSurface(Modifier.size(120.dp, 40.dp).testTag("panel"), ground = Weave.colors.surface) {}
                    }
                }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithTag("behind").performTouchInput { click(Offset(centerX, 10f)) }
        assertEquals("the page beside the panel", 1, clicks)
        compose.onNodeWithTag("behind").performTouchInput { click(Offset(centerX, height - 10f)) }
        assertEquals("the panel keeps its own taps", 1, clicks)
        compose.runOnIdle { shown = false }
        compose.waitForIdle()
        compose.onNodeWithTag("panel").assertDoesNotExist()
        compose.onNodeWithTag("behind").performTouchInput { click(Offset(centerX, height - 10f)) }
        assertEquals("nothing is left in the way", 2, clicks)
    }

    @Test
    fun progressRunsFromNothingToOpenAndBack() {
        var visible by mutableStateOf(true)
        var transition: WeaveOverlayTransition? = null
        var first: Float? = null
        compose.mainClock.autoAdvance = false
        compose.setContent {
            Themed(reduce = false) {
                Window(
                    visible,
                    onTransition = {
                        transition = it
                        if (first == null) first = it.progress
                    },
                ) { Box(Modifier.fillMaxSize()) }
            }
        }
        compose.mainClock.advanceTimeBy(2_000)
        assertEquals("nothing before it opens", 0f, first!!, 0f)
        assertEquals("open", 1f, transition!!.progress, 0f)
        visible = false
        Snapshot.sendApplyNotifications()
        repeat(4) { compose.mainClock.advanceTimeByFrame() }
        val closing = transition!!.progress
        assertTrue("goes back from where it was: $closing", closing > 0f && closing < 1f)
        compose.mainClock.advanceTimeBy(2_000)
        assertEquals("closed", 0f, transition!!.progress, 0f)
    }

    @Test
    fun underReduceMotionProgressIsAtItsEndAtOnce() {
        var visible by mutableStateOf(true)
        var transition: WeaveOverlayTransition? = null
        var first: Float? = null
        compose.mainClock.autoAdvance = false
        compose.setContent {
            Themed(reduce = true) {
                Window(
                    visible,
                    onTransition = {
                        transition = it
                        if (first == null) first = it.progress
                    },
                ) { Box(Modifier.fillMaxSize()) }
            }
        }
        assertEquals("nothing before it opens", 0f, first!!, 0f)
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeByFrame()
        assertEquals("at its end at once", 1f, transition!!.progress, 0f)
        visible = false
        Snapshot.sendApplyNotifications()
        repeat(3) { compose.mainClock.advanceTimeByFrame() }
        assertEquals("back at once", 0f, transition!!.progress, 0f)
    }

    /**
     * Reading progress while drawing moves the panel without composing anything again. The transition is the window's
     * own, with its animation; the drawing happens in the test's own window, because a test frame draws no dialog and
     * only Roborazzi's screen capture can draw one.
     */
    @Test
    fun readingProgressWhileDrawingRecomposesNothing() {
        var compositions = 0
        var drawn = -1f
        lateinit var state: MutableTransitionState<Boolean>
        compose.setContent {
            Themed {
                val open = remember { MutableTransitionState(true) }
                state = open
                val transition = rememberWeaveOverlayTransition(open)
                compositions++
                Box(Modifier.fillMaxSize().testTag("body").drawBehind { drawn = transition.progress }) {}
            }
        }
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        draw()
        val open = drawn
        assertEquals("open", 1f, open, 0f)
        state.targetState = false
        Snapshot.sendApplyNotifications()
        repeat(4) { compose.mainClock.advanceTimeByFrame() }
        draw()
        val settledIn = compositions
        val drawnAt = drawn
        assertTrue("the draw read a moving progress: $drawnAt, open $open", drawnAt < open)
        repeat(6) {
            compose.mainClock.advanceTimeByFrame()
            draw()
        }
        assertEquals("no recomposition while it moves", settledIn, compositions)
        assertTrue("every drawn frame read the value of that frame", drawn < drawnAt)
    }

    /** Robolectric does not draw on a test frame: capturing the node draws it, which runs its draw blocks. */
    private fun draw() {
        compose.onNodeWithTag("body", useUnmergedTree = true).captureToImage()
    }
}
