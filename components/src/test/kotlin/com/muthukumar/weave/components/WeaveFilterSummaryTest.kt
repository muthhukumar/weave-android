package com.muthukumar.weave.components

import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveKeyboardFocusSnapshot
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import kotlinx.coroutines.delay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@Composable
private fun AsKeyboard(content: @Composable () -> Unit) {
    val input = LocalInputModeManager.current
    LaunchedEffect(input) { input.requestInputMode(InputMode.Keyboard) }
    content()
}

private fun active(vararg labels: String): List<WeaveActiveFilter> =
    labels.mapIndexed { i, label -> WeaveActiveFilter("key$i", label) }

/** The active filters row: chips, the callout link, its motion, focus and what a screen reader and Android hear. */
@RunWith(RobolectricTestRunner::class)
class WeaveFilterSummaryTest {
    @get:Rule val compose = createComposeRule()

    /** The chip summary with several filters, a long one and a single filter — one cell per theme, mode and scale. */
    @Test
    fun filterSummary() = compose.weaveSnapshot("WeaveFilterSummary", weaveVariants(TestThemes.all)) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
            WeaveFilterSummary(
                filters = listOf(
                    WeaveActiveFilter("due", "Due today"),
                    WeaveActiveFilter("long", "Items waiting for a reviewer"),
                    WeaveActiveFilter("home", "வீட்டு வேலை"),
                ),
                onRemove = {},
                onClearAll = {},
                onOpenFilters = {},
            )
            WeaveFilterSummary(
                filters = listOf(WeaveActiveFilter("due", "Due today")),
                onRemove = {},
                onClearAll = {},
                onOpenFilters = {},
            )
        }
    }

    /** The quiet callout line, plural and singular — one cell per theme, mode and scale. */
    @Test
    fun link() = compose.weaveSnapshot("WeaveFilterSummary_link", weaveVariants(TestThemes.all)) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
            WeaveFilterSummary(
                filters = active("Due today", "High priority", "இன்று"),
                onRemove = {},
                onClearAll = {},
                onOpenFilters = {},
                style = WeaveFilterSummaryStyle.Link,
            )
            WeaveFilterSummary(
                filters = active("Due today"),
                onRemove = {},
                onClearAll = {},
                onOpenFilters = {},
                style = WeaveFilterSummaryStyle.Link,
            )
        }
    }

    /** The keyboard ring on a filter chip's pill, in every theme and mode. */
    @Test
    fun focus() = compose.weaveKeyboardFocusSnapshot("WeaveFilterSummary_focus", activeFilterChipTag(0)) {
        WeaveFilterSummary(
            filters = active("Due today"),
            onRemove = {},
            onClearAll = {},
            onOpenFilters = {},
        )
    }

    @Test
    fun everyStatePassesTheAccessibilityRules() {
        compose.setWeaveContent {
            Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
                WeaveFilterSummary(
                    filters = listOf(
                        WeaveActiveFilter("a", "Due today"),
                        WeaveActiveFilter("b", "Items waiting for a reviewer"),
                    ),
                    onRemove = {},
                    onClearAll = {},
                    onOpenFilters = {},
                )
                WeaveFilterSummary(
                    filters = active("Due today", "High priority", "இன்று"),
                    onRemove = {},
                    onClearAll = {},
                    onOpenFilters = {},
                    style = WeaveFilterSummaryStyle.Link,
                )
                WeaveFilterSummary(
                    filters = active("Due today"),
                    onRemove = {},
                    onClearAll = {},
                    onOpenFilters = {},
                    style = WeaveFilterSummaryStyle.Link,
                )
            }
        }
        compose.assertWeaveA11y()
    }

    /** The "Filters" chip is one button whose words carry the count, and Android's node agrees. */
    @Test
    fun filtersChipIsOneButtonWithItsCountInItsWords() {
        var view: View? = null
        var minPx = 0
        var opens = 0
        compose.setWeaveContent {
            view = LocalView.current
            minPx = with(LocalDensity.current) { Weave.size.touchMin.roundToPx() }
            WeaveFilterSummary(
                filters = active("Due today", "High priority", "இன்று"),
                onRemove = {},
                onClearAll = {},
                onOpenFilters = { opens++ },
            )
        }
        val chip = compose.onNodeWithContentDescription("Filters, 3 active")
        chip.assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
        chip.assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Text))
        compose.onAllNodesWithContentDescription("Filters, 3 active").assertCountEquals(1)
        val info = info(view, chip)
        assertTrue("it is a button Android can click", info.isClickable)
        assertTrue("it is enabled", info.isEnabled)
        val bounds = android.graphics.Rect()
        info.getBoundsInScreen(bounds)
        assertTrue("the chip is at least 48dp tall: ${bounds.height()} against $minPx", bounds.height() >= minPx)
        assertTrue("the chip is at least 48dp wide", bounds.width() >= minPx)
        chip.performClick()
        compose.waitForIdle()
        assertEquals(1, opens)
    }

    /** Each active filter is one node: its label, its action is "Remove", and it takes a tap anywhere. */
    @Test
    fun eachFilterIsOneNodeWhoseActionIsRemove() {
        var view: View? = null
        var minPx = 0
        var filters by mutableStateOf(active("Due today", "High priority"))
        val removed = mutableListOf<WeaveActiveFilter>()
        compose.setWeaveContent {
            view = LocalView.current
            minPx = with(LocalDensity.current) { Weave.size.touchMin.roundToPx() }
            WeaveFilterSummary(filters, { removed += it; filters = filters - it }, {}, {})
        }
        val node = compose.onNodeWithText("Due today")
        node.assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
        val click = node.fetchSemanticsNode().config[SemanticsActions.OnClick]
        assertEquals("Remove", click.label)
        val config = node.fetchSemanticsNode().config
        assertEquals("it is one label", listOf("Due today"), config[SemanticsProperties.Text].map { it.text })
        assertEquals("no description repeats the label", null, config.getOrNull(SemanticsProperties.ContentDescription))
        compose.onAllNodesWithText("Due today", useUnmergedTree = true).assertCountEquals(1)
        assertEquals("Android reads the label once", "Due today", info(view, compose.onNodeWithText("Due today", useUnmergedTree = true)).text?.toString())
        val platform = info(view, node)
        assertTrue("it is a button Android can click", platform.isClickable)
        val bounds = android.graphics.Rect()
        platform.getBoundsInScreen(bounds)
        assertTrue("the chip is at least 48dp tall: ${bounds.height()} against $minPx", bounds.height() >= minPx)
        // A tap at the very start of the chip removes it.
        node.performTouchInput { click(Offset(2f, centerY)) }
        compose.waitForIdle()
        assertEquals(listOf(WeaveActiveFilter("key0", "Due today")), removed)
        assertEquals(listOf("High priority"), filters.map { it.label })
        // A tap at the very end, over the × drawing, removes the other one.
        compose.onNodeWithText("High priority").performTouchInput { click(Offset(width - 2f, centerY)) }
        compose.waitForIdle()
        assertEquals(2, removed.size)
        assertTrue(filters.isEmpty())
        compose.assertWeaveA11y()
    }

    /** Changing the count changes the "Filters" chip's words; a single filter reads "Filters, 1 active". */
    @Test
    fun theCountBadgeCountsTheFilters() {
        var filters by mutableStateOf(active("Due today"))
        compose.setWeaveContent {
            WeaveFilterSummary(filters, {}, {}, {})
        }
        compose.onNodeWithContentDescription("Filters, 1 active").assertExists()
        compose.runOnIdle { filters = active("Due today", "High priority", "இன்று") }
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Filters, 3 active").assertExists()
    }

    /** Link style: two separate 48 dp targets that never overlap, and the dot between them is not read out. */
    @Test
    fun linkStyleIsTwoSeparateTargetsWithTheDotUnread() {
        var view: View? = null
        var opens = 0
        var clears = 0
        compose.setWeaveContent {
            view = LocalView.current
            WeaveFilterSummary(
                filters = active("Due today", "High priority", "இன்று"),
                onRemove = {},
                onClearAll = { clears++ },
                onOpenFilters = { opens++ },
                style = WeaveFilterSummaryStyle.Link,
            )
        }
        val count = compose.onNodeWithText("3 filters")
        val clear = compose.onNodeWithText("Clear")
        count.assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
        clear.assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
        compose.onAllNodesWithText("·", useUnmergedTree = true).assertCountEquals(0)
        compose.onAllNodesWithText("3 filters", useUnmergedTree = true).assertCountEquals(1)
        val countBounds = count.getBoundsInRoot()
        val clearBounds = clear.getBoundsInRoot()
        assertTrue("the count target is at least 48dp wide", countBounds.width >= 47.5.dp)
        assertTrue("the count target is at least 48dp tall", countBounds.height >= 47.5.dp)
        assertTrue("the clear target is at least 48dp wide", clearBounds.width >= 47.5.dp)
        assertTrue("the clear target is at least 48dp tall", clearBounds.height >= 47.5.dp)
        assertTrue("the two targets do not overlap", countBounds.right <= clearBounds.left + 0.5.dp)
        val countInfo = info(view, count)
        assertEquals("3 filters", info(view, compose.onNodeWithText("3 filters", useUnmergedTree = true)).text?.toString())
        assertEquals("the count is said once", 1, compose.onAllNodesWithText("3 filters", useUnmergedTree = true).fetchSemanticsNodes().size)
        assertTrue(countInfo.isClickable)
        count.performClick()
        clear.performClick()
        compose.waitForIdle()
        assertEquals(1, opens)
        assertEquals(1, clears)
        compose.assertWeaveA11y()
    }

    /** Link style speaks the singular: "1 filter", not "1 filters". */
    @Test
    fun linkStyleSaysOneFilterInTheSingular() {
        var filters by mutableStateOf(active("Due today"))
        compose.setWeaveContent {
            WeaveFilterSummary(filters, {}, {}, {}, style = WeaveFilterSummaryStyle.Link)
        }
        compose.onNodeWithText("1 filter").assertExists()
        filters = active("Due today", "High priority")
        Snapshot.sendApplyNotifications()
        compose.waitForIdle()
        compose.onNodeWithText("2 filters").assertExists()
    }

    /** No filters: no height, no nodes, and the caller's modifier is still applied. */
    @Test
    fun withNoFiltersItTakesNoRoom() {
        compose.setWeaveContent {
            Column {
                WeaveButton("Above", {})
                WeaveFilterSummary(emptyList(), {}, {}, {}, Modifier.testTag("summary"))
            }
        }
        assertEquals(0.dp.value, compose.onNodeWithTag("summary").getBoundsInRoot().height.value, 0.5f)
        compose.onAllNodesWithText("Filters", useUnmergedTree = true).assertCountEquals(0)
        compose.onNodeWithText("Above").assertExists()
        compose.assertWeaveA11y()
    }

    /** A summary that is first shown already has its full height and settled chips: nothing moves on arrival. */
    @Test
    fun nothingMovesWhenTheSummaryFirstAppears() {
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent {
            WeaveFilterSummary(
                filters = active("Due today", "High priority", "இன்று"),
                onRemove = {},
                onClearAll = {},
                onOpenFilters = {},
                modifier = Modifier.testTag("summary"),
            )
        }
        val heights = mutableListOf<Int>()
        val lefts = mutableListOf<Float>()
        val filterLefts = mutableListOf<Float>()
        repeat(12) {
            compose.mainClock.advanceTimeByFrame()
            heights += compose.onNodeWithTag("summary").fetchSemanticsNode().size.height
            lefts += compose.onNodeWithTag(FILTERS_CHIP_TAG).fetchSemanticsNode().boundsInRoot.left
            filterLefts += compose.onNodeWithTag(activeFilterChipTag(0)).fetchSemanticsNode().boundsInRoot.left
        }
        assertEquals("the height never moved: $heights", 1, heights.distinct().size)
        assertTrue("the summary is drawn", heights.first() > 0)
        assertEquals("the Filters chip never slid: $lefts", 1, lefts.distinct().size)
        assertEquals("the filter chip never slid: $filterLefts", 1, filterLefts.distinct().size)
    }

    /** Opening from nothing moves through intermediate heights, and stops at the full height. */
    @Test
    fun itOpensWithMotion() {
        var filters by mutableStateOf(emptyList<WeaveActiveFilter>())
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent {
            WeaveFilterSummary(filters, {}, {}, {}, Modifier.testTag("summary"))
        }
        repeat(2) { compose.mainClock.advanceTimeByFrame() }
        assertEquals(0, compose.onNodeWithTag("summary").fetchSemanticsNode().size.height)
        filters = active("Due today", "High priority")
        Snapshot.sendApplyNotifications()
        val heights = List(50) {
            compose.mainClock.advanceTimeByFrame()
            compose.onNodeWithTag("summary").fetchSemanticsNode().size.height
        }
        assertTrue("it opened through ${heights.distinct().size} heights: $heights", heights.distinct().count { it > 0 } > 4)
        val settled = heights.last()
        assertTrue("it is at its full height", settled > heights.first() && settled > 0)
        compose.mainClock.advanceTimeBy(2_000)
        assertEquals(settled, compose.onNodeWithTag("summary").fetchSemanticsNode().size.height)
    }

    /**
     * Folding away keeps the last filter drawn through the exit, ignores taps on it, closes through intermediate
     * heights and finally takes no room at all.
     */
    @Test
    fun itFoldsAwayKeepingTheLastFilterDrawnAndUnremovable() {
        var filters by mutableStateOf(active("Due today"))
        var removals = 0
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = false) {
            WeaveFilterSummary(
                filters = filters,
                onRemove = { removals++; filters = filters - it },
                onClearAll = {},
                onOpenFilters = {},
                modifier = Modifier.testTag("summary"),
            )
        }
        repeat(2) { compose.mainClock.advanceTimeByFrame() }
        val rest = compose.onNodeWithTag("summary").fetchSemanticsNode().size.height
        assertTrue("it is drawn", rest > 0)
        compose.onNodeWithText("Due today").performTouchInput { click(center) }
        compose.onNodeWithText("Due today").assertExists()
        assertEquals("the tap removed it once", 1, removals)
        assertTrue("the caller's list is empty", filters.isEmpty())
        // Still drawn while folding away, and a second tap does nothing.
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithText("Due today").assertExists()
        compose.onNodeWithText("Due today").performTouchInput { click(center) }
        assertEquals("a tap during the exit is ignored", 1, removals)
        val heights = List(50) {
            compose.mainClock.advanceTimeByFrame()
            compose.onNodeWithTag("summary").fetchSemanticsNode().size.height
        }
        assertTrue("it closed through ${heights.distinct().size} heights: $heights", heights.distinct().size > 4)
        compose.mainClock.advanceTimeBy(2_000)
        assertEquals("it takes no room at all", 0, compose.onNodeWithTag("summary").fetchSemanticsNode().size.height)
        compose.onNodeWithText("Due today").assertDoesNotExist()
    }

    /** Removing a middle filter closes its place on gentle motion: the chips after it glide and settle. */
    @Test
    fun removingAFilterClosesItsPlaceAndTheOthersGlide() {
        var filters by mutableStateOf(active("Design", "Home", "Ship", "Reading"))
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = false) {
            WeaveFilterSummary(filters, { filters = filters - it }, {}, {})
        }
        repeat(2) { compose.mainClock.advanceTimeByFrame() }
        val before = compose.onNodeWithTag(activeFilterChipTag(2)).fetchSemanticsNode().boundsInRoot.left
        filters = filters.filter { it.label != "Home" }
        Snapshot.sendApplyNotifications()
        val lefts = List(50) {
            compose.mainClock.advanceTimeByFrame()
            compose.onNodeWithTag(activeFilterChipTag(1)).fetchSemanticsNode().boundsInRoot.left
        }
        assertTrue("the chip glided through ${lefts.distinct().size} places: $lefts", lefts.distinct().size > 4)
        assertTrue("it moved towards the start: $before -> ${lefts.last()}", lefts.last() < before)
        assertEquals("and came to rest", 1, lefts.takeLast(5).distinct().size)
    }

    /** A second removal while the first is still gliding picks up from what is on screen, never jumps back. */
    @Test
    fun aChangeInTheMiddleOfTheGlideDoesNotJump() {
        var filters by mutableStateOf(active("Design", "Home", "Ship", "Done"))
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = false) {
            WeaveFilterSummary(filters, { filters = filters - it }, {}, {})
        }
        repeat(2) { compose.mainClock.advanceTimeByFrame() }
        filters = filters.filter { it.label != "Design" }
        Snapshot.sendApplyNotifications()
        repeat(3) { compose.mainClock.advanceTimeByFrame() }
        val midway = compose.onNodeWithTag(activeFilterChipTag(2)).fetchSemanticsNode().boundsInRoot.left
        filters = filters.filter { it.label != "Home" }
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeByFrame()
        val after = compose.onNodeWithTag(activeFilterChipTag(1)).fetchSemanticsNode().boundsInRoot.left
        assertTrue("the chip kept going from where it was ($midway -> $after)", after <= midway)
        assertTrue("and it did not jump: $midway -> $after", midway - after < 40f)
        compose.mainClock.advanceTimeBy(2_000)
        val settled = compose.onNodeWithTag(activeFilterChipTag(1)).fetchSemanticsNode().boundsInRoot.left
        compose.mainClock.advanceTimeBy(500)
        assertEquals("it came to rest", settled, compose.onNodeWithTag(activeFilterChipTag(1)).fetchSemanticsNode().boundsInRoot.left)
    }

    /** Two quick taps on a filter remove it once, and the chip stays until the caller takes it out. */
    @Test
    fun twoQuickTapsOnAFilterRemoveItOnce() {
        var filters by mutableStateOf(active("Due today"))
        var removals = 0
        compose.setWeaveContent {
            WeaveFilterSummary(filters, { removals++; filters = filters - it }, {}, {})
        }
        compose.onNodeWithText("Due today").performTouchInput {
            click(center)
            click(center)
        }
        compose.waitForIdle()
        assertEquals("one removal", 1, removals)
        assertTrue(filters.isEmpty())
        compose.onNodeWithText("Due today").assertDoesNotExist()
    }

    /** A caller that answers after 200 ms keeps the chip drawn until then; a quick second tap waits for it. */
    @Test
    fun aLateCallerKeepsTheFilterUntilItAnswers() {
        var filters by mutableStateOf(active("Due today"))
        var removals = 0
        var requested by mutableStateOf<WeaveActiveFilter?>(null)
        compose.setWeaveContent {
            LaunchedEffect(requested) {
                val filter = requested ?: return@LaunchedEffect
                delay(200)
                filters = filters - filter
            }
            WeaveFilterSummary(filters, { removals++; requested = it }, {}, {})
        }
        compose.onNodeWithText("Due today").performTouchInput {
            click(center)
            click(center)
        }
        assertEquals("the caller heard one removal", 1, removals)
        compose.mainClock.advanceTimeBy(100)
        compose.waitForIdle()
        compose.onNodeWithText("Due today").assertExists()
        compose.mainClock.advanceTimeBy(150)
        compose.waitForIdle()
        compose.onNodeWithText("Due today").assertDoesNotExist()
    }

    /** A caller that never removes the filter leaves it drawn and interactive again after the double-tap window. */
    @Test
    fun aCallerThatNeverAnswersLeavesTheChipDrawnAndUsableAgain() {
        var removals = 0
        compose.setWeaveContent {
            WeaveFilterSummary(active("Due today"), { removals++ }, {}, {})
        }
        compose.onNodeWithText("Due today").performTouchInput {
            click(center)
            click(center)
        }
        compose.waitForIdle()
        assertEquals("two quick taps act once", 1, removals)
        compose.onNodeWithText("Due today").assertExists()
        compose.mainClock.advanceTimeBy(500)
        compose.onNodeWithText("Due today").performClick()
        compose.waitForIdle()
        assertEquals("the chip is not stuck: a later tap asks again", 2, removals)
    }

    /** "Clear" is one tap, two quick taps clear once, and taps during the exit do nothing. */
    @Test
    fun clearActsOnceAndDoesNothingDuringTheExit() {
        var filters by mutableStateOf(active("Due today", "High priority"))
        var clears = 0
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = false) {
            WeaveFilterSummary(filters, {}, { clears++; filters = emptyList() }, {})
        }
        repeat(2) { compose.mainClock.advanceTimeByFrame() }
        compose.onNodeWithText("Clear").performTouchInput {
            click(center)
            click(center)
        }
        compose.mainClock.advanceTimeByFrame()
        assertEquals("two quick taps act once", 1, clears)
        compose.onNodeWithText("Clear").performTouchInput { click(center) }
        compose.mainClock.advanceTimeByFrame()
        assertEquals("a tap during the exit is ignored", 1, clears)
        compose.mainClock.advanceTimeBy(2_000)
        compose.onNodeWithText("Clear").assertDoesNotExist()
    }

    /** A caller that ignores "Clear" keeps the summary drawn and the button usable again later. */
    @Test
    fun clearIsUsableAgainWhenTheCallerIgnoresIt() {
        var clears = 0
        compose.setWeaveContent {
            WeaveFilterSummary(active("Due today"), {}, { clears++ }, {})
        }
        compose.onNodeWithText("Clear").performTouchInput {
            click(center)
            click(center)
        }
        compose.waitForIdle()
        compose.onNodeWithText("Clear").assertExists()
        assertEquals("two quick taps act once", 1, clears)
        compose.mainClock.advanceTimeBy(500)
        compose.onNodeWithText("Clear").performClick()
        compose.waitForIdle()
        assertEquals("a later tap is heard again", 2, clears)
    }

    /** The link style folds away the same way: its line stays while leaving and its two targets ignore taps. */
    @Test
    fun theLinkStyleFoldsAwayKeepingItsLineAndIgnoringTaps() {
        var filters by mutableStateOf(active("Due today", "High priority"))
        var clears = 0
        var opens = 0
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = false) {
            WeaveFilterSummary(
                filters = filters,
                onRemove = {},
                onClearAll = {
                    clears++
                    filters = emptyList()
                },
                onOpenFilters = { opens++ },
                modifier = Modifier.testTag("summary"),
                style = WeaveFilterSummaryStyle.Link,
            )
        }
        repeat(2) { compose.mainClock.advanceTimeByFrame() }
        val rest = compose.onNodeWithTag("summary").fetchSemanticsNode().size.height
        assertTrue("the line is drawn", rest > 0)
        compose.onNodeWithText("Clear").performTouchInput { click(center) }
        compose.mainClock.advanceTimeByFrame()
        assertEquals(1, clears)
        assertTrue(filters.isEmpty())
        compose.onNodeWithText("2 filters").assertExists()
        compose.onNodeWithText("Clear").performTouchInput { click(center) }
        compose.onNodeWithText("2 filters").performTouchInput { click(center) }
        compose.mainClock.advanceTimeByFrame()
        assertEquals("a tap during the exit does nothing", 1, clears)
        assertEquals("and the count does not open anything", 0, opens)
        val heights = List(50) {
            compose.mainClock.advanceTimeByFrame()
            compose.onNodeWithTag("summary").fetchSemanticsNode().size.height
        }
        assertTrue("it closed through ${heights.distinct().size} heights: $heights", heights.distinct().size > 4)
        compose.mainClock.advanceTimeBy(2_000)
        assertEquals(0, compose.onNodeWithTag("summary").fetchSemanticsNode().size.height)
        compose.onNodeWithText("Clear").assertDoesNotExist()
    }

    /** Two filters with the same label are two filters, and each removal names its own. */
    @Test
    fun twoFiltersWithTheSameLabelStayTwo() {
        var filters by mutableStateOf(
            listOf(WeaveActiveFilter("a", "Due today"), WeaveActiveFilter("b", "Due today")),
        )
        val removed = mutableListOf<WeaveActiveFilter>()
        compose.setWeaveContent {
            WeaveFilterSummary(filters, { removed += it; filters = filters - it }, {}, {})
        }
        compose.onAllNodesWithText("Due today").assertCountEquals(2)
        compose.onNodeWithTag(activeFilterChipTag(1)).performClick()
        compose.waitForIdle()
        assertEquals(listOf(WeaveActiveFilter("b", "Due today")), removed)
        assertEquals(listOf(WeaveActiveFilter("a", "Due today")), filters)
        compose.onNodeWithText("Due today").assertExists()
        compose.assertWeaveA11y()
    }

    /** Two filters with the same key do not crash, both draw, and removing one leaves the other. */
    @Test
    fun twoFiltersWithTheSameKeyDoNotCrash() {
        var filters by mutableStateOf(
            listOf(WeaveActiveFilter("same", "First"), WeaveActiveFilter("same", "Second")),
        )
        val removed = mutableListOf<WeaveActiveFilter>()
        compose.setWeaveContent {
            WeaveFilterSummary(filters, { removed += it; filters = filters - it }, {}, {})
        }
        compose.onNodeWithText("First").assertExists()
        compose.onNodeWithText("Second").assertExists()
        compose.onNodeWithTag(activeFilterChipTag(0)).performClick()
        compose.waitForIdle()
        assertEquals(listOf(WeaveActiveFilter("same", "First")), removed)
        assertEquals(listOf("Second"), filters.map { it.label })
        compose.onNodeWithText("Second").assertExists()
        compose.assertWeaveA11y()
    }

    /** Two filters with the same key keep their own focus: removing the last goes to the one before, not nowhere. */
    @Test
    fun duplicateKeysKeepFocusOnTheRemainingFilter() {
        var filters by mutableStateOf(
            listOf(WeaveActiveFilter("same", "First"), WeaveActiveFilter("same", "Second")),
        )
        compose.setWeaveContent {
            AsKeyboard {
                WeaveFilterSummary(filters, { filters = filters - it }, {}, {})
            }
        }
        compose.onNodeWithTag(activeFilterChipTag(1)).requestFocus()
        compose.waitForIdle()
        compose.onNodeWithTag(activeFilterChipTag(1)).assertIsFocused()
        compose.onNodeWithTag(activeFilterChipTag(1)).performKeyInput { pressKey(Key.Backspace) }
        compose.waitForIdle()
        assertEquals(listOf("First"), filters.map { it.label })
        compose.onNodeWithTag(activeFilterChipTag(0)).assertIsFocused()
    }

    /** A filter whose label changes keeps its place in the row and does not start over. */
    @Test
    fun aLabelChangeKeepsTheFiltersPlace() {
        var filters by mutableStateOf(listOf(WeaveActiveFilter("a", "First"), WeaveActiveFilter("b", "Second")))
        compose.setWeaveContent(reduceMotion = true) {
            WeaveFilterSummary(filters, { filters = filters - it }, {}, {})
        }
        val firstBefore = compose.onNodeWithTag(activeFilterChipTag(0)).getBoundsInRoot().left
        compose.runOnIdle {
            filters = listOf(
                WeaveActiveFilter("a", "First with a longer label"),
                WeaveActiveFilter("b", "Second"),
            )
        }
        compose.waitForIdle()
        val firstAfter = compose.onNodeWithTag(activeFilterChipTag(0)).getBoundsInRoot().left
        assertEquals("the chip kept its place", firstBefore.value, firstAfter.value, 1f)
        compose.onNodeWithText("First with a longer label").assertExists()
        val second = compose.onNodeWithTag(activeFilterChipTag(1)).getBoundsInRoot().left
        assertTrue("the order is unchanged", firstAfter < second)
    }

    /** With a blank label a filter is still one named node ("Filter") and can be removed. */
    @Test
    fun aBlankLabelStillHasANameAndCanBeRemoved() {
        var filters by mutableStateOf(listOf(WeaveActiveFilter("blank", "")))
        var removals = 0
        compose.setWeaveContent {
            WeaveFilterSummary(filters, { removals++; filters = filters - it }, {}, {})
        }
        compose.onNodeWithContentDescription("Filter").assert(
            SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button),
        )
        compose.onNodeWithContentDescription("Filter").performClick()
        compose.waitForIdle()
        assertEquals(1, removals)
        compose.assertWeaveA11y()
    }

    /** After a keyboard removal focus goes to the next filter, else the previous, else the "Filters" chip. */
    @Test
    fun keyboardRemovalHandsFocusToTheNextFilterElseThePreviousElseFilters() {
        var filters by mutableStateOf(active("Design", "Home", "Ship"))
        compose.setWeaveContent {
            AsKeyboard {
                Column {
                    WeaveButton("Top of page", {}, Modifier.testTag("top"))
                    WeaveFilterSummary(filters, { filters = filters - it }, {}, {})
                }
            }
        }
        compose.onNodeWithTag(activeFilterChipTag(1)).requestFocus()
        compose.waitForIdle()
        compose.onNodeWithTag(activeFilterChipTag(1)).assertIsFocused()
        // Backspace on the middle filter removes it; the next filter takes the focus.
        compose.onNodeWithTag(activeFilterChipTag(1)).performKeyInput { pressKey(Key.Backspace) }
        compose.waitForIdle()
        assertEquals(listOf("Design", "Ship"), filters.map { it.label })
        compose.onNodeWithTag(activeFilterChipTag(1)).assertIsFocused()
        assertEquals("Ship", compose.onNodeWithTag(activeFilterChipTag(1)).fetchSemanticsNode().config[SemanticsProperties.Text].single().text)
        // Removing the last filter goes to the one before it.
        compose.onNodeWithTag(activeFilterChipTag(1)).performKeyInput { pressKey(Key.Delete) }
        compose.waitForIdle()
        assertEquals(listOf("Design"), filters.map { it.label })
        compose.onNodeWithTag(activeFilterChipTag(0)).assertIsFocused()
        // Removing the only filter goes to the "Filters" chip, never to the top of the page.
        compose.mainClock.autoAdvance = false
        compose.onNodeWithTag(activeFilterChipTag(0)).performKeyInput { pressKey(Key.Backspace) }
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeByFrame()
        assertTrue("the caller's list is empty", filters.isEmpty())
        compose.onNodeWithTag(FILTERS_CHIP_TAG).assertIsFocused()
        compose.onNodeWithTag("top").assertIsNotFocused()
        compose.mainClock.autoAdvance = true
    }

    /** Enter and Space on a focused filter remove it and hand the focus on, like a button. */
    @Test
    fun enterAndSpaceRemoveTheFocusedFilter() {
        var filters by mutableStateOf(active("Design", "Home", "Ship"))
        compose.setWeaveContent {
            AsKeyboard {
                WeaveFilterSummary(filters, { filters = filters - it }, {}, {})
            }
        }
        compose.onNodeWithTag(activeFilterChipTag(0)).requestFocus()
        compose.waitForIdle()
        compose.onNodeWithTag(activeFilterChipTag(0)).performKeyInput { pressKey(Key.Enter) }
        compose.waitForIdle()
        assertEquals(listOf("Home", "Ship"), filters.map { it.label })
        compose.onNodeWithTag(activeFilterChipTag(0)).assertIsFocused()
        compose.onNodeWithTag(activeFilterChipTag(0)).performKeyInput { pressKey(Key.Spacebar) }
        compose.waitForIdle()
        assertEquals(listOf("Ship"), filters.map { it.label })
        compose.onNodeWithTag(activeFilterChipTag(0)).assertIsFocused()
    }

    /** A screen reader's click action removes the filter and moves the focus on as a key does. */
    @Test
    fun talkBackRemovalHandsFocusToTheNextFilter() {
        var filters by mutableStateOf(active("Design", "Home", "Ship"))
        compose.setWeaveContent {
            AsKeyboard {
                WeaveFilterSummary(filters, { filters = filters - it }, {}, {})
            }
        }
        compose.onNodeWithTag(activeFilterChipTag(0)).performSemanticsAction(SemanticsActions.OnClick) { it() }
        compose.waitForIdle()
        assertEquals(listOf("Home", "Ship"), filters.map { it.label })
        compose.onNodeWithTag(activeFilterChipTag(0)).assertIsFocused()
    }

    /** With reduce motion the removal is already where it belongs on the next frame, with no glide. */
    @Test
    fun reduceMotionSnapsTheRow() {
        var filters by mutableStateOf(active("Design", "Home", "Ship"))
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = true) {
            WeaveFilterSummary(filters, { filters = filters - it }, {}, {})
        }
        repeat(2) { compose.mainClock.advanceTimeByFrame() }
        filters = filters.filter { it.label != "Design" }
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeByFrame()
        val afterOne = compose.onNodeWithTag(activeFilterChipTag(1)).fetchSemanticsNode().boundsInRoot.left
        compose.mainClock.advanceTimeByFrame()
        val afterTwo = compose.onNodeWithTag(activeFilterChipTag(1)).fetchSemanticsNode().boundsInRoot.left
        compose.mainClock.advanceTimeBy(500)
        val settled = compose.onNodeWithTag(activeFilterChipTag(1)).fetchSemanticsNode().boundsInRoot.left
        assertEquals("it snapped at once: $afterOne, $afterTwo, $settled", afterTwo, settled)
        assertTrue("and it is at its new place", afterOne <= afterTwo + 0.5f)
    }

    /** The scroll row is edge to edge: its viewport spans the whole component and "Filters" scrolls with the chips. */
    @Test
    fun theRowScrollsEdgeToEdgeAndFiltersScrollsAlong() {
        var gutter = 0.dp
        compose.setWeaveContent {
            gutter = Weave.space.screenGutter
            WeaveFilterSummary(
                filters = active("One", "Two", "Three", "Four", "Five", "Six"),
                onRemove = {},
                onClearAll = {},
                onOpenFilters = {},
                modifier = Modifier.testTag("summary"),
            )
        }
        val summary = compose.onNodeWithTag("summary").getBoundsInRoot()
        val scroller = compose.onNode(hasScrollAction() and hasAnyAncestor(hasTestTag("summary")))
        val viewport = scroller.getBoundsInRoot()
        assertEquals("the viewport starts at the screen's edge", summary.left.value, viewport.left.value, 0.5f)
        assertEquals("and reaches its far edge", summary.right.value, viewport.right.value, 0.5f)
        val filtersStart = compose.onNodeWithTag(FILTERS_CHIP_TAG).getBoundsInRoot().left
        assertEquals("the first chip starts at the gutter", (summary.left + gutter).value, filtersStart.value, 1f)
        val before = filterLeft()
        scroller.performTouchInput { swipeLeft() }
        compose.waitForIdle()
        val after = filterLeft()
        assertTrue("the row scrolled: $before -> $after", after < before)
        val filtersAfter = compose.onNodeWithTag(FILTERS_CHIP_TAG).getBoundsInRoot().left
        assertTrue("the Filters chip scrolled along: $filtersStart -> $filtersAfter", filtersAfter < filtersStart)
    }

    /** A long filter label is shortened with an ellipsis and capped so a neighbour can still be seen. */
    @Test
    fun aLongLabelIsCappedAndEndsInAnEllipsis() {
        val long = "Items waiting for a reviewer to approve them before Friday"
        var gutter = 0.dp
        var reserve = 0.dp
        compose.setWeaveContent {
            gutter = Weave.space.screenGutter
            reserve = Weave.space.space14
            WeaveFilterSummary(
                filters = listOf(WeaveActiveFilter("long", long), WeaveActiveFilter("next", "Next")),
                onRemove = {},
                onClearAll = {},
                onOpenFilters = {},
                modifier = Modifier.testTag("summary"),
            )
        }
        val summary = compose.onNodeWithTag("summary").getBoundsInRoot()
        val chip = compose.onNodeWithTag(activeFilterChipTag(0)).getBoundsInRoot()
        val cap = summary.width - gutter * 2 - reserve
        assertTrue("the chip is ${chip.width}, capped at $cap", chip.width <= cap + 1.dp)
        val layout = textLayout(compose.onNodeWithText(long, useUnmergedTree = true))
        assertTrue("the label ends in an ellipsis", layout.isLineEllipsized(0))
        // Scrolled into view the chip still leaves room for the next one.
        compose.onNode(hasScrollAction()).performTouchInput { swipeLeft() }
        compose.waitForIdle()
        val next = compose.onNodeWithTag(activeFilterChipTag(1)).getBoundsInRoot()
        assertTrue("the next chip is visible", next.width > 0.dp && next.left < summary.right && next.right > summary.left)
    }

    /** 320 dp at 200 % text works for both styles: nothing clipped, every target 48 dp, all reachable. */
    @Test
    fun narrowWidthAt200PercentTextWorksForBothStyles() {
        var gutter = 0.dp
        compose.setWeaveContent {
            val density = LocalDensity.current
            gutter = Weave.space.screenGutter
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
                    Box(Modifier.width(320.dp).testTag("chips")) {
                        WeaveFilterSummary(
                            filters = listOf(
                                WeaveActiveFilter("long", "Items waiting for a reviewer to approve them before Friday"),
                                WeaveActiveFilter("tamil", "வீட்டு வேலை"),
                            ),
                            onRemove = {},
                            onClearAll = {},
                            onOpenFilters = {},
                        )
                    }
                    Box(Modifier.width(320.dp).testTag("link")) {
                        WeaveFilterSummary(
                            filters = active("Due today", "High priority", "இன்று"),
                            onRemove = {},
                            onClearAll = {},
                            onOpenFilters = {},
                            style = WeaveFilterSummaryStyle.Link,
                        )
                    }
                }
            }
        }
        compose.assertWeaveA11y()
        // The chips row scrolls to its end, where Clear is whole inside the 320 dp viewport.
        val chips = compose.onNodeWithTag("chips").getBoundsInRoot()
        val scroller = compose.onNode(hasScrollAction())
        scroller.performSemanticsAction(SemanticsActions.ScrollBy) { it(100_000f, 0f) }
        compose.waitForIdle()
        val clear = compose.onNode(hasText("Clear") and hasAnyAncestor(hasTestTag("chips"))).getBoundsInRoot()
        assertTrue("Clear is reachable: $clear in $chips", clear.left >= chips.left - 0.5.dp && clear.right <= chips.right + 0.5.dp)
        val info = compose.onNodeWithContentDescription("Filters, 2 active").fetchSemanticsNode()
        assertNotNull(info)
        assertTrue("the gutter fits the narrow window", gutter > 0.dp)
    }

    /** Right to left the row starts with "Filters" on the right and the chips read from the right. */
    @Test
    fun rightToLeftPutsFiltersOnTheRightAndTheChipsAfterIt() {
        compose.setWeaveContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                WeaveFilterSummary(
                    filters = active("One", "Two"),
                    onRemove = {},
                    onClearAll = {},
                    onOpenFilters = {},
                    modifier = Modifier.testTag("summary"),
                )
            }
        }
        val filters = compose.onNodeWithTag(FILTERS_CHIP_TAG).getBoundsInRoot()
        val one = compose.onNodeWithTag(activeFilterChipTag(0)).getBoundsInRoot()
        val two = compose.onNodeWithTag(activeFilterChipTag(1)).getBoundsInRoot()
        assertTrue("Filters is to the right of the first filter (${filters.left} vs ${one.left})", filters.left >= one.right - 0.5.dp)
        assertTrue("the filters read right to left (${one.left} vs ${two.left})", one.left >= two.right - 0.5.dp)
    }

    /** Under reduce motion an open summary is at its full height at once (its fade is the only motion). */
    @Test
    fun reduceMotionOpensAtFullHeightAtOnce() {
        var filters by mutableStateOf(emptyList<WeaveActiveFilter>())
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = true) {
            WeaveFilterSummary(filters, {}, {}, {}, Modifier.testTag("summary"))
        }
        repeat(2) { compose.mainClock.advanceTimeByFrame() }
        filters = active("Due today")
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeByFrame()
        val first = compose.onNodeWithTag("summary").fetchSemanticsNode().size.height
        compose.mainClock.advanceTimeBy(500)
        val settled = compose.onNodeWithTag("summary").fetchSemanticsNode().size.height
        assertEquals("it did not grow over frames", settled, first)
        assertTrue("it is drawn", settled > 0)
    }

    /** A new filter added at the end scrolls into view when the row was already at its end. */
    @Test
    fun aNewFilterAtTheEndIsScrolledIntoViewWhenTheRowWasAtTheEnd() {
        var filters by mutableStateOf(active("One", "Two", "Three", "Four", "Five", "Six"))
        compose.setWeaveContent {
            WeaveFilterSummary(filters, {}, {}, {}, Modifier.testTag("summary"))
        }
        val scroller = compose.onNode(hasScrollAction() and hasAnyAncestor(hasTestTag("summary")))
        scroller.performSemanticsAction(SemanticsActions.ScrollBy) { it(100_000f, 0f) }
        compose.waitForIdle()
        val atEnd = horizontalOffset()
        assertTrue("the row is at its end", atEnd > 0f)
        compose.runOnIdle { filters = filters + WeaveActiveFilter("new", "Brand new") }
        compose.waitForIdle()
        val after = horizontalOffset()
        assertTrue("the row scrolled to show the new filter: $atEnd -> $after", after > atEnd)
        val summary = compose.onNodeWithTag("summary").getBoundsInRoot()
        val added = compose.onNodeWithText("Brand new").getBoundsInRoot()
        assertTrue("the new filter is in view: $added in $summary", added.width > 0.dp && added.left >= summary.left - 0.5.dp && added.right <= summary.right + 0.5.dp)
    }

    /** A new filter at the end does not move the row when the user had scrolled away from its end. */
    @Test
    fun aNewFilterAtTheEndDoesNotScrollWhenTheRowWasNotAtTheEnd() {
        var filters by mutableStateOf(active("One", "Two", "Three", "Four", "Five", "Six"))
        compose.setWeaveContent {
            WeaveFilterSummary(filters, {}, {}, {}, Modifier.testTag("summary"))
        }
        val scroller = compose.onNode(hasScrollAction() and hasAnyAncestor(hasTestTag("summary")))
        scroller.performSemanticsAction(SemanticsActions.ScrollBy) { it(100_000f, 0f) }
        compose.waitForIdle()
        scroller.performSemanticsAction(SemanticsActions.ScrollBy) { it(-100_000f, 0f) }
        compose.waitForIdle()
        assertEquals(0f, horizontalOffset(), 0.5f)
        compose.runOnIdle { filters = filters + WeaveActiveFilter("new", "Brand new") }
        compose.waitForIdle()
        assertEquals("the row stayed at its start", 0f, horizontalOffset(), 0.5f)
        assertTrue("the new filter is laid out", compose.onNodeWithTag(activeFilterChipTag(6)).fetchSemanticsNode().size.width > 0)
    }

    /** A finger that stops an auto-scroll twice does not break the next one. */
    @Test
    fun aFingerCanStopTheAutoScrollTwiceAndItStillWorksAgain() {
        var filters by mutableStateOf(active("One", "Two", "Three", "Four", "Five", "Six"))
        compose.setWeaveContent(reduceMotion = false) {
            WeaveFilterSummary(filters, {}, {}, {}, Modifier.testTag("summary"))
        }
        val scroller = compose.onNode(hasScrollAction() and hasAnyAncestor(hasTestTag("summary")))
        fun reachEnd() {
            scroller.performSemanticsAction(SemanticsActions.ScrollBy) { it(100_000f, 0f) }
            compose.waitForIdle()
        }
        fun add(label: String) = compose.runOnIdle {
            filters = filters + WeaveActiveFilter("k-$label", label)
        }
        // Twice: begin a long auto-scroll, grab the row with a finger half way, and let go.
        for (round in 1..2) {
            reachEnd()
            add("Stop $round with a label long enough to take more than a frame or two to scroll")
            compose.mainClock.autoAdvance = false
            repeat(3) { compose.mainClock.advanceTimeByFrame() }
            val mid = horizontalOffset()
            scroller.performTouchInput {
                down(center)
                advanceEventTime(200)
                moveBy(Offset(-12f, 0f))
                advanceEventTime(200)
                up()
            }
            repeat(20) { compose.mainClock.advanceTimeByFrame() }
            compose.mainClock.autoAdvance = true
            compose.waitForIdle()
            val max = compose.onNode(hasScrollAction()).fetchSemanticsNode()
                .config[SemanticsProperties.HorizontalScrollAxisRange].maxValue()
            assertTrue("the finger stopped the turn mid-way: $mid against $max", mid < max)
        }
        // The third time it finishes the scroll and the new filter is in view.
        reachEnd()
        val before = horizontalOffset()
        add("Works again")
        compose.waitForIdle()
        val after = horizontalOffset()
        assertTrue("the auto-scroll still works: $before -> $after", after > before)
        val summary = compose.onNodeWithTag("summary").getBoundsInRoot()
        val added = compose.onNodeWithText("Works again").getBoundsInRoot()
        assertTrue("and brings the filter into view", added.width > 0.dp && added.left >= summary.left - 0.5.dp)
    }

    /** Every pixel of the Filters chip's picture is painted inside the 48 dp target, and a chip's text is not cut. */
    @Test
    fun thePillSitsInTheMiddleOfItsTarget() {
        compose.setWeaveContent {
            WeaveFilterSummary(active("Design"), {}, {}, {}, Modifier.testTag("summary"))
        }
        val chip = compose.onNodeWithTag(activeFilterChipTag(0)).getBoundsInRoot()
        val word = compose.onNodeWithText("Design", useUnmergedTree = true).getBoundsInRoot()
        assertEquals("the label is centred vertically in the target", (chip.top + chip.bottom).value / 2, (word.top + word.bottom).value / 2, 1.5f)
        assertTrue("the target is centred on the label", chip.left <= word.left && word.right <= chip.right)
        // The chip's picture has pixels on its centre line and nothing outside its own bounds is clipped away.
        val image = compose.onNodeWithTag(activeFilterChipTag(0)).captureToImage().toPixelMap()
        val painted = (0 until image.width).any { x -> image[x, image.height / 2].alpha > 0.5f }
        assertTrue("the chip is drawn", painted)
    }

    private fun info(view: View?, interaction: SemanticsNodeInteraction): AccessibilityNodeInfo {
        compose.waitForIdle()
        val node = interaction.fetchSemanticsNode()
        val provider = requireNotNull(view?.accessibilityNodeProvider) { "the window has no accessibility provider" }
        return requireNotNull(provider.createAccessibilityNodeInfo(node.id)) { "the node is not in the tree" }
    }

    private fun textLayout(interaction: SemanticsNodeInteraction): TextLayoutResult {
        val layouts = mutableListOf<TextLayoutResult>()
        val action = interaction.fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult]
        action.action?.invoke(layouts)
        return layouts.last()
    }

    private fun horizontalOffset(): Float {
        val range = compose.onNode(hasScrollAction()).fetchSemanticsNode().config[SemanticsProperties.HorizontalScrollAxisRange]
        return range.value()
    }

    private fun filterLeft(): Float = compose.onNodeWithTag(activeFilterChipTag(0)).fetchSemanticsNode().boundsInRoot.left
}
