package com.muthukumar.weave.components

import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.click
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveLoadState
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.setWeaveContent
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The paging footer: snapshots, height, cross-fade, Idle motion, keys, accessibility and a self-paging lazy list. */
@RunWith(RobolectricTestRunner::class)
class WeaveLoadStateTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun loadState() = compose.weaveSnapshot("WeaveLoadState", weaveVariants(TestThemes.all)) {
        LazyColumn(Modifier.fillMaxWidth().height(Weave.space.space18 * 3)) {
            item { WeaveText("First task", Modifier.fillMaxWidth().padding(Weave.space.space3)) }
            item { WeaveText("Second task", Modifier.fillMaxWidth().padding(Weave.space.space3)) }
            weaveLoadState(WeaveLoadState.Loading, onRetry = {})
        }
    }

    @Test
    fun loadStateStates() = compose.weaveSnapshot("WeaveLoadState_states", weaveVariants(TestThemes.all)) {
        LazyColumn(Modifier.fillMaxWidth().height(Weave.space.space18 * 5)) {
            item { WeaveText("Loading", style = Weave.type.caption, color = Weave.colors.textSecondary) }
            weaveLoadState(WeaveLoadState.Loading, onRetry = {}, key = "loading")
            item { WeaveText("Error", style = Weave.type.caption, color = Weave.colors.textSecondary) }
            weaveLoadState(WeaveLoadState.Error("Couldn't load more."), onRetry = {}, key = "error")
            item { WeaveText("End", style = Weave.type.caption, color = Weave.colors.textSecondary) }
            weaveLoadState(WeaveLoadState.End, onRetry = {}, key = "end")
            item { WeaveText("Idle (takes no room)", style = Weave.type.caption, color = Weave.colors.textSecondary) }
            weaveLoadState(WeaveLoadState.Idle, onRetry = {}, key = "idle")
        }
    }

    /** The spinner's platform node says "Loading" once, is a progress bar in progress, and there is no second copy. */
    @Test
    fun loadingSaysLoadingOnceOnThePlatformNode() {
        var view: View? = null
        compose.setWeaveContent(reduceMotion = true) {
            view = LocalView.current
            LazyColumn(Modifier.fillMaxSize()) {
                weaveLoadState(WeaveLoadState.Loading, onRetry = {})
            }
        }
        compose.waitForIdle()
        val spinner = compose.onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf("Loading")), useUnmergedTree = true)
            .fetchSemanticsNodes()
        assertEquals("exactly one spinner node says Loading", 1, spinner.size)
        val provider = requireNotNull(view?.accessibilityNodeProvider) { "the window has no accessibility provider" }
        val info: AccessibilityNodeInfo = requireNotNull(provider.createAccessibilityNodeInfo(spinner.single().id))
        assertEquals("Loading", info.contentDescription?.toString())
        assertEquals("In progress", info.stateDescription?.toString())
        assertEquals("android.widget.ProgressBar", info.className)
        assertEquals(null, info.text)
        assertEquals("no visible Loading text node beside the spinner", 0, compose.onAllNodesWithText("Loading").fetchSemanticsNodes().size)
        compose.assertWeaveA11y()
    }

    /** End text is a quiet caption with no live region, so scrolling past it never announces it again. */
    @Test
    fun endTextIsNotALiveRegion() {
        compose.setWeaveContent(reduceMotion = true) {
            LazyColumn(Modifier.fillMaxSize().testTag("list")) {
                items(20) { WeaveText("Row $it", Modifier.fillMaxWidth().height(Weave.size.rowHeight)) }
                weaveLoadState(WeaveLoadState.End, onRetry = {}, key = "end")
            }
        }
        compose.onNodeWithTag("list").performScrollToNode(hasText("You're all caught up"))
        compose.waitForIdle()
        val end = compose.onNodeWithText("You're all caught up").fetchSemanticsNode()
        assertEquals(null, end.config.getOrNull(SemanticsProperties.LiveRegion))
        assertEquals(0, compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion), useUnmergedTree = true).fetchSemanticsNodes().size)
        compose.onNodeWithTag("list").performTouchInput { swipeUp() }
        compose.waitForIdle()
        compose.onNodeWithTag("list").performTouchInput { swipeDown() }
        compose.waitForIdle()
        compose.onNodeWithTag("list").performScrollToNode(hasText("You're all caught up"))
        compose.waitForIdle()
        compose.onNodeWithText("You're all caught up").assertExists()
        compose.assertWeaveA11y()
    }

    /** Retry is at least 48dp square and a double tap calls onRetry once; after the window it works again. */
    @Test
    fun retryTargetIs48DpAndATapActsOnce() {
        var retries = 0
        var view: View? = null
        compose.setWeaveContent {
            view = LocalView.current
            LazyColumn(Modifier.fillMaxSize()) {
                weaveLoadState(WeaveLoadState.Error("Couldn't load more."), onRetry = { retries++ })
            }
        }
        compose.waitForIdle()
        val retryNode = compose.onNodeWithText("Retry").fetchSemanticsNode()
        val density = retryNode.layoutInfo.density.density
        val bounds = retryNode.boundsInRoot
        assertTrue("Retry is ${bounds.width / density}dp wide", bounds.width / density >= 47.5f)
        assertTrue("Retry is ${bounds.height / density}dp tall", bounds.height / density >= 47.5f)
        val provider = requireNotNull(view?.accessibilityNodeProvider) { "the window has no accessibility provider" }
        val retryInfo = requireNotNull(provider.createAccessibilityNodeInfo(retryNode.id))
        assertTrue("the platform Retry node is clickable", retryInfo.isClickable)
        assertTrue("the platform Retry node is enabled", retryInfo.isEnabled)
        assertEquals("the Retry node has no extra description", null, retryInfo.contentDescription?.toString())
        assertTrue("the platform Retry node accepts a click", retryInfo.actionList.any { it.id == AccessibilityNodeInfo.ACTION_CLICK })
        val retryLabel = compose.onAllNodesWithText("Retry", useUnmergedTree = true).fetchSemanticsNodes().single()
        val retryLabelInfo = requireNotNull(provider.createAccessibilityNodeInfo(retryLabel.id))
        assertEquals("the platform Retry label", "Retry", retryLabelInfo.text?.toString())
        assertEquals("the Retry label is said once", null, retryLabelInfo.contentDescription?.toString())
        compose.onNodeWithText("Retry").performTouchInput {
            click(center)
            click(center)
        }
        compose.waitForIdle()
        assertEquals("two quick taps call onRetry once", 1, retries)
        compose.mainClock.advanceTimeBy(500)
        compose.onNodeWithText("Retry").performClick()
        compose.waitForIdle()
        assertEquals("a later tap is heard again", 2, retries)
        compose.assertWeaveA11y()
    }

    /** A blank end text shows no words but still keeps the 48dp footer height. */
    @Test
    fun blankEndTextShowsNoWordsButKeepsTheRowHeight() {
        compose.setWeaveContent(reduceMotion = true) {
            LazyColumn(Modifier.fillMaxSize()) {
                weaveLoadState(WeaveLoadState.End, onRetry = {}, endText = "   ")
            }
        }
        compose.waitForIdle()
        assertEquals(0, compose.onAllNodesWithText("You're all caught up").fetchSemanticsNodes().size)
        val node = compose.onNodeWithTag(WEAVE_LOAD_STATE_TAG).fetchSemanticsNode()
        assertEquals("blank end keeps the footer height", 48f, node.size.height / node.layoutInfo.density.density, 1f)
        compose.assertWeaveA11y()
    }

    /** Loading, Error and End keep the same minimum height at rest and through the cross-fade. */
    @Test
    fun loadingErrorAndEndKeepTheSameHeightAndCrossFade() {
        var state by mutableStateOf<WeaveLoadState>(WeaveLoadState.Loading)
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent {
            LazyColumn(Modifier.fillMaxSize()) {
                weaveLoadState(state, onRetry = {})
            }
        }
        repeat(2) { compose.mainClock.advanceTimeByFrame() }
        fun height() = compose.onNodeWithTag(WEAVE_LOAD_STATE_TAG).fetchSemanticsNode().boundsInRoot.height
        val density = compose.onNodeWithTag(WEAVE_LOAD_STATE_TAG).fetchSemanticsNode().layoutInfo.density.density
        val loading = height()
        assertEquals(48f, loading / density, 0.5f)
        state = WeaveLoadState.Error("Couldn't load more.")
        Snapshot.sendApplyNotifications()
        val during = mutableListOf<Float>()
        val heights = mutableListOf<Float>()
        var bothSeen = false
        repeat(40) {
            compose.mainClock.advanceTimeByFrame()
            heights += height()
            val spinner = compose.onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf("Loading")), useUnmergedTree = true)
                .fetchSemanticsNodes().size
            val errorText = compose.onAllNodesWithText("Couldn't load more.").fetchSemanticsNodes().size
            if (spinner > 0 && errorText > 0) bothSeen = true
        }
        during += heights
        assertTrue("the height never changed through the cross-fade: $during", during.all { kotlin.math.abs(it - loading) < 0.5f })
        assertTrue("old and new are both on screen mid cross-fade", bothSeen)
        compose.mainClock.advanceTimeBy(1_000)
        val error = height()
        assertEquals(loading, error, 0.5f)
        state = WeaveLoadState.End
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeBy(1_000)
        val end = height()
        assertEquals(loading, end, 0.5f)
        assertEquals("the end text is shown", 1, compose.onAllNodesWithText("You're all caught up").fetchSemanticsNodes().size)
    }

    /** Idle takes no room; coming from Idle the footer opens over more than four heights. */
    @Test
    fun idleTakesNoRoomAndOpensWithMotion() {
        var state by mutableStateOf<WeaveLoadState>(WeaveLoadState.Idle)
        var listState: androidx.compose.foundation.lazy.LazyListState? = null
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent {
            val list = rememberLazyListState()
            listState = list
            LazyColumn(Modifier.fillMaxSize().testTag("list"), state = list) {
                item { WeaveText("Only row", Modifier.fillMaxWidth().height(Weave.space.space18 * 2)) }
                weaveLoadState(state, onRetry = {}, key = "footer")
            }
        }
        compose.mainClock.advanceTimeByFrame()
        val density = compose.onNodeWithTag("list").fetchSemanticsNode().layoutInfo.density.density
        assertEquals("Idle adds no semantics node", 0, compose.onAllNodesWithTag(WEAVE_LOAD_STATE_TAG).fetchSemanticsNodes().size)
        val footerItem = listState?.layoutInfo?.visibleItemsInfo?.firstOrNull { it.index == 1 }
        assertTrue("Idle takes no room (footer item height ${footerItem?.size})", footerItem == null || footerItem.size == 0)
        state = WeaveLoadState.Loading
        Snapshot.sendApplyNotifications()
        val heights = mutableListOf<Float>()
        repeat(40) {
            compose.mainClock.advanceTimeByFrame()
            val nodes = compose.onAllNodesWithTag(WEAVE_LOAD_STATE_TAG).fetchSemanticsNodes()
            heights += nodes.firstOrNull()?.boundsInRoot?.height ?: 0f
        }
        assertTrue("it opened through more than four heights: ${heights.distinct()}", heights.distinct().size > 4)
        compose.mainClock.advanceTimeBy(1_000)
        assertEquals(48f, compose.onNodeWithTag(WEAVE_LOAD_STATE_TAG).fetchSemanticsNode().boundsInRoot.height / density, 0.5f)
    }

    /** Under reduce motion the footer appears at its full height on the first frame. */
    @Test
    fun reduceMotionOpensAtFullHeightAtOnce() {
        var state by mutableStateOf<WeaveLoadState>(WeaveLoadState.Idle)
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = true) {
            LazyColumn(Modifier.fillMaxSize()) {
                weaveLoadState(state, onRetry = {})
            }
        }
        compose.mainClock.advanceTimeByFrame()
        state = WeaveLoadState.Loading
        Snapshot.sendApplyNotifications()
        val seen = mutableListOf<Float>()
        repeat(20) {
            compose.mainClock.advanceTimeByFrame()
            val node = compose.onAllNodesWithTag(WEAVE_LOAD_STATE_TAG).fetchSemanticsNodes().firstOrNull() ?: return@repeat
            seen += node.boundsInRoot.height / node.layoutInfo.density.density
        }
        compose.mainClock.advanceTimeBy(1_000)
        val settled = compose.onNodeWithTag(WEAVE_LOAD_STATE_TAG).fetchSemanticsNode()
        val settledDp = settled.boundsInRoot.height / settled.layoutInfo.density.density
        assertEquals(48f, settledDp, 0.5f)
        val shown = seen.filter { it > 0f }
        assertTrue("the footer appeared: $seen", shown.isNotEmpty())
        assertTrue("reduce motion opens at the full height without growing: $seen", shown.all { kotlin.math.abs(it - settledDp) < 0.5f })
    }

    /** Two separate lists with the default key both show their footer. */
    @Test
    fun twoListsWithTheDefaultKeyWork() {
        compose.setWeaveContent(reduceMotion = true) {
            Column {
                LazyColumn(Modifier.fillMaxWidth().height(Weave.space.space18 * 2)) {
                    weaveLoadState(WeaveLoadState.Loading, onRetry = {})
                }
                LazyColumn(Modifier.fillMaxWidth().height(Weave.space.space18 * 2)) {
                    weaveLoadState(WeaveLoadState.Error("Second list failed"), onRetry = {})
                }
            }
        }
        compose.waitForIdle()
        assertEquals(1, compose.onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf("Loading")), useUnmergedTree = true).fetchSemanticsNodes().size)
        compose.onNodeWithText("Second list failed").assertExists()
        compose.assertWeaveA11y()
    }

    /** Two footers in one list with different keys are independent. */
    @Test
    fun twoStatesInOneListWithDifferentKeysWork() {
        var first by mutableStateOf<WeaveLoadState>(WeaveLoadState.Loading)
        var second by mutableStateOf<WeaveLoadState>(WeaveLoadState.Loading)
        compose.setWeaveContent(reduceMotion = true) {
            LazyColumn(Modifier.fillMaxSize()) {
                item { WeaveText("Section one") }
                weaveLoadState(first, onRetry = {}, key = "first")
                item { WeaveText("Section two") }
                weaveLoadState(second, onRetry = {}, key = "second", endText = "Done here")
            }
        }
        compose.waitForIdle()
        assertEquals(
            "two Loading spinners in one list",
            2,
            compose.onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf("Loading")), useUnmergedTree = true).fetchSemanticsNodes().size,
        )
        second = WeaveLoadState.End
        first = WeaveLoadState.Error("First failed")
        compose.waitForIdle()
        compose.onNodeWithText("First failed").assertExists()
        compose.onNodeWithText("Done here").assertExists()
        assertEquals(0, compose.onAllNodes(SemanticsMatcher.expectValue(SemanticsProperties.ContentDescription, listOf("Loading")), useUnmergedTree = true).fetchSemanticsNodes().size)
        compose.assertWeaveA11y()
    }

    /** A real LazyColumn pages itself on real scroll gestures: Loading → Error → Retry → End. */
    @Test
    fun aLazyColumnPagesByItselfThroughLoadingErrorRetryEnd() {
        var items by mutableStateOf((1..20).toList())
        var load by mutableStateOf<WeaveLoadState>(WeaveLoadState.Idle)
        var attempt by mutableIntStateOf(0)
        val seen = mutableListOf<WeaveLoadState>()
        compose.setWeaveContent {
            val list = rememberLazyListState()
            LaunchedEffect(list) {
                snapshotFlow {
                    val last = list.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
                    Triple(last, items.size, load)
                }.collect { (last, count, state) ->
                    if (state == WeaveLoadState.Idle && last >= count - 1) load = WeaveLoadState.Loading
                }
            }
            LaunchedEffect(load) {
                seen += load
                if (load != WeaveLoadState.Loading) return@LaunchedEffect
                withFrameNanos { }
                withFrameNanos { }
                if (attempt == 0) {
                    load = WeaveLoadState.Error("Couldn't load more. Check your connection.")
                } else {
                    items = items + ((items.size + 1)..(items.size + 20)).toList()
                    load = WeaveLoadState.End
                }
            }
            LazyColumn(Modifier.fillMaxSize().testTag("list"), state = list) {
                items(items, key = { it }) { number ->
                    WeaveText("Task $number", Modifier.fillMaxWidth().height(Weave.size.rowHeight).padding(Weave.space.space3))
                }
                weaveLoadState(load, onRetry = {
                    attempt += 1
                    load = WeaveLoadState.Loading
                })
            }
        }
        compose.waitForIdle()
        var swipes = 0
        while (compose.onAllNodesWithText("Retry").fetchSemanticsNodes().isEmpty() && swipes < 16) {
            compose.onNodeWithTag("list").performTouchInput { swipeUp() }
            compose.waitForIdle()
            swipes++
        }
        assertTrue("real scrolling reached the end and showed Retry after ${swipes} swipes", compose.onAllNodesWithText("Retry").fetchSemanticsNodes().isNotEmpty())
        compose.onNodeWithText("Retry").performClick()
        compose.waitForIdle()
        var more = 0
        while (compose.onAllNodesWithText("You're all caught up").fetchSemanticsNodes().isEmpty() && more < 16) {
            compose.onNodeWithTag("list").performTouchInput { swipeUp() }
            compose.waitForIdle()
            more++
        }
        compose.onNodeWithText("You're all caught up").assertExists()
        val order = seen.filter { it != WeaveLoadState.Idle }
        assertEquals(
            "Loading → Error → Loading → End",
            listOf("Loading", "Error", "Loading", "End"),
            order.map {
                when (it) {
                    WeaveLoadState.Loading -> "Loading"
                    is WeaveLoadState.Error -> "Error"
                    WeaveLoadState.End -> "End"
                    WeaveLoadState.Idle -> "Idle"
                }
            },
        )
        compose.assertWeaveA11y()
    }

    /** Right to left the error message and Retry mirror and the end line stays centred. */
    @Test
    fun footerMirrorsInRightToLeft() {
        compose.setWeaveContent(reduceMotion = true) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                LazyColumn(Modifier.fillMaxWidth().height(Weave.space.space18 * 4)) {
                    weaveLoadState(WeaveLoadState.Error("تعذر تحميل المزيد."), onRetry = {}, key = "error")
                    weaveLoadState(WeaveLoadState.End, onRetry = {}, key = "end")
                }
            }
        }
        compose.waitForIdle()
        val message = compose.onNodeWithText("تعذر تحميل المزيد.").fetchSemanticsNode().boundsInRoot
        val retry = compose.onNodeWithText("Retry").fetchSemanticsNode().boundsInRoot
        assertTrue("in RTL the message is at the start (right) and Retry at the end (left)", retry.right <= message.left + 1f)
        assertTrue("the message stays inside the window", message.left >= 0f)
        compose.assertWeaveA11y()
    }

    @Test
    fun aTallErrorClosesItsHeightAndOnlyTheNewStateIsRead() {
        var state by mutableStateOf<WeaveLoadState>(WeaveLoadState.Error("Couldn't load more tasks. Check your connection and try again, or work offline."))
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent {
            CompositionLocalProvider(LocalDensity provides Density(1f, 2f)) { LazyColumn { weaveLoadState(state, {}) } }
        }
        compose.mainClock.advanceTimeBy(1_000)
        state = WeaveLoadState.Loading
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeByFrame()
        val heights = (1..60).map {
            compose.mainClock.advanceTimeByFrame()
            assertEquals("frame $it: Retry is gone for a reader", 0, compose.onAllNodesWithText("Retry").fetchSemanticsNodes().size)
            compose.onNodeWithTag(WEAVE_LOAD_STATE_TAG).fetchSemanticsNode().size.height
        }
        assertTrue("no jump: $heights", heights.distinct().size > 4)
        assertEquals(48, heights.last())
    }
}
