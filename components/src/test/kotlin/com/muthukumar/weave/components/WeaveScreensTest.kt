package com.muthukumar.weave.components

import androidx.activity.BackEventCompat
import androidx.activity.OnBackPressedCallback
import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import kotlin.math.abs
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The screen stack: taps that open once, push and pop, and no empty page in between. */
@RunWith(RobolectricTestRunner::class)
class WeaveScreensTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun screens() = compose.weaveSnapshot("WeaveScreens", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        WeaveScreens(listOf("Inbox", "Task"), Modifier.height(Weave.space.space18 * 2)) { WeaveText(it) }
    }
    /** The second tap lands on the list while the detail is still fading in over it: it opens nothing. */
    @Test
    fun aDoubleTapOnARowOpensItsScreenOnce() = doubleTapOpensOnce(framesBetween = 3)

    /** Nor when it comes before the detail was even composed. */
    @Test
    fun twoTapsInOneFrameOpenAScreenOnce() = doubleTapOpensOnce(framesBetween = 0)

    private fun doubleTapOpensOnce(framesBetween: Int) {
        val screens = WeaveScreensState(listOf("List"))
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                WeaveScreens(screens, Modifier.fillMaxSize()) { name ->
                    if (name == "List") WeaveListRow("Open", onClick = { screens.push("Detail") }) else WeaveText(name)
                }
            }
        }
        compose.mainClock.autoAdvance = false
        val row = compose.onNodeWithText("Open").fetchSemanticsNode().boundsInRoot.center
        repeat(2) {
            compose.onRoot().performTouchInput { down(row); up() }
            repeat(framesBetween) { compose.mainClock.advanceTimeByFrame() }
        }
        assertEquals(listOf("List", "Detail"), screens.stack)
    }
    /**
     * Opening and closing a screen slides both opaque screens the full width together: the detail enters from the
     * end edge while the list leaves past the start edge, and going back is the exact reverse. Neither changes
     * size, and the covered screen stays mounted until the move has finished.
     */
    @Test
    fun screensPushAndPopSlideBothScreensTheFullWidth() {
        var stack by mutableStateOf(listOf("List"))
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                WeaveScreens(stack, Modifier.fillMaxSize()) { name -> Box(Modifier.fillMaxSize().testTag(name)) { WeaveText(name) } }
            }
        }
        compose.mainClock.advanceTimeBy(1000)
        val width = compose.onRoot().fetchSemanticsNode().size.width

        fun left(tag: String): Float? {
            val node = compose.onAllNodesWithTag(tag).fetchSemanticsNodes().singleOrNull() ?: return null
            assertEquals("$tag changed size", width, node.size.width)
            return node.positionInRoot.x
        }

        fun frames(to: List<String>): List<Pair<Float?, Float?>> {
            compose.runOnIdle { stack = to; Snapshot.sendApplyNotifications() }
            return List(60) {
                compose.mainClock.advanceTimeByFrame()
                left("List") to left("Detail")
            }
        }

        val push = frames(listOf("List", "Detail"))
        val arriving = push.mapNotNull { it.second }
        assertTrue("the detail starts off the end edge: ${arriving.max()}px of $width", arriving.max() > width / 2f)
        assertEquals(0f, arriving.last(), 0.5f)
        assertTrue("the detail moves one way: $arriving", arriving.zipWithNext().all { (a, b) -> b <= a + 0.5f })
        val pushedAway = push.mapNotNull { it.first }
        assertTrue("the list leaves past the start edge: $pushedAway", pushedAway.zipWithNext().all { (a, b) -> b <= a + 0.5f })
        assertTrue("the list left the screen", pushedAway.last() < -width / 2f)
        assertEquals("the list is gone at rest", null, push.last().first)

        val pop = frames(listOf("List"))
        val leaving = pop.mapNotNull { it.second }
        assertTrue("the detail leaves past the end edge: $leaving", leaving.zipWithNext().all { (a, b) -> b >= a - 0.5f } && leaving.max() > width / 2f)
        val returning = pop.mapNotNull { it.first }
        assertTrue("the list is there from the first frames", pop.drop(2).all { it.first != null })
        assertTrue("the list slides in from the start edge: $returning", returning.zipWithNext().all { (a, b) -> b >= a - 0.5f })
        assertEquals("the list lands at rest", 0f, returning.last(), 0.5f)
        assertEquals(null, pop.last().second)
    }
    /** No frame of a push or pop shows the empty page: every pixel is one screen, the other, or a blend of them. */
    @Test
    fun screensNeverFlashTheEmptyPage() {
        var stack by mutableStateOf(listOf("Red"))
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                Box(Modifier.height(Weave.space.space18).testTag("screens")) {
                    WeaveScreens(stack) { t -> Box(Modifier.fillMaxSize().background(if (t == "Red") Color.Red else Color.Blue)) }
                }
            }
        }
        compose.mainClock.autoAdvance = false
        for (next in listOf(listOf("Red", "Blue"), listOf("Red"), listOf("Blue"))) {
            stack = next
            Snapshot.sendApplyNotifications()
            repeat(30) { frame ->
                compose.mainClock.advanceTimeByFrame()
                val image = compose.onNodeWithTag("screens").captureToImage().toPixelMap()
                val px = image[image.width / 2, image.height / 2]
                assertTrue("to $next, frame $frame shows $px", abs(px.red + px.blue - 1f) < 0.1f && px.green < 0.1f)
            }
            compose.mainClock.advanceTimeBy(1000)
        }
    }
    /** Replacing the root is a context jump: the new root dissolves in exactly where it is. */
    @Test
    fun resettingTheRootDoesNotMove() {
        val state = WeaveScreensState(listOf("Welcome", "Sign in"))
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                WeaveScreens(state, Modifier.fillMaxSize()) { name -> Box(Modifier.fillMaxSize().testTag(name)) }
            }
        }
        compose.mainClock.advanceTimeBy(1000)
        compose.runOnIdle { state.reset("Home"); Snapshot.sendApplyNotifications() }
        repeat(30) {
            compose.mainClock.advanceTimeByFrame()
            for (tag in listOf("Home", "Sign in")) {
                compose.onAllNodesWithTag(tag).fetchSemanticsNodes().forEach { assertEquals(tag, 0f, it.positionInRoot.x, 0f) }
            }
        }
        compose.mainClock.advanceTimeBy(1000)
        compose.onNodeWithTag("Home").assertExists()
        compose.onNodeWithTag("Sign in").assertDoesNotExist()
    }

    /**
     * The finger seeks the same pop `screenPush(forward = false)` draws: the top screen slides towards the end
     * while the one under it slides in from the start, both moving together.
     */
    @Test
    fun theBackGesturePreviewsThePopUnderTheFinger() {
        var stack by mutableStateOf(listOf("List", "Detail"))
        val driver = compose.setBackStack {
            WeaveScreens(stack, Modifier.fillMaxSize(), onBack = { stack = stack.dropLast(1) }) { name ->
                Box(Modifier.fillMaxSize().testTag(name))
            }
        }
        compose.mainClock.autoAdvance = false
        compose.mainClock.advanceTimeBy(1000)
        driver.start()
        driver.move(0.5f)
        repeat(10) { compose.mainClock.advanceTimeByFrame() }
        val detailNode = compose.onNodeWithTag("Detail").fetchSemanticsNode()
        val detail = detailNode.positionInRoot.x
        val list = compose.onNodeWithTag("List").fetchSemanticsNode().positionInRoot.x
        assertTrue("the detail follows the finger: $detail", detail > 0f)
        assertTrue("the list slides in from the start edge: $list", list < 0f)
        // Both screens move the same eased share of the full width, so they stay joined edge to edge.
        assertEquals("the screens moved together", detailNode.size.width.toFloat(), detail - list, 2f)
        driver.cancel()
        repeat(60) { compose.mainClock.advanceTimeByFrame() }
        assertEquals(0f, compose.onNodeWithTag("Detail").fetchSemanticsNode().positionInRoot.x, 0.5f)
        assertEquals(listOf("List", "Detail"), stack)
    }

    /** Releasing goes on from the finger's picture: never back to the start, never a second run of the pop. */
    @Test
    fun committingTheGestureGoesOnFromWhereTheFingerLeft() {
        var stack by mutableStateOf(listOf("List", "Detail"))
        val driver = compose.setBackStack {
            WeaveScreens(stack, Modifier.fillMaxSize(), onBack = { stack = stack.dropLast(1) }) { name ->
                Box(Modifier.fillMaxSize().testTag(name))
            }
        }
        compose.mainClock.autoAdvance = false
        compose.mainClock.advanceTimeBy(1000)
        driver.start()
        driver.move(0.4f)
        repeat(3) { compose.mainClock.advanceTimeByFrame() }
        val before = compose.onNodeWithTag("Detail").fetchSemanticsNode().positionInRoot.x
        assertTrue("the finger moved the screen: $before", before > 0f)
        driver.release()
        val after = List(20) {
            compose.mainClock.advanceTimeByFrame()
            compose.onAllNodesWithTag("Detail").fetchSemanticsNodes().firstOrNull()?.positionInRoot?.x
        }.filterNotNull()
        assertTrue("continues from $before, never back: $after", after.all { it >= before - 0.5f })
        assertTrue("one way: $after", after.zipWithNext().all { (a, b) -> b >= a - 0.5f })
        compose.mainClock.advanceTimeBy(1000)
        compose.onNodeWithTag("List").assertExists()
        compose.onNodeWithTag("Detail").assertDoesNotExist()
        assertEquals(listOf("List"), stack)
    }

    /** A cancel brings the top screen back, and trying again shows the covered screen again. */
    @Test
    fun aCancelledGestureSpringsBackAndCanBeTriedAgain() {
        var stack by mutableStateOf(listOf("List", "Detail"))
        var runs = 0
        val driver = compose.setBackStack {
            WeaveScreens(stack, Modifier.fillMaxSize(), onBack = { stack = stack.dropLast(1) }) { name ->
                if (name == "List") LaunchedEffect(Unit) { runs++ }
                Box(Modifier.fillMaxSize().testTag(name))
            }
        }
        compose.mainClock.autoAdvance = false
        compose.mainClock.advanceTimeBy(1000)
        driver.start()
        driver.move(0.5f)
        repeat(5) { compose.mainClock.advanceTimeByFrame() }
        driver.cancel()
        repeat(30) { compose.mainClock.advanceTimeByFrame() }
        assertEquals("the list is composed once", 1, runs)
        assertEquals(0f, compose.onNodeWithTag("Detail").fetchSemanticsNode().positionInRoot.x, 0.5f)
        driver.start()
        driver.move(0.5f)
        repeat(5) { compose.mainClock.advanceTimeByFrame() }
        // It had left with the cancel (aCancelledGestureLeavesNothingOfTheCoveredScreen), so it starts once more, not twice.
        assertEquals("the list is there again", 2, runs)
        assertTrue(compose.onNodeWithTag("Detail").fetchSemanticsNode().positionInRoot.x > 0f)
    }

    /** Without a gesture nothing is different: each frame of a push, a pop and a push turned round matches the plain stack. */
    @Test
    fun buttonsMoveTheScreensAsTheyDoWithoutTheGesture() {
        var stack by mutableStateOf(listOf("List"))
        compose.mainClock.autoAdvance = false
        compose.setBackStack {
            Column {
                for (predictive in listOf(true, false)) {
                    WeaveScreens(stack, Modifier.height(Weave.space.space18), onBack = {}, predictiveBack = predictive) { name ->
                        Box(Modifier.fillMaxSize().testTag("$name $predictive"))
                    }
                }
            }
        }
        compose.mainClock.advanceTimeBy(1000)
        fun left(tag: String) = compose.onAllNodesWithTag(tag).fetchSemanticsNodes().singleOrNull()?.positionInRoot?.x ?: -1f
        fun compare(what: String, to: List<String>, frames: Int) {
            compose.runOnIdle { stack = to; Snapshot.sendApplyNotifications() }
            val both = List(frames) { compose.mainClock.advanceTimeByFrame(); left("Detail true") to left("Detail false") }
            // The gesture's transition starts a frame later, which nobody sees; the way it goes is the same.
            val same = both.zipWithNext().all { (a, b) -> abs(b.first - a.second) < 2f || abs(b.first - b.second) < 2f }
            assertTrue("$what differs: $both", same)
        }
        compare("push", listOf("List", "Detail"), 60)
        compare("pop", listOf("List"), 60)
        // Turned round half way, the two keep a different momentum; each must go on without a jump and end gone.
        compare("push", listOf("List", "Detail"), 6)
        val width = compose.onNodeWithTag("List true").fetchSemanticsNode().size.width
        compose.runOnIdle { stack = listOf("List"); Snapshot.sendApplyNotifications() }
        val turned = List(60) { compose.mainClock.advanceTimeByFrame(); left("Detail true") }
        val moving = turned.takeWhile { it >= 0f }
        assertTrue(
            "it jumps: $turned",
            moving.zipWithNext().all { (a, b) -> abs(a - b) <= width * 0.2f } && moving.last() > width * 0.15f,
        )
        assertEquals(-1f, turned.last(), 0f)
    }

    /** After a cancel the covered screen is gone again: its own Back handler must not take the next Back. */
    @Test
    fun aCancelledGestureLeavesNothingOfTheCoveredScreen() {
        var stack by mutableStateOf(listOf("List", "Detail"))
        var searchClosed = false
        val driver = compose.setBackStack {
            WeaveScreens(stack, Modifier.fillMaxSize(), onBack = { stack = stack.dropLast(1) }) { name ->
                if (name == "List") BackHandler { searchClosed = true }
                Box(Modifier.fillMaxSize().testTag(name))
            }
        }
        compose.mainClock.autoAdvance = false
        compose.mainClock.advanceTimeBy(1000)
        driver.start()
        driver.move(0.5f)
        repeat(5) { compose.mainClock.advanceTimeByFrame() }
        driver.cancel()
        compose.mainClock.advanceTimeBy(1500)
        compose.onAllNodesWithTag("List").fetchSemanticsNodes().let { assertTrue("the covered screen stays", it.isEmpty()) }
        driver.dispatcher.onBackPressed()
        compose.mainClock.advanceTimeBy(1500)
        assertEquals("Back pops the stack", listOf("List"), stack)
        assertTrue("not the search of the covered screen", !searchClosed)
    }

    /** A push after a cancelled gesture moves like any push. */
    @Test
    fun aPushAfterACancelledGestureStillMoves() {
        var stack by mutableStateOf(listOf("List", "Detail"))
        val driver = compose.setBackStack {
            WeaveScreens(stack, Modifier.fillMaxSize(), onBack = { stack = stack.dropLast(1) }) { name -> Box(Modifier.fillMaxSize().testTag(name)) }
        }
        compose.mainClock.autoAdvance = false
        compose.mainClock.advanceTimeBy(1000)
        driver.start()
        driver.move(0.5f)
        repeat(5) { compose.mainClock.advanceTimeByFrame() }
        driver.cancel()
        compose.mainClock.advanceTimeBy(1500)
        compose.runOnIdle { stack = stack + "Photo"; Snapshot.sendApplyNotifications() }
        val places = List(40) {
            compose.mainClock.advanceTimeByFrame()
            compose.onAllNodesWithTag("Photo").fetchSemanticsNodes().singleOrNull()?.positionInRoot?.x
        }.filterNotNull()
        assertTrue("it jumps in: $places", places.toSet().size > 4)
        assertEquals(0f, places.last(), 0.5f)
    }

    /** A caller that refuses Back keeps the stack, and the top screen comes back instead of hanging half open. */
    @Test
    fun aRefusedBackBringsTheTopScreenBack() {
        var stack by mutableStateOf(listOf("List", "Detail"))
        var calls = 0
        val driver = compose.setBackStack {
            WeaveScreens(stack, Modifier.fillMaxSize(), onBack = { calls++ }) { name ->
                Box(Modifier.fillMaxSize().testTag(name))
            }
        }
        compose.mainClock.autoAdvance = false
        compose.mainClock.advanceTimeBy(1000)
        driver.start()
        driver.move(0.7f)
        repeat(5) { compose.mainClock.advanceTimeByFrame() }
        assertTrue("the finger moved the screen", compose.onNodeWithTag("Detail").fetchSemanticsNode().positionInRoot.x > 0f)
        driver.release()
        compose.mainClock.advanceTimeBy(2000)
        assertEquals(1, calls)
        assertEquals(listOf("List", "Detail"), stack)
        assertEquals(0f, compose.onNodeWithTag("Detail").fetchSemanticsNode().positionInRoot.x, 0.5f)
    }

    /** A caller that pops 200 ms later still completes the pop; the picture does not bounce back meanwhile. */
    @Test
    fun aBackThatAnswersAfter200MsStillPops() {
        var stack by mutableStateOf(listOf("List", "Detail"))
        lateinit var scope: kotlinx.coroutines.CoroutineScope
        val driver = compose.setBackStack {
            scope = androidx.compose.runtime.rememberCoroutineScope()
            WeaveScreens(stack, Modifier.fillMaxSize(), onBack = {
                scope.launch { kotlinx.coroutines.delay(200); stack = stack.dropLast(1) }
            }) { name -> Box(Modifier.fillMaxSize().testTag(name)) }
        }
        compose.mainClock.autoAdvance = false
        compose.mainClock.advanceTimeBy(1000)
        driver.start()
        driver.move(0.6f)
        repeat(5) { compose.mainClock.advanceTimeByFrame() }
        assertTrue("the finger moved the screen", compose.onNodeWithTag("Detail").fetchSemanticsNode().positionInRoot.x > 0f)
        driver.release()
        compose.mainClock.advanceTimeBy(200)
        compose.mainClock.advanceTimeBy(1000)
        assertEquals(listOf("List"), stack)
        compose.onNodeWithTag("List").assertExists()
        compose.onNodeWithTag("Detail").assertDoesNotExist()
    }

    /** The screen below the finger is the real one: its scroll position and its count come back, not a fresh copy. */
    @Test
    fun thePreviousScreenKeepsItsStateDuringTheGesture() {
        var stack by mutableStateOf(listOf("List"))
        val driver = compose.setBackStack {
            WeaveScreens(stack, Modifier.fillMaxSize(), onBack = { stack = stack.dropLast(1) }) { name ->
                if (name == "List") {
                    val scroll = rememberScrollState()
                    var count by rememberSaveable { mutableIntStateOf(0) }
                    Column(Modifier.fillMaxSize()) {
                        WeaveButton("Open", { stack = stack + "Detail" })
                        WeaveButton("Count $count", { count++ })
                        Column(Modifier.weight(1f).verticalScroll(scroll).testTag("List")) {
                            repeat(40) { WeaveText("Row $it") }
                        }
                    }
                } else {
                    Box(Modifier.fillMaxSize().testTag("Detail"))
                }
            }
        }
        compose.mainClock.autoAdvance = false
        compose.mainClock.advanceTimeBy(1000)
        compose.onNodeWithText("Count 0").performClick()
        compose.mainClock.advanceTimeBy(1000)
        compose.onNodeWithText("Count 1").performClick()
        compose.mainClock.advanceTimeBy(1000)
        compose.onNodeWithTag("List").performTouchInput { swipeUp() }
        compose.mainClock.advanceTimeBy(1000)
        val saved = compose.onNodeWithTag("List").fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange].value()
        assertTrue("the list scrolled", saved > 0)
        compose.onNodeWithText("Open").performClick()
        compose.mainClock.advanceTimeBy(1000)
        driver.start()
        driver.move(0.5f)
        repeat(5) { compose.mainClock.advanceTimeByFrame() }
        assertTrue("the finger moved the screen", compose.onNodeWithTag("Detail").fetchSemanticsNode().positionInRoot.x > 0f)
        assertEquals(
            "the scroll is the one the user left",
            saved,
            compose.onNodeWithTag("List").fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange].value(),
        )
        compose.onNodeWithText("Count 2").assertExists()
        driver.release()
        compose.mainClock.advanceTimeBy(2000)
        assertEquals(
            saved,
            compose.onNodeWithTag("List").fetchSemanticsNode().config[SemanticsProperties.VerticalScrollAxisRange].value(),
        )
        compose.onNodeWithText("Count 2").assertExists()
    }

    /** While the finger is down neither screen answers a tap: the one on top no more than the one beneath. */
    @Test
    fun bothScreensIgnoreTapsWhileTheFingerIsDown() {
        var stack by mutableStateOf(listOf("List", "Detail"))
        var under = 0
        var top = 0
        val driver = compose.setBackStack {
            WeaveScreens(stack, Modifier.fillMaxSize(), onBack = { stack = stack.dropLast(1) }) { name ->
                if (name == "List") WeaveButton("Under", { under++ }) else WeaveButton("Top", { top++ })
            }
        }
        compose.mainClock.autoAdvance = false
        compose.mainClock.advanceTimeBy(1000)
        driver.start()
        driver.move(0.5f)
        repeat(5) { compose.mainClock.advanceTimeByFrame() }
        compose.onNodeWithText("Top").performClick()
        compose.onNodeWithText("Under").performClick()
        assertEquals(0, top)
        assertEquals(0, under)
        driver.cancel()
        compose.mainClock.advanceTimeBy(1000)
        compose.onNodeWithText("Top").performClick()
        assertEquals("after the gesture the screen works again", 1, top)
    }

    /** A screen pushed by the app in the middle of a gesture is shown, and the abandoned gesture pops nothing. */
    @Test
    fun aPushInTheMiddleOfAGestureShowsThePushedScreen() {
        var stack by mutableStateOf(listOf("A", "B"))
        val driver = compose.setBackStack {
            WeaveScreens(stack, Modifier.fillMaxSize(), onBack = { stack = stack.dropLast(1) }) { name ->
                Box(Modifier.fillMaxSize().testTag(name))
            }
        }
        compose.mainClock.autoAdvance = false
        compose.mainClock.advanceTimeBy(1000)
        driver.start()
        driver.move(0.4f)
        repeat(5) { compose.mainClock.advanceTimeByFrame() }
        compose.runOnIdle { stack = stack + "C"; Snapshot.sendApplyNotifications() }
        compose.mainClock.advanceTimeBy(1000)
        compose.onNodeWithTag("C").assertExists()
        driver.release()
        compose.mainClock.advanceTimeBy(1000)
        assertEquals(listOf("A", "B", "C"), stack)
    }

    /** A new root in the middle of a gesture dissolves to it; the gesture does not pop the new stack. */
    @Test
    fun aRootChangeInTheMiddleOfAGestureDissolvesToTheNewRoot() {
        val state = WeaveScreensState(listOf("A", "B"))
        val driver = compose.setBackStack {
            WeaveScreens(state, Modifier.fillMaxSize()) { name -> Box(Modifier.fillMaxSize().testTag(name)) }
        }
        compose.mainClock.autoAdvance = false
        compose.mainClock.advanceTimeBy(1000)
        driver.start()
        driver.move(0.4f)
        repeat(5) { compose.mainClock.advanceTimeByFrame() }
        compose.runOnIdle { state.reset("C"); Snapshot.sendApplyNotifications() }
        compose.mainClock.advanceTimeBy(1000)
        compose.onNodeWithTag("C").assertExists()
        driver.release()
        compose.mainClock.advanceTimeBy(1000)
        assertEquals(listOf("C"), state.stack)
    }

    /** Two gestures one after the other, with three screens: each pops its own screen, on the right picture. */
    @Test
    fun twoQuickGesturesWithThreeScreensPopTwice() {
        val state = WeaveScreensState(listOf("A", "B", "C"))
        val driver = compose.setBackStack {
            WeaveScreens(state, Modifier.fillMaxSize()) { name -> Box(Modifier.fillMaxSize().testTag(name)) }
        }
        compose.mainClock.autoAdvance = false
        compose.mainClock.advanceTimeBy(1000)
        driver.start()
        driver.move(0.5f)
        repeat(3) { compose.mainClock.advanceTimeByFrame() }
        driver.release()
        compose.mainClock.advanceTimeByFrame()
        driver.start()
        driver.move(0.5f)
        repeat(3) { compose.mainClock.advanceTimeByFrame() }
        driver.release()
        compose.mainClock.advanceTimeBy(2000)
        assertEquals(listOf("A"), state.stack)
        compose.onNodeWithTag("A").assertExists()
    }

    /** Back with no progress event (3-button navigation, an old Android) pops exactly as it did before. */
    @Test
    fun backWithoutProgressEventsBehavesAsBefore() {
        var stack by mutableStateOf(listOf("List", "Detail"))
        val driver = compose.setBackStack {
            WeaveScreens(stack, Modifier.fillMaxSize(), onBack = { stack = stack.dropLast(1) }) { name ->
                Box(Modifier.fillMaxSize().testTag(name))
            }
        }
        driver.dispatcher.onBackPressed()
        compose.waitForIdle()
        assertEquals(listOf("List"), stack)
        compose.onNodeWithTag("List").assertExists()
    }

    /** One screen left: the system handles Back, and nothing of the stack runs. */
    @Test
    fun aStackOfOneLetsTheSystemHandleBack() {
        var stack by mutableStateOf(listOf("Only"))
        var systemBack = false
        val driver = compose.setBackStack {
            val dispatcher = LocalOnBackPressedDispatcherOwner.current!!.onBackPressedDispatcher
            val fallback = remember {
                object : OnBackPressedCallback(true) {
                    override fun handleOnBackPressed() { systemBack = true }
                }
            }
            DisposableEffect(dispatcher) {
                dispatcher.addCallback(fallback)
                onDispose { fallback.remove() }
            }
            WeaveScreens(stack, Modifier.fillMaxSize(), onBack = { stack = stack.dropLast(1) }) { name ->
                Box(Modifier.fillMaxSize().testTag(name))
            }
        }
        driver.dispatcher.onBackPressed()
        compose.waitForIdle()
        assertTrue("the system got Back", systemBack)
        assertEquals(listOf("Only"), stack)
    }

    /** A null onBack, even with two screens, lets the system handle Back. */
    @Test
    fun aNullOnBackLetsTheSystemHandleBack() {
        var systemBack = false
        val driver = compose.setBackStack {
            val dispatcher = LocalOnBackPressedDispatcherOwner.current!!.onBackPressedDispatcher
            val fallback = remember {
                object : OnBackPressedCallback(true) {
                    override fun handleOnBackPressed() { systemBack = true }
                }
            }
            DisposableEffect(dispatcher) {
                dispatcher.addCallback(fallback)
                onDispose { fallback.remove() }
            }
            WeaveScreens(listOf("List", "Detail"), Modifier.fillMaxSize(), onBack = null) { name ->
                Box(Modifier.fillMaxSize().testTag(name))
            }
        }
        driver.dispatcher.onBackPressed()
        compose.waitForIdle()
        assertTrue("the system got Back", systemBack)
    }

    /** A BackHandler inside the top screen (an open search) wins over the stack. */
    @Test
    fun aBackHandlerInsideTheTopScreenWins() {
        var stack by mutableStateOf(listOf("List", "Detail"))
        var inner = false
        val driver = compose.setBackStack {
            WeaveScreens(stack, Modifier.fillMaxSize(), onBack = { stack = stack.dropLast(1) }) { name ->
                if (name == "Detail") BackHandler { inner = true }
                Box(Modifier.fillMaxSize().testTag(name))
            }
        }
        driver.dispatcher.onBackPressed()
        compose.waitForIdle()
        assertTrue("the screen's own BackHandler ran", inner)
        assertEquals(listOf("List", "Detail"), stack)
    }

    /**
     * Rotation in the middle of a gesture: the screen tree is thrown away and rebuilt from saved state (a
     * SaveableStateProvider with a new key does exactly what an activity recreation does to it), and it comes
     * back at rest, not half open.
     */
    @Test
    fun rotationInTheMiddleOfAGestureShowsTheStack() {
        var stack by mutableStateOf(listOf("List", "Detail"))
        val driver = compose.setBackStack {
            var session by remember { mutableIntStateOf(0) }
            val holder = rememberSaveableStateHolder()
            Column {
                WeaveButton("Rotate", { session++ })
                holder.SaveableStateProvider("session$session") {
                    WeaveScreens(stack, Modifier.fillMaxSize(), onBack = { stack = stack.dropLast(1) }) { name ->
                        Box(Modifier.fillMaxSize().testTag(name))
                    }
                }
            }
        }
        compose.mainClock.autoAdvance = false
        compose.mainClock.advanceTimeBy(1000)
        driver.start()
        driver.move(0.5f)
        repeat(5) { compose.mainClock.advanceTimeByFrame() }
        compose.onNodeWithText("Rotate").performClick()
        compose.mainClock.advanceTimeBy(1000)
        assertEquals(listOf("List", "Detail"), stack)
        assertEquals(0f, compose.onNodeWithTag("Detail").fetchSemanticsNode().positionInRoot.x, 0.5f)
    }

    /** predictiveBack = false is the plain Back of before: no preview, the stack pops. */
    @Test
    fun predictiveBackFalseIsThePlainBack() {
        var stack by mutableStateOf(listOf("List", "Detail"))
        val driver = compose.setBackStack {
            WeaveScreens(stack, Modifier.fillMaxSize(), onBack = { stack = stack.dropLast(1) }, predictiveBack = false) { name ->
                Box(Modifier.fillMaxSize().testTag(name))
            }
        }
        compose.mainClock.autoAdvance = false
        compose.mainClock.advanceTimeBy(1000)
        driver.start()
        driver.move(0.5f)
        repeat(5) { compose.mainClock.advanceTimeByFrame() }
        assertEquals(0f, compose.onNodeWithTag("Detail").fetchSemanticsNode().positionInRoot.x, 0.5f)
        driver.release()
        compose.mainClock.advanceTimeBy(1000)
        assertEquals(listOf("List"), stack)
    }

    /** Reduce motion: the finger moves nothing, and the pop happens on release. */
    @Test
    fun reduceMotionShowsNoMovementAndPopsOnRelease() {
        var stack by mutableStateOf(listOf("List", "Detail"))
        val driver = compose.setBackStack(reduceMotion = true) {
            WeaveScreens(stack, Modifier.fillMaxSize(), onBack = { stack = stack.dropLast(1) }) { name ->
                Box(Modifier.fillMaxSize().background(if (name == "List") Color.Blue else Color.Red).testTag(name))
            }
        }
        compose.mainClock.autoAdvance = false
        compose.mainClock.advanceTimeBy(1000)
        driver.start()
        driver.move(0.8f)
        repeat(5) { compose.mainClock.advanceTimeByFrame() }
        assertEquals("no movement", 0f, compose.onNodeWithTag("Detail").fetchSemanticsNode().positionInRoot.x, 0.5f)
        // The fade still follows the finger: the red screen is nearly gone over the blue one.
        val centre = compose.onRoot().captureToImage().toPixelMap().let { it[it.width / 2, it.height / 2] }
        assertTrue("the top screen faded, centre $centre", centre.red < 0.5f)
        driver.release()
        compose.mainClock.advanceTimeBy(1000)
        assertEquals(listOf("List"), stack)
    }

    /** The two locals are null outside, and a nested WeaveScreens gives its screens its own (inner) scopes. */
    @Test
    fun theCompositionLocalsAreNullOutsideAndTheInnerStackInside() {
        var outside: SharedTransitionScope? = null
        var outer: SharedTransitionScope? = null
        var inner: SharedTransitionScope? = null
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                val none = LocalWeaveSharedTransitionScope.current
                SideEffect { outside = none }
                WeaveScreens(listOf("Outer"), Modifier.fillMaxSize()) {
                    val outerScope = LocalWeaveSharedTransitionScope.current
                    SideEffect { outer = outerScope }
                    WeaveScreens(listOf("Inner"), Modifier.fillMaxSize()) {
                        val innerScope = LocalWeaveSharedTransitionScope.current
                        SideEffect { inner = innerScope }
                        WeaveText("Inner")
                    }
                }
            }
        }
        compose.waitForIdle()
        assertNull(outside)
        assertNotNull(outer)
        assertNotNull(inner)
        assertNotSame("the inner stack shadows the outer one", outer, inner)
    }

    /** The composition locals are enough for a real shared-bounds card, and going back through the gesture restores it. */
    @Test
    fun sharedBoundsBetweenScreensGoesBackThroughTheGesture() {
        var stack by mutableStateOf(listOf("List"))
        val driver = compose.setBackStack {
            WeaveScreens(stack, Modifier.fillMaxSize(), onBack = { stack = stack.dropLast(1) }) { name ->
                val shared = LocalWeaveSharedTransitionScope.current
                val visibility = LocalWeaveAnimatedVisibilityScope.current
                if (shared != null && visibility != null) {
                    with(shared) {
                        val bounds = Modifier.sharedBounds(
                            rememberSharedContentState("card"),
                            visibility,
                            boundsTransform = Weave.motion.sharedBounds(),
                        )
                        if (name == "List") {
                            WeaveCard(bounds.testTag("card-list"), onClick = { stack = stack + "Detail" }) {
                                WeaveText("Weekly review")
                            }
                        } else {
                            WeaveCard(bounds.fillMaxSize().testTag("card-detail")) {
                                WeaveText("Weekly review")
                                WeaveText("14 tasks done")
                            }
                        }
                    }
                }
            }
        }
        compose.mainClock.autoAdvance = false
        compose.mainClock.advanceTimeBy(1000)
        compose.onNodeWithTag("card-list").performClick()
        compose.mainClock.advanceTimeBy(1000)
        driver.start()
        driver.move(0.5f)
        repeat(5) { compose.mainClock.advanceTimeByFrame() }
        driver.release()
        compose.mainClock.advanceTimeBy(2000)
        assertEquals(listOf("List"), stack)
        compose.onNodeWithTag("card-list").assertExists()
        compose.onNodeWithTag("card-detail").assertDoesNotExist()
    }
}

/** Drives the real system back gesture through the activity's [OnBackPressedDispatcher], as Android does. */
private class BackGesture {
    lateinit var dispatcher: OnBackPressedDispatcher

    fun start(progress: Float = 0f) = dispatcher.dispatchOnBackStarted(event(progress))
    fun move(progress: Float) = dispatcher.dispatchOnBackProgressed(event(progress))
    fun release() = dispatcher.onBackPressed()
    fun cancel() = dispatcher.dispatchOnBackCancelled()

    private fun event(progress: Float) = BackEventCompat(0f, 0f, progress, BackEventCompat.EDGE_LEFT)
}

/** Sets [content] in Northstar with the real back dispatcher of the test activity handed to it. */
private fun ComposeContentTestRule.setBackStack(reduceMotion: Boolean = false, content: @Composable (BackGesture) -> Unit): BackGesture {
    val driver = BackGesture()
    setContent {
        NorthstarTheme(reduceMotion = reduceMotion) {
            val dispatcher = LocalOnBackPressedDispatcherOwner.current!!.onBackPressedDispatcher
            SideEffect { driver.dispatcher = dispatcher }
            content(driver)
        }
    }
    return driver
}
