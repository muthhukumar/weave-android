package com.muthukumar.weave.components

import android.content.Context
import android.graphics.Rect
import android.os.Looper
import android.view.View
import android.view.accessibility.AccessibilityManager
import android.view.accessibility.AccessibilityNodeInfo
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeUp
import androidx.test.core.app.ApplicationProvider
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import java.time.Duration
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

/** Messages and the snackbar host: what shows, for how long, and what ends it. */
@RunWith(RobolectricTestRunner::class)
class WeaveSnackbarHostTest {
    @get:Rule val compose = createComposeRule()

    /** The one screenshot of the snackbar and the banner together; both components keep it in step. */
    @Test
    fun messages() = compose.weaveSnapshot("WeaveMessages", weaveVariants(TestThemes.all)) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
            WeaveBanner("You're offline. Changes sync later.", tone = WeaveTone.Warning, onDismiss = {})
            WeaveSnackbar("Task deleted", actionLabel = "Undo")
            WeaveSnackbarHost(remember { WeaveSnackbarHostState() })
        }
    }

    @Test
    fun snackbarActionIsReported() {
        val state = WeaveSnackbarHostState()
        val results = mutableListOf<WeaveSnackbarResult>()
        compose.pause()
        compose.showHost { Box(Modifier.fillMaxSize()) { Host(state, "Task deleted", "Undo", results) } }
        compose.onNodeWithText("Task deleted").assertExists()
        compose.onNodeWithText("Undo").performClick()
        advance(200)
        assertEquals(listOf(WeaveSnackbarResult.ActionPerformed), results)
    }

    /** Two deletes in a row: the second message takes the first one's place, with its own working action. */
    @Test
    fun aNewSnackbarReplacesTheOneShowing() {
        val state = WeaveSnackbarHostState()
        val first = mutableListOf<WeaveSnackbarResult>()
        compose.pause()
        compose.showHost {
            // Both start at once, as two screens asking for a snackbar in the same frame do.
            LaunchedEffect(Unit) { first += state.show("Deleted A", "Undo") }
            LaunchedEffect(Unit) { first += state.show("Deleted B", "Undo") }
            WeaveSnackbarHost(state)
        }
        advance(400)
        assertEquals("the first caller hears Dismissed once", listOf(WeaveSnackbarResult.Dismissed), first)
        compose.onNodeWithText("Deleted A").assertDoesNotExist()
        compose.onNodeWithText("Deleted B").assertExists()
        compose.onNodeWithText("Undo").performClick()
        advance(200)
        assertEquals(listOf(WeaveSnackbarResult.Dismissed, WeaveSnackbarResult.ActionPerformed), first)
    }


    /** The host's new message rises sixteen dp into place while it fades in. */
    @Test
    fun theSnackbarRisesSixteenDpAsItFadesIn() {
        val state = WeaveSnackbarHostState()
        var show by mutableStateOf(false)
        var background = androidx.compose.ui.graphics.Color.Unspecified
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                background = Weave.colors.background
                LaunchedEffect(show) { if (show) state.show("Saved") }
                Box(Modifier.fillMaxSize().background(background).testTag("page")) {
                    WeaveSnackbarHost(state, Modifier.align(Alignment.BottomCenter).testTag("host"))
                }
            }
        }
        compose.mainClock.advanceTimeByFrame()
        show = true
        Snapshot.sendApplyNotifications()
        val tops = mutableListOf<Float>()
        val samples = mutableListOf<Int>()
        var density = 1f
        repeat(36) {
            compose.mainClock.advanceTimeByFrame()
            val node = compose.onAllNodesWithText("Saved", useUnmergedTree = true).fetchSemanticsNodes().firstOrNull() ?: return@repeat
            density = node.layoutInfo.density.density
            val b = node.boundsInRoot
            val hostTop = compose.onNodeWithTag("host").fetchSemanticsNode().boundsInRoot.top
            // Relative to the host's top, the words only travel by the 16dp rise (the host height grows separately).
            val relative = (b.top - hostTop) / density
            if (relative < 100f) tops += relative
            // A little left of the words is the snackbar's ground, so its fade reads as a colour against the page.
            val map = compose.onNodeWithTag("page").captureToImage().toPixelMap()
            val x = (b.left - 8f * density).toInt().coerceIn(0, map.width - 1)
            val y = (b.center.y).toInt().coerceIn(0, map.height - 1)
            samples += map[x, y].hashCode()
        }
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        assertTrue("the snackbar was on screen", tops.size > 8)
        val travel = tops.max() - tops.min()
        assertEquals("it rises about 16dp: $tops", 16f, travel, 2f)
        assertTrue("the rise moves over frames: $tops", tops.distinct().size > 2)
        assertTrue("it fades through intermediate colours: $samples", samples.distinct().size > 2)
    }

    /** A cancelled caller takes its own snackbar away. */
    @Test
    fun aCancelledCallerRemovesItsOwnSnackbar() {
        val state = WeaveSnackbarHostState()
        var show by mutableStateOf(0)
        compose.pause()
        compose.showHost {
            LaunchedEffect(show) { if (show == 0) state.show("Saving…") }
            WeaveSnackbarHost(state)
        }
        advance(200)
        compose.onNodeWithText("Saving…").assertExists()
        show = 1
        advance(1_000)
        compose.onNodeWithText("Saving…").assertDoesNotExist()
        assertTrue("nothing is left showing", state.current == null)
    }

    /** Auto without an action: the short time, exactly. */
    @Test
    fun anAutoSnackbarWithoutAnActionEndsAfterTheShortTime() {
        val results = snackbar(message = "Saved")
        advance(Weave.timing.snackbarShort - 400)
        assertEquals("still showing before the short time", emptyList<WeaveSnackbarResult>(), results)
        advance(400)
        assertEquals(listOf(WeaveSnackbarResult.Dismissed), results)
    }

    /** Auto with an action: the long time, so the action can be reached. */
    @Test
    fun anAutoSnackbarWithAnActionEndsAfterTheLongTime() {
        val results = snackbar(message = "Task deleted", actionLabel = "Undo")
        advance(Weave.timing.snackbarLong - 400)
        assertEquals("still showing before the long time", emptyList<WeaveSnackbarResult>(), results)
        advance(400)
        assertEquals(listOf(WeaveSnackbarResult.Dismissed), results)
    }

    /** An explicit Short stays short even with an action. */
    @Test
    fun anExplicitShortDoesNotBecomeLongForAnAction() {
        val results = snackbar(message = "Copied", actionLabel = "Undo", duration = WeaveSnackbarDuration.Short)
        advance(Weave.timing.snackbarShort - 400)
        assertEquals("still showing", emptyList<WeaveSnackbarResult>(), results)
        advance(400)
        assertEquals(listOf(WeaveSnackbarResult.Dismissed), results)
    }

    /** An explicit Long stays long even with nothing to answer. */
    @Test
    fun anExplicitLongStaysLongWithoutAnAction() {
        val results = snackbar(message = "Saving", duration = WeaveSnackbarDuration.Long)
        advance(Weave.timing.snackbarShort + 400)
        assertEquals("still showing after the short time", emptyList<WeaveSnackbarResult>(), results)
        advance(Weave.timing.snackbarLong)
        assertEquals(listOf(WeaveSnackbarResult.Dismissed), results)
    }

    /** Indefinite stays until something ends it. */
    @Test
    fun anIndefiniteSnackbarWaitsForItsAction() {
        val results = snackbar(message = "Recording", actionLabel = "Stop", duration = WeaveSnackbarDuration.Indefinite)
        advance(30_000)
        assertEquals("still showing after half a minute", emptyList<WeaveSnackbarResult>(), results)
        compose.onNodeWithText("Stop").performClick()
        advance(200)
        assertEquals(listOf(WeaveSnackbarResult.ActionPerformed), results)
    }

    /**
     * A finger down stops the clock where it is: two seconds in, ten seconds held, and the two seconds that were left
     * after letting go — not another four.
     */
    @Test
    fun holdingItStopsTheClockAndCarriesOnWithTheTimeLeft() {
        val results = snackbar(message = "Task deleted", actionLabel = "Undo", duration = WeaveSnackbarDuration.Short)
        advance(2_000)
        compose.onNodeWithText("Task deleted").performTouchInput { down(center) }
        compose.mainClock.advanceTimeByFrame()
        advance(10_000)
        assertEquals("the clock waits while it is held", emptyList<WeaveSnackbarResult>(), results)
        compose.onNodeWithText("Task deleted").performTouchInput { up() }
        advance(200)
        advance(1_200)
        assertEquals("it still has the last of its time", emptyList<WeaveSnackbarResult>(), results)
        advance(900)
        assertEquals("it ends with the two seconds it had left, not from the start", listOf(WeaveSnackbarResult.Dismissed), results)
    }

    /** Keyboard focus on the action stops the clock too, so a keyboard user can reach it. */
    @Test
    fun keyboardFocusOnTheActionStopsTheClock() {
        val state = WeaveSnackbarHostState()
        val results = mutableListOf<WeaveSnackbarResult>()
        compose.pause()
        compose.showHost {
            // Keyboard mode, as a keyboard user has it, and a button below to move focus away from the action.
            val manager = LocalInputModeManager.current
            LaunchedEffect(manager) { manager.requestInputMode(InputMode.Keyboard) }
            Column {
                LaunchedEffect(Unit) { results += state.show("Task deleted", "Undo", duration = WeaveSnackbarDuration.Short) }
                WeaveSnackbarHost(state)
                WeaveButton("Elsewhere", {}, Modifier.testTag("elsewhere"))
            }
        }
        advance(2_000)
        focusableAction("Undo").requestFocus()
        advance(200)
        advance(20_000)
        assertEquals("the clock waits while its action is focused", emptyList<WeaveSnackbarResult>(), results)
        compose.onNodeWithTag("elsewhere", useUnmergedTree = true).requestFocus()
        advance(200)
        advance(2_400)
        assertEquals("it ends with the time it had left", listOf(WeaveSnackbarResult.Dismissed), results)
    }

    /** With reduce motion on, a snackbar still stays its full time. */
    @Test
    fun theClockKeepsItsFullTimeUnderReduceMotion() {
        val results = snackbar(message = "Task deleted", actionLabel = "Undo", reduceMotion = true)
        advance(Weave.timing.snackbarLong - 400)
        assertEquals("still showing under reduce motion", emptyList<WeaveSnackbarResult>(), results)
        advance(400)
        assertEquals(listOf(WeaveSnackbarResult.Dismissed), results)
    }

    /**
     * With the system's animation scale at 0, the countdown still takes its whole time: a snackbar's time is
     * information, so the host plays it in real time and the animation scale cannot skip it.
     */
    @Test
    fun theSnackbarClockKeepsRealTimeWithAnimationsSwitchedOff() {
        val remaining = Animatable(1_000f)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                val whole = Weave.motion.countdown(1_000)
                LaunchedEffect(whole) {
                    // The device's "animations off": Compose plays every animation in one frame in this context.
                    withContext(ZeroAnimationScale) { runSnackbarCountdown(remaining, whole) }
                }
            }
        }
        compose.mainClock.advanceTimeByFrame()
        assertTrue("it was not played out in the first frame: ${remaining.value}", remaining.value > 900f)
        compose.mainClock.advanceTimeBy(500)
        assertTrue("about half the time is left, not none: ${remaining.value}", remaining.value in 300f..700f)
        compose.mainClock.advanceTimeBy(600)
        assertEquals("and it ends at its own time", 0f, remaining.value, 0.001f)
    }

    /** What the device gives an animation when its animation scale is 0: one frame for the whole thing. */
    private object ZeroAnimationScale : MotionDurationScale {
        override val scaleFactor: Float get() = 0f
    }

    /** With a screen reader on, a snackbar offering an action takes Android's recommended time. */
    @Test
    fun withAScreenReaderTheActionGetsTheRecommendedTime() {
        val accessibility = ApplicationProvider.getApplicationContext<Context>()
            .getSystemService(AccessibilityManager::class.java)
        shadowOf(accessibility).setTouchExplorationEnabled(true)
        shadowOf(accessibility).setInteractiveUiTimeout(15_000)
        val results = snackbar(message = "Task deleted", actionLabel = "Undo")
        advance(10_000)
        assertEquals("the recommended time is longer than the theme's", emptyList<WeaveSnackbarResult>(), results)
        advance(5_400)
        assertEquals(listOf(WeaveSnackbarResult.Dismissed), results)
    }

    /** A snackbar with nothing to reach takes the theme's time even with a screen reader on. */
    @Test
    fun withoutAnActionTheRecommendedTimeDoesNotApply() {
        val accessibility = ApplicationProvider.getApplicationContext<Context>()
            .getSystemService(AccessibilityManager::class.java)
        shadowOf(accessibility).setTouchExplorationEnabled(true)
        shadowOf(accessibility).setInteractiveUiTimeout(15_000)
        val results = snackbar(message = "Saved")
        advance(Weave.timing.snackbarShort + 400)
        assertEquals(listOf(WeaveSnackbarResult.Dismissed), results)
    }

    /** Android's "time to take action" setting is for anyone who needs it, not only with a screen reader on. */
    @Test
    fun theTimeAPersonAskedAndroidForCountsWithoutAScreenReader() {
        val accessibility = ApplicationProvider.getApplicationContext<Context>()
            .getSystemService(AccessibilityManager::class.java)
        shadowOf(accessibility).setInteractiveUiTimeout(15_000)
        val results = snackbar(message = "Task deleted", actionLabel = "Undo")
        advance(14_000)
        assertEquals("still there after 14 of the 15 seconds", emptyList<WeaveSnackbarResult>(), results)
    }

    /** The caller gets its answer also when no host is on the screen: "deleted for good" must not wait for one for ever. */
    @Test
    fun showStillEndsWhenTheHostHasGone() {
        val state = WeaveSnackbarHostState()
        val results = mutableListOf<WeaveSnackbarResult>()
        var hosted by mutableStateOf(true)
        compose.pause()
        compose.showHost {
            LaunchedEffect(Unit) { results += state.show("Task deleted", "Undo") }
            if (hosted) WeaveSnackbarHost(state)
        }
        hosted = false
        advance(1_000)
        assertEquals(emptyList<WeaveSnackbarResult>(), results)
        advance(Weave.timing.snackbarLong + 1_000)
        assertEquals(listOf(WeaveSnackbarResult.Dismissed), results)
    }

    /** The same when there was never a host: the caller is answered after the plain time. */
    @Test
    fun showEndsWhenThereWasNeverAHost() {
        val state = WeaveSnackbarHostState()
        val results = mutableListOf<WeaveSnackbarResult>()
        val main = CoroutineScope(Dispatchers.Main.immediate)
        compose.setContent {}
        compose.runOnUiThread { main.launch { results += state.show("Task deleted", "Undo") } }
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(Weave.timing.snackbarLong + 1_000))
        main.cancel()
        assertEquals(listOf(WeaveSnackbarResult.Dismissed), results)
    }

    /** Pulled one way and flung back the other: the person changed their mind, so it glides back. */
    @Test
    fun aFlingBackTheOtherWayKeepsIt() {
        val results = snackbar(message = "Task deleted", actionLabel = "Undo", duration = WeaveSnackbarDuration.Indefinite)
        val width = compose.onNodeWithText("Task deleted").fetchSemanticsNode().size.width
        compose.onNodeWithText("Task deleted").performTouchInput {
            down(center)
            repeat(8) { moveBy(Offset(width * 0.1f, 0f), 16) }
            repeat(3) { moveBy(Offset(-width * 0.15f, 0f), 8) }
            up()
        }
        advance(1_000)
        assertEquals(emptyList<WeaveSnackbarResult>(), results)
    }

    /** A sideways swipe ends it as Dismissed and never runs its action. */
    @Test
    fun swipingSidewaysDismissesWithoutRunningTheAction() {
        val results = snackbar(message = "Task deleted", actionLabel = "Undo")
        compose.onNodeWithText("Task deleted").performTouchInput { swipeLeft() }
        advance(1_000)
        assertEquals(listOf(WeaveSnackbarResult.Dismissed), results)
    }

    /** Indefinite with no action can still be swiped away. */
    @Test
    fun anIndefiniteSnackbarWithoutAnActionCanBeSwipedAway() {
        val results = snackbar(message = "Recording", duration = WeaveSnackbarDuration.Indefinite)
        compose.onNodeWithText("Recording").performTouchInput { swipeLeft() }
        advance(1_000)
        assertEquals(listOf(WeaveSnackbarResult.Dismissed), results)
    }

    /** A small sideways drag is not an intent: it glides back and the snackbar stays. */
    @Test
    fun aSmallSwipeGlidesBack() {
        val results = snackbar(message = "Task deleted", actionLabel = "Undo")
        val width = compose.onNodeWithText("Task deleted").fetchSemanticsNode().size.width
        compose.onNodeWithText("Task deleted").performTouchInput {
            down(center)
            // Slowly, and past the touch slop: a quick flick of the same length is a swipe.
            repeat(10) { moveBy(Offset(width * 0.02f, 0f), 50) }
            up()
        }
        advance(1_000)
        assertEquals("a short swipe does not dismiss", emptyList<WeaveSnackbarResult>(), results)
        compose.onNodeWithText("Task deleted").assertExists()
    }

    /** A vertical scroll that starts on the snackbar still scrolls: the swipe listens sideways only. */
    @Test
    fun aVerticalScrollStartingOnTheSnackbarStillScrolls() {
        val state = WeaveSnackbarHostState()
        var scrolled = 0
        compose.pause()
        compose.showHost {
            val scroll = rememberScrollState()
            LaunchedEffect(scroll) { snapshotFlow { scroll.value }.collect { scrolled = it } }
            Column(Modifier.fillMaxSize().verticalScroll(scroll)) {
                LaunchedEffect(Unit) { state.show("Task deleted", "Undo") }
                WeaveSnackbarHost(state)
                Box(Modifier.height(Weave.space.space18 * 12))
            }
        }
        advance(200)
        compose.onNodeWithText("Task deleted").performTouchInput { swipeUp() }
        advance(1_000)
        assertTrue("the page scrolled under the finger", scrolled > 0)
        compose.onNodeWithText("Task deleted").assertExists()
    }

    /** A screen reader is offered "Dismiss": nobody has to find the edge to swipe. */
    @Test
    fun aScreenReaderCanDismissIt() {
        val state = WeaveSnackbarHostState()
        val results = mutableListOf<WeaveSnackbarResult>()
        compose.pause()
        compose.showHost { Box(Modifier.fillMaxSize()) { Host(state, "Saved", null, results) } }
        val actions = compose.onNodeWithText("Saved").fetchSemanticsNode().config[SemanticsActions.CustomActions]
        assertEquals(listOf("Dismiss"), actions.map { it.label })
        actions.single().action()
        advance(200)
        assertEquals(listOf(WeaveSnackbarResult.Dismissed), results)
    }

    /** The same words twice in a row are two messages, each said once: a new snackbar is a new live region. */
    @Test
    fun theSameMessageTwiceIsAnnouncedTwice() {
        val state = WeaveSnackbarHostState()
        var show by mutableStateOf(1)
        compose.pause()
        compose.showHost {
            LaunchedEffect(show) { state.show("Saved") }
            WeaveSnackbarHost(state)
        }
        advance(400)
        val first = compose.onNodeWithText("Saved").fetchSemanticsNode()
        assertEquals(LiveRegionMode.Polite, first.config[SemanticsProperties.LiveRegion])
        show = 2
        advance(1_000)
        val second = compose.onNodeWithText("Saved").fetchSemanticsNode()
        assertNotEquals("a second snackbar with the same words is a new node", first.id, second.id)
        assertEquals(LiveRegionMode.Polite, second.config[SemanticsProperties.LiveRegion])
    }

    /** The countdown line says nothing to a reader, and the message is still said once. */
    @Test
    fun theCountdownIsNotAnnounced() {
        val state = WeaveSnackbarHostState()
        compose.pause()
        compose.showHost {
            LaunchedEffect(Unit) { state.show("Task deleted", "Undo", countdown = true) }
            WeaveSnackbarHost(state)
        }
        advance(400)
        val node = compose.onNodeWithText("Task deleted").fetchSemanticsNode().config
        assertEquals(LiveRegionMode.Polite, node[SemanticsProperties.LiveRegion])
        assertTrue("no progress is exposed", node.getOrNull(SemanticsProperties.ProgressBarRangeInfo) == null)
    }

    /** Two taps on the action, as fast as a finger can make them, are one action. */
    @Test
    fun twoQuickTapsOnTheActionActOnce() {
        val state = WeaveSnackbarHostState()
        val results = mutableListOf<WeaveSnackbarResult>()
        compose.pause()
        compose.showHost { Box(Modifier.fillMaxSize()) { Host(state, "Task deleted", "Undo", results) } }
        compose.onNodeWithText("Undo").performClick()
        compose.onNodeWithText("Undo").performClick()
        advance(1_000)
        assertEquals(listOf(WeaveSnackbarResult.ActionPerformed), results)
    }

    /** A tap while it is leaving changes nothing: the action already happened, or the snackbar is gone. */
    @Test
    fun aTapDuringTheExitDoesNothing() {
        val state = WeaveSnackbarHostState()
        val results = mutableListOf<WeaveSnackbarResult>()
        compose.pause()
        compose.showHost { Box(Modifier.fillMaxSize()) { Host(state, "Task deleted", "Undo", results) } }
        compose.onNodeWithText("Undo").performClick()
        compose.mainClock.advanceTimeByFrame()
        if (compose.onAllNodesWithText("Undo").fetchSemanticsNodes().isNotEmpty()) compose.onNodeWithText("Undo").performClick()
        advance(1_000)
        assertEquals(listOf(WeaveSnackbarResult.ActionPerformed), results)
    }

    /**
     * The focusable node holding [label] in a control's subtree. Requesting focus has to go through the unmerged tree:
     * a merged node carries the action but a request made on it does not reach the focus target.
     */
    private fun focusableAction(label: String): SemanticsNodeInteraction = compose.onNode(
        SemanticsMatcher("a focus target holding \"$label\"") { node ->
            node.config.getOrNull(SemanticsActions.RequestFocus) != null && holdsText(node, label)
        },
        useUnmergedTree = true,
    )

    private fun holdsText(node: SemanticsNode, label: String): Boolean =
        node.config.getOrNull(SemanticsProperties.Text)?.any { it.text == label } == true ||
            node.children.any { holdsText(it, label) }

    /**
     * The platform's own nodes, not just Compose's semantics: the message is said once, politely, and the action is a
     * button of its own with a 48dp target, while "Dismiss" is an action beside it.
     */
    @Test
    fun thePlatformNodesSayTheMessageOnceAndOfferDismiss() {
        var view: View? = null
        val state = WeaveSnackbarHostState()
        compose.pause()
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                LaunchedEffect(Unit) {
                    state.show("Task deleted", "Undo", duration = WeaveSnackbarDuration.Indefinite, countdown = true)
                }
                view = LocalView.current
                WeaveSnackbarHost(state)
            }
        }
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(400)
        compose.waitForIdle()
        val provider = requireNotNull(view?.accessibilityNodeProvider) { "the window has no accessibility provider" }

        fun info(text: String): AccessibilityNodeInfo {
            val node = compose.onNodeWithText(text).fetchSemanticsNode()
            return requireNotNull(provider.createAccessibilityNodeInfo(node.id)) { "the node for \"$text\" is not in the tree" }
        }

        val message = info("Task deleted")
        assertEquals("politely", View.ACCESSIBILITY_LIVE_REGION_POLITE, message.liveRegion)
        assertTrue(
            "a reader can dismiss it: ${message.actionList.map { it.label }}",
            message.actionList.any { it.label == "Dismiss" },
        )

        val words = requireNotNull(
            provider.createAccessibilityNodeInfo(compose.onNodeWithText("Task deleted", useUnmergedTree = true).fetchSemanticsNode().id),
        )
        assertEquals("the message is said once, in its own words", "Task deleted", words.text?.toString())
        assertEquals("as a text node", "android.widget.TextView", words.className?.toString())

        val action = info("Undo")
        assertTrue("the action is a button", action.isClickable)
        assertEquals("the action does not repeat the message", null, action.contentDescription?.toString())
        val bounds = Rect()
        action.getBoundsInScreen(bounds)
        assertTrue("its target is at least 48dp tall: ${bounds.height()}", bounds.height() >= 48)
        assertTrue("and wide enough: ${bounds.width()}", bounds.width() >= 48)
    }

    /** Pauses the test clock: a snackbar's life is what the test advances, never real time. */
    private fun ComposeContentTestRule.pause() {
        mainClock.autoAdvance = false
    }

    /** Composes a host whose snackbar starts as the composition does, then settles it into place. */
    private fun ComposeContentTestRule.showHost(content: @Composable () -> Unit) {
        setContent { NorthstarTheme(reduceMotion = true) { content() } }
        waitForIdle()
        mainClock.advanceTimeBy(200)
        waitForIdle()
    }

    private fun advance(millis: Long) {
        compose.mainClock.advanceTimeBy(millis)
        compose.waitForIdle()
    }

    /** A host showing one snackbar whose result is recorded, with the clock paused so the test drives it. */
    private fun snackbar(
        message: String,
        actionLabel: String? = null,
        duration: WeaveSnackbarDuration = WeaveSnackbarDuration.Auto,
        countdown: Boolean = false,
        reduceMotion: Boolean = true,
    ): MutableList<WeaveSnackbarResult> {
        val state = WeaveSnackbarHostState()
        val results = mutableListOf<WeaveSnackbarResult>()
        compose.pause()
        compose.showHost { Box(Modifier.fillMaxSize()) { Host(state, message, actionLabel, results, duration, countdown) } }
        return results
    }
}

/** Shows one snackbar from the composition, so the test clock runs its timer, and records how it ended. */
@Composable
private fun Host(
    state: WeaveSnackbarHostState,
    message: String,
    actionLabel: String?,
    results: MutableList<WeaveSnackbarResult>,
    duration: WeaveSnackbarDuration = WeaveSnackbarDuration.Auto,
    countdown: Boolean = false,
) {
    LaunchedEffect(Unit) {
        results += state.show(message, actionLabel, duration = duration, countdown = countdown)
    }
    WeaveSnackbarHost(state)
}
