package com.muthukumar.weave.components

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Pull to refresh: late or missing answers, re-pulls, push-back, short content, announcements. */
@RunWith(RobolectricTestRunner::class)
class WeavePullToRefreshTest {
    @get:Rule val compose = createComposeRule()

    private var refreshing by mutableStateOf(false)
    private var thresholdPx = 0f

    private fun allNodes(node: SemanticsNode): List<SemanticsNode> =
        listOf(node) + node.children.flatMap { allNodes(it) }

    // The unmerged tree: TalkBack walks it, and it still shows nodes the merged tree prunes
    // (such as a subtree hidden from accessibility).
    private fun rootNodes(): List<SemanticsNode> = allNodes(compose.onRoot(useUnmergedTree = true).fetchSemanticsNode())

    private fun refreshAction() = rootNodes()
        .flatMap { it.config.getOrNull(SemanticsActions.CustomActions).orEmpty() }
        .first { it.label == "Reload tasks" }

    /** Pulls down inside the tagged container and lets go, ending well past the threshold. */
    private fun pullPastThreshold(tag: String) {
        compose.onNodeWithTag(tag).performTouchInput {
            down(Offset(width * 0.5f, height * 0.2f))
            repeat(12) { moveBy(Offset(0f, height * 0.08f), delayMillis = 8) }
            up()
        }
    }

    private fun firstRowTop(): Float = compose.onNodeWithText("Row one").fetchSemanticsNode().boundsInWindow.top

    private fun show(reduceMotion: Boolean = false, onRefresh: () -> Unit, label: String = "Refresh") {
        compose.setContent {
            NorthstarTheme(reduceMotion = reduceMotion) {
                thresholdPx = with(LocalDensity.current) { Weave.space.space18.toPx() }
                WeavePullToRefresh(refreshing, onRefresh, Modifier.testTag("ptr").height(Weave.space.space18 * 4), refreshLabel = label) {
                    LazyColumn(Modifier.fillMaxSize()) {
                        items(listOf("Row one", "Row two", "Row three"), key = { it }, contentType = { "row" }) { row ->
                            WeaveListRow(row)
                        }
                    }
                }
            }
        }
    }

    @Test
    fun restsInEveryTheme() = compose.weaveSnapshot("WeavePullToRefresh", weaveVariants(TestThemes.all, fontScales = listOf(1f, 2f))) {
        WeavePullToRefresh(refreshing = false, onRefresh = {}, modifier = Modifier.height(Weave.space.space18 * 3)) {
            LazyColumn(Modifier.fillMaxSize()) {
                items(listOf("Pull down to refresh", "Second row"), key = { it }, contentType = { "row" }) { row -> WeaveListRow(row) }
            }
        }
    }

    @Test
    fun refreshingRest() = compose.weaveSnapshot("WeavePullToRefresh_refreshing", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        WeavePullToRefresh(refreshing = true, onRefresh = {}, modifier = Modifier.height(Weave.space.space18 * 3)) {
            LazyColumn(Modifier.fillMaxSize()) {
                items(listOf("Refreshing rows", "Second row"), key = { it }, contentType = { "row" }) { row -> WeaveListRow(row) }
            }
        }
    }

    /** A pull past the threshold calls onRefresh once; the app that answers at once holds the spinner. */
    @Test
    fun pullTriggersRefresh() {
        var calls = 0
        show(onRefresh = { calls++; refreshing = true })
        val rest = firstRowTop()
        pullPastThreshold("ptr")
        compose.waitForIdle()
        assertEquals(1, calls)
        assertTrue(firstRowTop() > rest + thresholdPx * 0.8f)
    }

    /** The finger is back while the spinner still retracts, or still waits for the app: the list stays where the finger holds it. */
    @Test
    fun aFingerThatComesBackHoldsTheList() {
        show(onRefresh = {})
        for (framesBefore in listOf(3, 22)) {
            compose.waitForIdle()
            compose.mainClock.autoAdvance = false
            pullPastThreshold("ptr")
            repeat(framesBefore) { compose.mainClock.advanceTimeByFrame() }
            compose.onNodeWithTag("ptr").performTouchInput {
                down(Offset(width * 0.5f, height * 0.6f))
                repeat(6) { moveBy(Offset(0f, height * 0.04f), delayMillis = 8) }
            }
            compose.mainClock.advanceTimeByFrame()
            val held = firstRowTop()
            val seen = List(40) { compose.mainClock.advanceTimeByFrame(); firstRowTop() }
            compose.onNodeWithTag("ptr").performTouchInput { up() }
            compose.mainClock.autoAdvance = true
            assertTrue("after $framesBefore frames the held list moved by itself from $held: $seen", seen.all { kotlin.math.abs(it - held) < 1f })
        }
    }

    /** Pulling again while a refresh runs does not call onRefresh again. */
    @Test
    fun pullingAgainWhileRefreshingDoesNotCallAgain() {
        var calls = 0
        show(onRefresh = { calls++; refreshing = true })
        pullPastThreshold("ptr")
        compose.waitForIdle()
        assertEquals(1, calls)
        pullPastThreshold("ptr")
        compose.waitForIdle()
        assertEquals(1, calls)
    }

    /** The app answers 200 ms late: the spinner holds at the threshold and never bounces down. */
    @Test
    fun lateAnswerHoldsSpinnerWithoutBouncing() {
        var calls = 0
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                thresholdPx = with(LocalDensity.current) { Weave.space.space18.toPx() }
                val scope = rememberCoroutineScope()
                WeavePullToRefresh(refreshing, {
                    calls++
                    // Answer after 200 ms of frame time, the way a round-trip would land.
                    scope.launch {
                        val start = withFrameNanos { it }
                        while (withFrameNanos { it } - start < 200_000_000L) Unit
                        refreshing = true
                    }
                }, Modifier.testTag("ptr").height(Weave.space.space18 * 4)) {
                    LazyColumn(Modifier.fillMaxSize()) {
                        items(listOf("Row one", "Row two", "Row three"), key = { it }, contentType = { "row" }) { row -> WeaveListRow(row) }
                    }
                }
            }
        }
        val rest = firstRowTop()
        pullPastThreshold("ptr")
        compose.runOnIdle { }
        assertEquals(1, calls)
        val tops = (1..12).map {
            compose.mainClock.advanceTimeBy(16)
            compose.runOnIdle { }
            firstRowTop()
        }
        compose.waitForIdle()
        assertTrue(tops.all { it >= rest + thresholdPx * 0.7f })
        assertTrue(firstRowTop() >= rest + thresholdPx * 0.8f)
    }

    /** The app never answers: the spinner goes away and the content returns to rest. */
    @Test
    fun neverAnswersSpinnerGoesAway() {
        var calls = 0
        show(onRefresh = { calls++ })
        val rest = firstRowTop()
        pullPastThreshold("ptr")
        compose.waitForIdle()
        assertEquals(1, calls)
        assertTrue("content back at rest", kotlin.math.abs(firstRowTop() - rest) < thresholdPx * 0.2f)
    }

    /** Pushing back up before letting go cancels the pull: no refresh, content returns. */
    @Test
    fun pushingBackUpBeforeReleaseCancels() {
        var calls = 0
        show(onRefresh = { calls++; refreshing = true })
        val rest = firstRowTop()
        compose.onNodeWithTag("ptr").performTouchInput {
            down(Offset(width * 0.5f, height * 0.2f))
            repeat(12) { moveBy(Offset(0f, height * 0.08f), delayMillis = 8) }
            repeat(12) { moveBy(Offset(0f, -height * 0.08f), delayMillis = 8) }
            up()
        }
        compose.waitForIdle()
        assertEquals(0, calls)
        assertTrue(kotlin.math.abs(firstRowTop() - rest) < thresholdPx * 0.2f)
    }

    /** Content shorter than the screen still pulls to refresh. */
    @Test
    fun shortContentStillPulls() {
        var calls = 0
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                WeavePullToRefresh(refreshing, { calls++; refreshing = true }, Modifier.testTag("ptr").height(Weave.space.space18 * 4)) {
                    LazyColumn(Modifier.fillMaxSize()) {
                        item(key = "only", contentType = "row") { WeaveListRow("Only row") }
                    }
                }
            }
        }
        pullPastThreshold("ptr")
        compose.waitForIdle()
        assertEquals(1, calls)
    }

    /** When the app itself starts a refresh, "Refreshing" is announced once and the spinner is silent. */
    @Test
    fun appStartedRefreshAnnouncedOnceSpinnerSilent() {
        show(onRefresh = {}, label = "Reload tasks")
        refreshing = true
        compose.waitForIdle()
        val nodes = rootNodes()
        val announcements = nodes.filter { node ->
            node.config.getOrNull(SemanticsProperties.Text)?.any { it.text == "Refreshing" } == true &&
                node.config.getOrNull(SemanticsProperties.LiveRegion) == LiveRegionMode.Polite
        }
        assertEquals(1, announcements.size)
        // The spinner's progress node is hidden from accessibility (merged into the hidden
        // wrapper's node): TalkBack never reaches it, so "Refreshing" is the only announcement.
        assertTrue(nodes.none { node ->
            node.config.getOrNull(SemanticsProperties.ProgressBarRangeInfo) != null &&
                generateSequence(node) { it.parent }.none { it.config.getOrNull(SemanticsProperties.HideFromAccessibility) != null }
        })
        compose.assertWeaveA11y()
    }

    /** The TalkBack Refresh action calls onRefresh, and does nothing while a refresh runs. */
    @Test
    fun a11yRefreshAction() {
        var calls = 0
        show(onRefresh = { calls++; refreshing = true }, label = "Reload tasks")
        assertTrue(refreshAction().action())
        compose.waitForIdle()
        assertEquals(1, calls)
        // Still refreshing: the action is offered but inert, even invoked twice in a row.
        assertTrue(refreshAction().action())
        assertTrue(refreshAction().action())
        assertEquals(1, calls)
    }

    /** The component disappearing right after a pull does not crash and the screen carries on. */
    @Test
    fun disappearingAfterPullDoesNotCrash() {
        var calls = 0
        var showPtr by mutableStateOf(true)
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                if (showPtr) {
                    WeavePullToRefresh(refreshing, { calls++; refreshing = true }, Modifier.testTag("ptr").height(Weave.space.space18 * 4)) {
                        LazyColumn(Modifier.fillMaxSize()) {
                            items(listOf("Row one", "Row two"), key = { it }, contentType = { "row" }) { row -> WeaveListRow(row) }
                        }
                    }
                } else {
                    WeaveText("Gone")
                }
            }
        }
        pullPastThreshold("ptr")
        compose.runOnIdle { }
        showPtr = false
        compose.waitForIdle()
        assertEquals(1, calls)
        compose.onNodeWithText("Gone").assertExists()
    }

    /** With reduce motion a pull still follows the finger and a release settles at once. */
    @Test
    fun reduceMotionPullSettlesAtOnce() {
        var calls = 0
        show(reduceMotion = true, onRefresh = { calls++; refreshing = true })
        val rest = firstRowTop()
        pullPastThreshold("ptr")
        compose.waitForIdle()
        assertEquals(1, calls)
        refreshing = false
        compose.waitForIdle()
        assertTrue(kotlin.math.abs(firstRowTop() - rest) < thresholdPx * 0.2f)
    }
}