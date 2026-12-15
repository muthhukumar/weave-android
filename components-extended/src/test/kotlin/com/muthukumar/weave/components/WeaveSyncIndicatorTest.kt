package com.muthukumar.weave.components

import android.graphics.Rect
import android.view.View
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import java.time.Instant
import java.util.Locale
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The sync indicator: states, words, retry, live regions, relative time, motion and RTL. */
@RunWith(RobolectricTestRunner::class)
class WeaveSyncIndicatorTest {
    @get:Rule val compose = createComposeRule()

    private val base = Instant.parse("2026-12-15T10:05:00Z")
    private val synced = Instant.parse("2026-12-15T10:00:00Z")

    @Composable
    private fun Fixed(content: @Composable () -> Unit) {
        CompositionLocalProvider(LocalWeaveNow provides { base }, content = content)
    }

    @Test
    fun syncIndicator() = compose.weaveSnapshot("WeaveSyncIndicator", weaveVariants(TestThemes.all)) {
        Fixed {
            Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space1)) {
                WeaveSyncIndicator(WeaveSyncState.Synced, lastSynced = synced)
                WeaveSyncIndicator(WeaveSyncState.Syncing)
                WeaveSyncIndicator(WeaveSyncState.Pending, pendingCount = 3)
                WeaveSyncIndicator(WeaveSyncState.Offline)
                WeaveSyncIndicator(WeaveSyncState.Failed, onRetry = {})
                WeaveSyncIndicator(WeaveSyncState.Failed)
            }
        }
    }

    @Test
    fun styles() = compose.weaveSnapshot("WeaveSyncIndicator_styles", weaveVariants(TestThemes.all)) {
        Fixed {
            Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space1)) {
                WeaveSyncIndicator(WeaveSyncState.Synced, lastSynced = synced, style = WeaveSyncStyle.Inline)
                WeaveSyncIndicator(WeaveSyncState.Syncing, style = WeaveSyncStyle.Inline)
                WeaveSyncIndicator(WeaveSyncState.Pending, pendingCount = 1, style = WeaveSyncStyle.Inline)
                WeaveSyncIndicator(WeaveSyncState.Offline, style = WeaveSyncStyle.Inline)
                WeaveSyncIndicator(WeaveSyncState.Failed, onRetry = {}, style = WeaveSyncStyle.Inline)
                Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space4), verticalAlignment = Alignment.CenterVertically) {
                    WeaveSyncIndicator(WeaveSyncState.Synced, lastSynced = synced, style = WeaveSyncStyle.Icon)
                    WeaveSyncIndicator(WeaveSyncState.Syncing, style = WeaveSyncStyle.Icon)
                    WeaveSyncIndicator(WeaveSyncState.Pending, pendingCount = 3, style = WeaveSyncStyle.Icon)
                    WeaveSyncIndicator(WeaveSyncState.Offline, style = WeaveSyncStyle.Icon)
                    WeaveSyncIndicator(WeaveSyncState.Failed, style = WeaveSyncStyle.Icon)
                    WeaveSyncIndicator(WeaveSyncState.Failed, onRetry = {}, style = WeaveSyncStyle.Icon)
                }
            }
        }
    }

    @Test
    fun halfGiven() = InLocale("en-IN") {
        compose.weaveSnapshot("WeaveSyncIndicator_halfGiven", weaveVariants(TestThemes.all)) {
            Fixed {
                Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space1)) {
                    WeaveSyncIndicator(WeaveSyncState.Synced)
                    WeaveSyncIndicator(WeaveSyncState.Pending)
                    WeaveSyncIndicator(WeaveSyncState.Pending, pendingCount = 124_000)
                    WeaveSyncIndicator(WeaveSyncState.Failed)
                    WeaveSyncIndicator(WeaveSyncState.Offline, style = WeaveSyncStyle.Inline)
                }
            }
        }
    }

    private fun InLocale(tag: String, block: () -> Unit) {
        val old = Locale.getDefault()
        Locale.setDefault(Locale.forLanguageTag(tag))
        try {
            block()
        } finally {
            Locale.setDefault(old)
        }
    }

    @Test
    fun focus() = compose.weaveKeyboardFocusSnapshot("WeaveSyncIndicator_focus", "sync") {
        WeaveSyncIndicator(WeaveSyncState.Failed, Modifier.testTag("sync"), onRetry = {})
    }

    @Test
    fun everyStateAndHalfGivenParameterShowsItsWords() {
        var state by mutableStateOf(WeaveSyncState.Synced)
        var count by mutableIntStateOf(3)
        var last by mutableStateOf<Instant?>(synced)
        var retry by mutableStateOf<(() -> Unit)?>({})
        compose.setWeaveContent(reduceMotion = true) {
            Fixed {
                WeaveSyncIndicator(
                    state,
                    Modifier.testTag("sync"),
                    lastSynced = last,
                    pendingCount = count,
                    onRetry = retry,
                )
            }
        }
        compose.onNodeWithText("Synced · 5m ago").assertExists()
        state = WeaveSyncState.Syncing
        compose.waitForIdle()
        compose.onNodeWithText("Syncing…").assertExists()
        state = WeaveSyncState.Pending
        compose.waitForIdle()
        compose.onNodeWithText("3 pending").assertExists()
        state = WeaveSyncState.Offline
        compose.waitForIdle()
        compose.onNodeWithText("Offline").assertExists()
        state = WeaveSyncState.Failed
        compose.waitForIdle()
        compose.onNodeWithText("Sync failed · Retry").assertExists()

        last = null
        state = WeaveSyncState.Synced
        compose.waitForIdle()
        compose.onNodeWithText("Synced").assertExists()
        assertTrue(compose.onAllNodesWithText("·", substring = true, useUnmergedTree = true).fetchSemanticsNodes().isEmpty())

        state = WeaveSyncState.Pending
        count = 0
        compose.waitForIdle()
        compose.onNodeWithText("Pending").assertExists()
        assertTrue(compose.onAllNodesWithText("0 pending", substring = true, useUnmergedTree = true).fetchSemanticsNodes().isEmpty())
        count = -4
        compose.waitForIdle()
        compose.onNodeWithText("Pending").assertExists()

        retry = null
        state = WeaveSyncState.Failed
        compose.waitForIdle()
        compose.onNodeWithText("Sync failed").assertExists()
        assertTrue(compose.onAllNodesWithText("Retry", substring = true, useUnmergedTree = true).fetchSemanticsNodes().isEmpty())
        val node = compose.onNodeWithTag("sync").fetchSemanticsNode().config
        assertNull("no button role without onRetry", node.getOrNull(SemanticsProperties.Role))
        assertNull("no click without onRetry", node.getOrNull(androidx.compose.ui.semantics.SemanticsActions.OnClick))
    }

    @Test
    fun pendingCountIsGroupedForIndiaAndOnePendingIsSingular() {
        val old = Locale.getDefault()
        Locale.setDefault(Locale.forLanguageTag("en-IN"))
        try {
            var count by mutableIntStateOf(1)
            compose.setWeaveContent(reduceMotion = true) {
                WeaveSyncIndicator(WeaveSyncState.Pending, pendingCount = count)
            }
            compose.onNodeWithText("1 pending").assertExists()
            count = 124_000
            compose.waitForIdle()
            compose.onNodeWithText("1,24,000 pending").assertExists()
        } finally {
            Locale.setDefault(old)
        }
    }

    @Test
    fun retryIsARealButtonWithA48dpTargetAndCallsOnceUntilStateChanges() {
        var state by mutableStateOf(WeaveSyncState.Failed)
        var calls = 0
        var view: View? = null
        compose.setWeaveContent(reduceMotion = true) {
            view = LocalView.current
            WeaveSyncIndicator(state, Modifier.testTag("sync"), onRetry = { calls++ })
        }
        compose.waitForIdle()
        val button = compose.onNodeWithTag("sync").fetchSemanticsNode()
        assertEquals(Role.Button, button.config.getOrNull(SemanticsProperties.Role))
        val bounds = compose.onNodeWithTag("sync").getBoundsInRoot()
        val density = button.layoutInfo.density.density
        assertTrue("width ${bounds.width} >= 48", bounds.width.value * density >= 48f * density - 1f)
        assertTrue("height ${bounds.height} >= 48", bounds.height.value * density >= 48f * density - 1f)
        val info = requireNotNull(view?.accessibilityNodeProvider?.createAccessibilityNodeInfo(button.id)) {
            "the retry node is not in the platform tree"
        }
        assertTrue("platform node is clickable", info.isClickable)
        assertTrue("platform node is enabled", info.isEnabled)
        val rect = Rect()
        info.getBoundsInScreen(rect)
        assertTrue("platform width ${rect.width()} is 48dp", rect.width() >= 48 * density - 1)
        assertTrue("platform height ${rect.height()} is 48dp", rect.height() >= 48 * density - 1)
        compose.onNodeWithTag("sync").performClick()
        compose.onNodeWithTag("sync").performClick()
        compose.waitForIdle()
        assertEquals("two quick taps call Retry once", 1, calls)
        compose.mainClock.advanceTimeBy(2_000)
        compose.waitForIdle()
        compose.onNodeWithTag("sync").performClick()
        compose.waitForIdle()
        assertEquals("the same failure still calls once", 1, calls)
        state = WeaveSyncState.Syncing
        compose.waitForIdle()
        state = WeaveSyncState.Failed
        compose.waitForIdle()
        compose.onNodeWithTag("sync").performClick()
        compose.waitForIdle()
        assertEquals("a new failure can retry again", 2, calls)
    }

    @Test
    fun failedWithoutOnRetryIsNotTappableAndIconDescriptionDoesNotPromiseRetry() {
        var calls = 0
        var retry by mutableStateOf<(() -> Unit)?>(null)
        compose.setWeaveContent(reduceMotion = true) {
            WeaveSyncIndicator(WeaveSyncState.Failed, Modifier.testTag("sync"), onRetry = retry, style = WeaveSyncStyle.Icon)
        }
        compose.waitForIdle()
        val config = compose.onNodeWithTag("sync").fetchSemanticsNode().config
        assertEquals(listOf("Sync failed"), config[SemanticsProperties.ContentDescription])
        assertNull(config.getOrNull(SemanticsProperties.Role)?.takeIf { it == Role.Button })
        assertNull(config.getOrNull(androidx.compose.ui.semantics.SemanticsActions.OnClick))
        retry = { calls++ }
        compose.waitForIdle()
        val withRetry = compose.onNodeWithTag("sync").fetchSemanticsNode().config
        assertEquals(listOf("Sync failed, tap to retry"), withRetry[SemanticsProperties.ContentDescription])
        assertEquals(Role.Button, withRetry.getOrNull(SemanticsProperties.Role))
        compose.onNodeWithTag("sync").performClick()
        compose.waitForIdle()
        assertEquals(1, calls)
    }

    @Test
    fun relativeTimeTicksOnceAMinuteWithTheTestClockAndStopsWhenItLeaves() {
        var clock = base
        var reads = 0
        var shown by mutableStateOf(true)
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent {
            CompositionLocalProvider(LocalWeaveNow provides { reads++; clock }) {
                if (shown) {
                    WeaveSyncIndicator(WeaveSyncState.Synced, Modifier.testTag("sync"), lastSynced = base.minusSeconds(30))
                }
            }
        }
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithText("Synced · Just now").assertExists()
        clock = base.plusSeconds(30)
        compose.mainClock.advanceTimeBy(30_000)
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithText("Synced · 1m ago").assertExists()
        clock = base.plusSeconds(90)
        compose.mainClock.advanceTimeBy(60_000)
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithText("Synced · 2m ago").assertExists()
        shown = false
        compose.mainClock.advanceTimeByFrame()
        val stopped = reads
        compose.mainClock.advanceTimeBy(120_000)
        compose.mainClock.advanceTimeByFrame()
        assertEquals("the clock is not read after the indicator leaves", stopped, reads)
    }

    @Test
    fun relativeTimeUsesTheDeviceClockWhenNoTestClockIsPinned() {
        compose.setWeaveContent(reduceMotion = true) {
            WeaveSyncIndicator(WeaveSyncState.Synced, Modifier.testTag("sync"), lastSynced = Instant.now().minusSeconds(300))
        }
        compose.onNodeWithText("Synced · 5m ago").assertExists()
    }

    @Test
    fun aTimeInTheFutureSaysJustNowNeverInTheFutureOrNegative() {
        var clock = base
        compose.setWeaveContent(reduceMotion = true) {
            CompositionLocalProvider(LocalWeaveNow provides { clock }) {
                WeaveSyncIndicator(WeaveSyncState.Synced, Modifier.testTag("sync"), lastSynced = base.plusSeconds(180))
            }
        }
        compose.waitForIdle()
        val text = compose.onNodeWithTag("sync").fetchSemanticsNode().config[SemanticsProperties.Text].joinToString(" ") { it.text }
        assertTrue("reads now: $text", text.contains("Just now"))
        assertFalse("never in the future: $text", text.contains(" in ") || text.contains("−") || Regex("-\\d").containsMatchIn(text))
    }

    @Test
    fun offlineAndFailedArePoliteLiveRegionsAndSyncedSyncingAndTicksAreSilent() {
        var state by mutableStateOf(WeaveSyncState.Synced)
        var clock = base
        compose.setWeaveContent {
            CompositionLocalProvider(LocalWeaveNow provides { clock }) {
                WeaveSyncIndicator(state, Modifier.testTag("sync"), lastSynced = synced, onRetry = {})
            }
        }
        compose.waitForIdle()
        fun liveRegions(): Int = compose.onAllNodes(
            SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion),
            useUnmergedTree = true,
        ).fetchSemanticsNodes().size
        assertEquals("Synced is not a live region", 0, liveRegions())
        state = WeaveSyncState.Syncing
        compose.waitForIdle()
        assertEquals("Syncing is not a live region", 0, liveRegions())
        state = WeaveSyncState.Synced
        compose.waitForIdle()
        // A minute tick changes the words but is not announced.
        clock = base.plusSeconds(60)
        compose.mainClock.advanceTimeBy(60_000)
        compose.waitForIdle()
        compose.onNodeWithText("Synced · 6m ago").assertExists()
        assertEquals("the minute tick is not announced", 0, liveRegions())
        state = WeaveSyncState.Offline
        compose.waitForIdle()
        assertEquals("Offline is one polite live region", 1, liveRegions())
        val offline = compose.onNodeWithTag("sync").fetchSemanticsNode().config
        assertEquals(LiveRegionMode.Polite, offline.getOrNull(SemanticsProperties.LiveRegion))
        state = WeaveSyncState.Failed
        compose.waitForIdle()
        assertEquals("Failed is one polite live region", 1, liveRegions())
        val failed = compose.onNodeWithTag("sync").fetchSemanticsNode().config
        assertEquals(LiveRegionMode.Polite, failed.getOrNull(SemanticsProperties.LiveRegion))
        assertEquals(1, failed[SemanticsProperties.Text].count { it.text.contains("Sync failed") })
    }

    @Test
    fun syncingIconSpinsAndStopsWhenTheStateEnds() {
        var state by mutableStateOf(WeaveSyncState.Syncing)
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent {
            WeaveSyncIndicator(state, Modifier.testTag("sync"))
        }
        compose.mainClock.advanceTimeBy(100)
        val first = pixels("sync")
        compose.mainClock.advanceTimeBy(400)
        val turning = pixels("sync")
        assertTrue("the refresh glyph turns", differing(first, turning) > 0)
        state = WeaveSyncState.Synced
        compose.mainClock.advanceTimeBy(1_000)
        val stopped = pixels("sync")
        compose.mainClock.advanceTimeBy(800)
        val later = pixels("sync")
        assertEquals("the glyph no longer turns after Syncing ends", 0, differing(stopped, later))
    }

    @Test
    fun reduceMotionHoldsTheSpinnerStillAndSnapsTheWidth() {
        var state by mutableStateOf(WeaveSyncState.Syncing)
        var count by mutableIntStateOf(0)
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = true) {
            WeaveSyncIndicator(state, Modifier.testTag("sync"), pendingCount = count)
        }
        compose.mainClock.advanceTimeBy(100)
        val first = pixels("sync")
        compose.mainClock.advanceTimeBy(600)
        assertEquals("the spinner stands still under reduce motion", 0, differing(first, pixels("sync")))
        compose.runOnIdle {
            count = 124_000
            state = WeaveSyncState.Pending
        }
        Snapshot.sendApplyNotifications()
        repeat(2) { compose.mainClock.advanceTimeByFrame() }
        compose.runOnIdle {
            count = 124_000
            state = WeaveSyncState.Pending
        }
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeByFrame()
        val immediate = width("sync")
        compose.mainClock.advanceTimeBy(500)
        val settled = width("sync")
        assertEquals("reduce motion snaps the width in one frame", settled, immediate, 0.5f)
    }

    @Test
    fun wordsAndIconCrossFadeAndPillWidthMovesWithoutJumping() {
        val now = Instant.now()
        var state by mutableStateOf(WeaveSyncState.Synced)
        var count by mutableIntStateOf(0)
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent {
            CompositionLocalProvider(LocalWeaveNow provides { now }) {
                WeaveSyncIndicator(state, Modifier.testTag("sync"), pendingCount = count)
            }
        }
        compose.mainClock.advanceTimeBy(1_000)
        val start = width("sync")
        compose.runOnIdle {
            count = 124_000
            state = WeaveSyncState.Pending
        }
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeByFrame()
        val oldShown = compose.onAllNodesWithText("Synced", substring = true, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        val newShown = compose.onAllNodesWithText("pending", substring = true, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
        assertTrue("old and new words cross over during the change", oldShown && newShown)
        val widths = mutableListOf(start)
        repeat(60) {
            compose.mainClock.advanceTimeByFrame()
            widths += width("sync")
        }
        val end = widths.last()
        assertTrue("the pill grows from $start to $end", end > start + 20f)
        assertTrue("the width takes many values: ${widths.map { it.toInt() }.distinct()}", widths.map { it.toInt() }.distinct().size > 4)
        val biggestStep = widths.zipWithNext { a, b -> abs(b - a) }.max()
        assertTrue("no single-frame jump: $biggestStep of ${end - start}", biggestStep < (end - start) * 0.8f)
        val shown = compose.onNodeWithTag("sync").fetchSemanticsNode().config[SemanticsProperties.Text].joinToString(" ") { it.text }
        assertTrue("shows the long count: $shown", shown.contains("pending"))
    }

    @Test
    fun quickSyncingDoesNotFlickerOrLeaveThePillEmpty() {
        val now = Instant.now()
        var state by mutableStateOf(WeaveSyncState.Synced)
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent {
            CompositionLocalProvider(LocalWeaveNow provides { now }) {
                WeaveSyncIndicator(state, Modifier.testTag("sync"), lastSynced = now.minusSeconds(300))
            }
        }
        compose.mainClock.advanceTimeBy(1_000)
        state = WeaveSyncState.Syncing
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeByFrame()
        state = WeaveSyncState.Synced
        repeat(30) { frame ->
            compose.mainClock.advanceTimeByFrame()
            val synced = compose.onAllNodesWithText("Synced", substring = true, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
            val syncing = compose.onAllNodesWithText("Syncing", substring = true, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()
            assertTrue("frame $frame has no words", synced || syncing)
            assertTrue("frame $frame has a width", width("sync") > 0f)
        }
    }

    @Test
    fun iconStyleDescribesTheWholeStateWithOneDescription() {
        var state by mutableStateOf(WeaveSyncState.Synced)
        var count by mutableIntStateOf(3)
        compose.setWeaveContent(reduceMotion = true) {
            Fixed {
                WeaveSyncIndicator(state, Modifier.testTag("sync"), lastSynced = synced, pendingCount = count, style = WeaveSyncStyle.Icon)
            }
        }
        fun description(): List<String> =
            compose.onNodeWithTag("sync").fetchSemanticsNode().config[SemanticsProperties.ContentDescription]
        assertEquals(listOf("Synced, 5m ago"), description())
        state = WeaveSyncState.Syncing
        compose.waitForIdle()
        assertEquals(listOf("Syncing"), description())
        state = WeaveSyncState.Pending
        compose.waitForIdle()
        assertEquals(listOf("3 pending"), description())
        state = WeaveSyncState.Offline
        compose.waitForIdle()
        assertEquals(listOf("Offline"), description())
        state = WeaveSyncState.Failed
        compose.waitForIdle()
        assertEquals(listOf("Sync failed"), description())
    }

    @Test
    fun rightToLeftMirrorsTheOrderAndKeepsTheSpinnerTurningClockwise() {
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent {
            Column {
                WeaveSyncIndicator(WeaveSyncState.Synced, Modifier.testTag("ltr"), lastSynced = synced)
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    WeaveSyncIndicator(WeaveSyncState.Synced, Modifier.testTag("rtl"), lastSynced = synced)
                }
                Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                    WeaveSyncIndicator(WeaveSyncState.Syncing, Modifier.testTag("spin-ltr"), style = WeaveSyncStyle.Icon)
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        WeaveSyncIndicator(WeaveSyncState.Syncing, Modifier.testTag("spin-rtl"), style = WeaveSyncStyle.Icon)
                    }
                }
            }
        }
        compose.mainClock.advanceTimeBy(100)
        val ltr = compose.onNodeWithTag("ltr").fetchSemanticsNode().boundsInRoot
        val rtl = compose.onNodeWithTag("rtl").fetchSemanticsNode().boundsInRoot
        assertEquals(ltr.width, rtl.width, 1f)
        val ltrPixels = pixels("ltr")
        val rtlPixels = pixels("rtl")
        val mirrored = mirroredDiffering(ltrPixels, rtlPixels)
        assertTrue("the row mirrors: $mirrored pixels differ from the mirror", mirrored < 600)
        // The spinner turns the same clockwise way in both directions: only mirroring the icon position differs.
        val spinLtr = pixels("spin-ltr")
        val spinRtl = pixels("spin-rtl")
        assertTrue("the same clockwise turn: ${differing(spinLtr, spinRtl)}", differing(spinLtr, spinRtl) < 30)
        compose.assertWeaveA11y()
    }

    @Test
    fun everyStatePassesTheAccessibilityCheck() {
        compose.setWeaveContent(reduceMotion = true) {
            Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space1)) {
                Fixed {
                    WeaveSyncIndicator(WeaveSyncState.Synced, lastSynced = synced)
                    WeaveSyncIndicator(WeaveSyncState.Syncing)
                    WeaveSyncIndicator(WeaveSyncState.Pending, pendingCount = 3)
                    WeaveSyncIndicator(WeaveSyncState.Offline)
                    WeaveSyncIndicator(WeaveSyncState.Failed, onRetry = {})
                    WeaveSyncIndicator(WeaveSyncState.Failed)
                    WeaveSyncIndicator(WeaveSyncState.Synced, lastSynced = synced, style = WeaveSyncStyle.Inline)
                    WeaveSyncIndicator(WeaveSyncState.Failed, onRetry = {}, style = WeaveSyncStyle.Inline)
                    WeaveSyncIndicator(WeaveSyncState.Synced, lastSynced = synced, style = WeaveSyncStyle.Icon)
                    WeaveSyncIndicator(WeaveSyncState.Failed, onRetry = {}, style = WeaveSyncStyle.Icon)
                }
            }
        }
        compose.assertWeaveA11y()
    }

    @Test
    fun aParentAsTallAsItsTallestChildGetsTheSameHeight() {
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                CompositionLocalProvider(LocalWeaveNow provides { base }) {
                    Column(Modifier.width(Weave.space.space18 * 4 + Weave.space.space8).verticalScroll(rememberScrollState())) {
                        WeaveSyncIndicator(WeaveSyncState.Pending, Modifier.testTag("plain"), pendingCount = 3)
                        Row(Modifier.height(IntrinsicSize.Min).testTag("row")) {
                            WeaveSyncIndicator(WeaveSyncState.Pending, pendingCount = 3)
                        }
                    }
                }
            }
        }
        val plain = compose.onNodeWithTag("plain").fetchSemanticsNode().size.height
        assertTrue("$plain px", plain > 0)
        assertEquals(plain, compose.onNodeWithTag("row").fetchSemanticsNode().size.height)
    }

    private fun pixels(tag: String): PixelMap = compose.onNodeWithTag(tag).captureToImage().toPixelMap()

    private fun width(tag: String): Float = compose.onNodeWithTag(tag).getBoundsInRoot().width.value

    private fun differing(a: PixelMap, b: PixelMap): Int {
        var count = 0
        for (y in 0 until minOf(a.height, b.height)) {
            for (x in 0 until minOf(a.width, b.width)) {
                val p = a[x, y]
                val q = b[x, y]
                if (maxOf(abs(p.red - q.red), abs(p.green - q.green), abs(p.blue - q.blue)) > 0.02f) count++
            }
        }
        return count
    }

    private fun mirroredDiffering(a: PixelMap, b: PixelMap): Int {
        var count = 0
        for (y in 0 until minOf(a.height, b.height)) {
            for (x in 0 until minOf(a.width, b.width)) {
                val p = a[x, y]
                val q = b[b.width - 1 - x, y]
                if (maxOf(abs(p.red - q.red), abs(p.green - q.green), abs(p.blue - q.blue)) > 0.05f) count++
            }
        }
        return count
    }

    @Test
    fun aScreenReaderHearsOnlyTheNewStateWhileTheWordsCrossFade() {
        for (style in listOf(WeaveSyncStyle.Pill, WeaveSyncStyle.Inline)) wordsWhileFading(style)
    }

    private var fading by mutableStateOf(WeaveSyncStyle.Pill)
    private var fadingState by mutableStateOf(WeaveSyncState.Synced)
    private var fadingSet = false

    private fun wordsWhileFading(style: WeaveSyncStyle) {
        compose.mainClock.autoAdvance = false
        fading = style
        fadingState = WeaveSyncState.Synced
        if (!fadingSet) compose.setWeaveContent { WeaveSyncIndicator(fadingState, Modifier.testTag("sync"), style = fading) }
        fadingSet = true
        compose.mainClock.advanceTimeBy(1_000)
        fadingState = WeaveSyncState.Failed
        val heard = (1..20).map {
            compose.mainClock.advanceTimeByFrame()
            compose.onNodeWithTag("sync").fetchSemanticsNode().config[SemanticsProperties.Text].map { it.text }
        }
        assertTrue("$style, one state at a time: $heard", heard.all { it.size == 1 })
        assertEquals(listOf("Sync failed"), heard.last())
    }

    @Test
    fun comingBackToTheAppShowsTheRightTimeAtOnceAndNothingTicksMeanwhile() {
        var clock = base
        var reads = 0
        val owner = object : LifecycleOwner {
            override val lifecycle = LifecycleRegistry(this)
        }
        compose.runOnUiThread { owner.lifecycle.currentState = Lifecycle.State.RESUMED }
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent {
            CompositionLocalProvider(LocalWeaveNow provides { reads++; clock }, LocalLifecycleOwner provides owner) {
                WeaveSyncIndicator(WeaveSyncState.Synced, lastSynced = synced)
            }
        }
        compose.mainClock.advanceTimeBy(100)
        compose.onNodeWithText("Synced · 5m ago").assertExists()
        compose.runOnUiThread { owner.lifecycle.currentState = Lifecycle.State.CREATED }
        compose.mainClock.advanceTimeBy(100)
        val before = reads
        compose.mainClock.advanceTimeBy(180_000)
        assertEquals("no tick in the background", before, reads)
        clock = base.plusSeconds(2 * 3_600)
        compose.runOnUiThread { owner.lifecycle.currentState = Lifecycle.State.RESUMED }
        Snapshot.sendApplyNotifications()
        repeat(4) { compose.mainClock.advanceTimeByFrame() }
        compose.onNodeWithText("Synced · 2h ago").assertExists()
    }
}
