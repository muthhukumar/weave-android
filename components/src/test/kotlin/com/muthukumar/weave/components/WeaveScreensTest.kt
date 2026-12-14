package com.muthukumar.weave.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import kotlin.math.abs
import org.junit.Assert.assertEquals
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
     * Opening a screen is a subtle shared axis: the detail starts a few dp towards the end, only ever moves to its
     * place, and never changes size; going back is the reverse. Whichever screen is underneath stays mounted until
     * the one above has finished.
     */
    @Test
    fun screensPushAndPopOnASubtleSharedAxis() {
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
        assertTrue("starts ${arriving.max()}px away", arriving.max() in 16f..32f)
        assertEquals(0f, arriving.last(), 0.5f)
        assertTrue("moves one way: $arriving", arriving.zipWithNext().all { (a, b) -> b <= a })
        assertTrue("the list keeps still underneath", push.mapNotNull { it.first }.all { it == 0f })
        assertEquals("the list is gone at rest", null, push.last().first)

        val pop = frames(listOf("List"))
        val leaving = pop.mapNotNull { it.second }
        assertTrue("leaves towards the end: $leaving", leaving.zipWithNext().all { (a, b) -> b >= a } && leaving.max() in 16f..32f)
        assertTrue("the list is there from the first frames", pop.drop(2).all { it.first != null })
        assertTrue("and has not moved", pop.mapNotNull { it.first }.all { it == 0f })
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
}
