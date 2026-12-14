package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.advanceEventTime
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.down
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.moveBy
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.up
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.width
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveBadgeValue
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.setWeaveContent
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * WeaveTabPager: the pages and the tabs are one choice. What a tap, a swipe and a caller-driven change each announce,
 * how the underline follows a finger, where a page's own state lives, and what a screen reader reaches.
 */
@RunWith(RobolectricTestRunner::class)
class WeaveTabPagerTest {
    @get:Rule val compose = createComposeRule()

    private val pages = listOf("Today", "Tomorrow", "This week", "Later")

    private fun tabOf(value: String) = WeaveTab(
        label = value,
        badge = if (value == "Today") WeaveBadgeValue.Count(2) else null,
    )

    @Test
    fun tabPager() = compose.weaveSnapshot("WeaveTabPager", weaveVariants(TestThemes.all)) {
        Column(Modifier.padding(Weave.space.space4), verticalArrangement = Arrangement.spacedBy(Weave.space.space4)) {
            // The pages take the room the box gives them, so the sheet is the same whichever theme it is drawn in.
            Box(Modifier.fillMaxWidth().height(Weave.space.space18 * 5)) {
                WeaveTabPager(pages, "Today", {}, tab = ::tabOf) { page ->
                    Column(Modifier.fillMaxSize().padding(Weave.space.space4), verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                        WeaveListRow("$page: pay the electricity bill", subtitle = "Due on the 18th", onClick = {})
                        WeaveListRow("$page: call the plumber", subtitle = "98765 43210", onClick = {})
                    }
                }
            }
            Box(Modifier.fillMaxWidth().height(Weave.space.space18 * 2)) {
                WeaveTabPager(pages, "This week", {}, tab = ::tabOf, scrollable = true) { page ->
                    WeaveText(page, Modifier.padding(Weave.space.space4), style = Weave.type.title)
                }
            }
        }
    }

    @Test
    fun everyStateIsAccessible() {
        var selected by mutableStateOf("Today")
        compose.setWeaveContent {
            Box(Modifier.fillMaxSize()) {
                WeaveTabPager(pages, selected, { selected = it }, tab = ::tabOf) { page ->
                    Column(Modifier.fillMaxSize().padding(Weave.space.space4)) { WeaveText(page, style = Weave.type.title) }
                }
            }
        }
        compose.assertWeaveA11y()
    }

    /** Half a page across, the underline is half over each tab: the finger leads and the mark follows it. */
    @Test
    fun theMarkFollowsTheFingerHalfWayThroughAPage() {
        compose.setWeaveContent(reduceMotion = true) {
            PagePager(pages, "Today", {}, Modifier.testTag("pager"))
        }
        val rest = mark()
        val cell = rest.width.value
        compose.onNodeWithTag("pager").performTouchInput {
            down(center)
            advanceEventTime(100)
            moveBy(Offset(-visibleSize.width / 2f, 0f))
        }
        repeat(3) { compose.mainClock.advanceTimeByFrame() }
        val mid = mark()
        val travelled = (mid.left.value - rest.left.value) / cell
        assertTrue("half a page across, the mark is half way ($travelled)", travelled in 0.35f..0.65f)
        compose.onNodeWithTag("pager").performTouchInput { up() }
        compose.waitForIdle()
    }

    /** A tap three pages away announces only the page it lands on: the pages passed on the way are never chosen. */
    @Test
    fun aTapFarAwayAnnouncesOnlyThePageItLandsOn() {
        var selected by mutableStateOf("Today")
        val calls = mutableListOf<String>()
        compose.setWeaveContent(reduceMotion = true) {
            PagePager(pages, selected, { calls += it; selected = it }, Modifier.testTag("pager"))
        }
        compose.onNodeWithText("Later").performClick()
        compose.waitForIdle()
        assertEquals("one choice, for the page it landed on", listOf("Later"), calls)
        assertEquals("Later", selected)
        assertTrue("and the tabs agree with the pages", underMark("Later"))
    }

    /** A swipe announces its page once, when it settles — never a page it merely passed. */
    @Test
    fun aSwipeAnnouncesOnceWhenThePageSettles() {
        var selected by mutableStateOf("Today")
        val calls = mutableListOf<String>()
        compose.setWeaveContent(reduceMotion = true) {
            PagePager(pages, selected, { calls += it; selected = it }, Modifier.testTag("pager"))
        }
        compose.onNodeWithTag("pager").performTouchInput {
            down(center)
            advanceEventTime(100)
            moveBy(Offset(-visibleSize.width * 0.8f, 0f))
            advanceEventTime(500)
            up()
        }
        compose.waitForIdle()
        assertEquals("one page, once", listOf("Tomorrow"), calls)
        assertEquals("Tomorrow", selected)
    }

    /** A change the caller makes itself is silent: no callback and no tick, because nobody touched a tab. */
    @Test
    fun aChangeTheCallerMakesIsSilent() {
        var selected by mutableStateOf("Today")
        val calls = mutableListOf<String>()
        compose.setWeaveContent(reduceMotion = true) {
            PagePager(pages, selected, { calls += it }, Modifier.testTag("pager"))
        }
        compose.runOnIdle { selected = "This week" }
        compose.waitForIdle()
        assertEquals("the caller's own change was announced", emptyList<String>(), calls)
        assertTrue("the pages followed it", underMark("This week"))
    }

    /** A caller that refuses a change gets its page back: the pager does not stay where the finger left it. */
    @Test
    fun aRefusedChangeReturnsTheOldPage() {
        val calls = mutableListOf<String>()
        compose.setWeaveContent(reduceMotion = true) {
            // The caller is offered the choice and says no: `selected` never moves off Today.
            PagePager(pages, "Today", { calls += it }, Modifier.testTag("pager"))
        }
        val rest = mark()
        compose.onNodeWithText("Tomorrow").performClick()
        compose.waitForIdle()
        // The caller has a moment to answer; its silence is the no.
        compose.mainClock.advanceTimeBy(1_000)
        compose.waitForIdle()
        assertEquals(listOf("Tomorrow"), calls)
        assertTrue("the mark came back to Today (${mark().left} against ${rest.left})", close(mark().left, rest.left))
        assertTrue("and the page is Today again", underMark("Today"))
    }

    /** A page's own state is remembered by its value: it survives being pages away and being reordered. */
    @Test
    fun aPagesStateStaysWithItsValue() {
        var selected by mutableStateOf("Today")
        var order by mutableStateOf(pages)
        compose.setWeaveContent(reduceMotion = true) {
            Box(Modifier.fillMaxSize()) {
                WeaveTabPager(order, selected, { selected = it }, tab = ::tabOf) { page ->
                    CountedPage(page)
                }
            }
        }
        compose.onNodeWithTag("add-Today").performClick()
        compose.onNodeWithTag("count-Today").assertTextEquals("Today count 1")
        // Two pages away, so Today is not composed at all.
        compose.onNodeWithText("This week").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Today").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("count-Today").assertTextEquals("Today count 1")
        // Reordered while it is away: the state is held by the value, not by the place in the list.
        compose.runOnIdle { selected = "Later" }
        compose.waitForIdle()
        compose.runOnIdle { order = listOf("Tomorrow", "This week", "Later", "Today") }
        compose.waitForIdle()
        compose.onNodeWithText("Today").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("count-Today").assertTextEquals("Today count 1")
    }

    /** A tab switched off is still a page anyone can reach: a pager's every page is open by swiping. */
    @Test
    fun aClosedTabIsStillReachable() {
        var selected by mutableStateOf("Open")
        compose.setWeaveContent(reduceMotion = true) {
            Box(Modifier.fillMaxSize()) {
                WeaveTabPager(
                    listOf("Open", "On hold", "Done"),
                    selected,
                    { selected = it },
                    tab = { WeaveTab(it, enabled = it != "On hold") },
                    modifier = Modifier.testTag("pager"),
                ) { WeaveText("$it body") }
            }
        }
        compose.onNodeWithText("On hold").performClick()
        compose.waitForIdle()
        assertEquals("a closed tab still opens its page", "On hold", selected)
        assertTrue("and the pages went there", underMark("On hold"))
    }

    /** The page beside the one on screen is composed for the swipe, but a screen reader cannot reach it. */
    @Test
    fun onlyThePageOnScreenIsReadable() {
        compose.setWeaveContent(reduceMotion = true) {
            PagePager(pages, "Tomorrow", {}, Modifier.testTag("pager"))
        }
        assertTrue("the page on screen is readable", !hiddenFromAReader("Tomorrow body"))
        assertTrue("the page beside it is composed for the swipe, but not read", hiddenFromAReader("Today body"))
        assertTrue("and the one past the neighbour is not composed at all", !composed("Later body"))
    }

    /** A row that scrolls inside a page takes the sideways gesture first; the pages only turn when it is spent. */
    @Test
    fun aRowInsideAPageScrollsBeforeThePagesTurn() {
        var selected by mutableStateOf("Today")
        compose.setWeaveContent(reduceMotion = true) {
            Box(Modifier.fillMaxSize()) {
                WeaveTabPager(pages, selected, { selected = it }, tab = ::tabOf, modifier = Modifier.testTag("pager")) { page ->
                    Column(Modifier.fillMaxSize()) {
                        WeaveText("$page body")
                        // The page beside this one has one too, so each row names its own page.
                        WeaveChipRow(Modifier.testTag("chips-$page")) {
                            repeat(8) { i -> WeaveChip("Filter $i", i == 0, {}) }
                        }
                    }
                }
            }
        }
        val before = scrollOf("chips-Today")
        compose.onNodeWithTag("chips-Today").performTouchInput {
            down(center)
            advanceEventTime(100)
            moveBy(Offset(-visibleSize.width / 2f, 0f))
            advanceEventTime(500)
            up()
        }
        compose.waitForIdle()
        val after = scrollOf("chips-Today")
        assertTrue("the chip row scrolled ($before → $after)", after > before + 20f)
        assertEquals("the pages stayed where they were", "Today", selected)
        assertTrue("with the mark under Today", underMark("Today"))
    }

    /** With reduce motion the underline is over the new tab at once: no glide to wait through. */
    @Test
    fun reduceMotionPutsTheMarkThereAtOnce() {
        var selected by mutableStateOf("Today")
        compose.setWeaveContent(reduceMotion = true) {
            PagePager(pages, selected, { selected = it }, Modifier.testTag("pager"))
        }
        val first = mark().left
        val cell = mark().width
        compose.onNodeWithText("This week").performClick()
        compose.mainClock.advanceTimeByFrame()
        val moved = mark().left
        assertEquals("two tabs along, not a pixel in between", (first + cell * 2).value, moved.value, 1f)
    }

    /** Read from right to left, the first tab is at the right and the mark is over it. */
    @Test
    fun theTabsRunRightToLeft() {
        compose.setWeaveContent(reduceMotion = true) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                PagePager(pages, "Today", {}, Modifier.testTag("pager"))
            }
        }
        val today = compose.onNodeWithText("Today").getBoundsInRoot()
        val later = boundsOfText("Later")
        assertTrue("the first tab is at the right (${today.left}, ${later.left})", today.left > later.left)
        val markCentre = (mark().left + mark().right) / 2
        val todayCentre = (today.left + today.right) / 2
        assertEquals("the mark is over the first tab", todayCentre.value, markCentre.value, 2f)
    }

    /** Each tab says what it is, "Tab", and where it stands in the row: "2 of 4". */
    @Test
    fun aTabReadsItsPlaceInTheRow() {
        compose.setWeaveContent(reduceMotion = true) {
            PagePager(pages, "Today", {}, Modifier.testTag("pager"))
        }
        val config = compose.onNodeWithText("Tomorrow").fetchSemanticsNode().config
        assertEquals("a tab", androidx.compose.ui.semantics.Role.Tab, config.getOrNull(SemanticsProperties.Role))
        assertEquals("second of four", 1, config.getOrNull(SemanticsProperties.CollectionItemInfo)?.columnIndex)
        val row = compose.onNodeWithText("Tomorrow").fetchSemanticsNode().parent!!
        assertEquals("four in the row", 4, row.config.getOrNull(SemanticsProperties.CollectionInfo)?.columnCount)
    }

    /** A tab tapped, a page swiped and a change from outside: one tick per landing, and silence for the caller's own. */
    @Test
    fun ticksOnceForEachPageItLandsOn() {
        val played = mutableListOf<HapticFeedbackType>()
        val recorder = object : HapticFeedback {
            override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
                played += hapticFeedbackType
            }
        }
        var selected by mutableStateOf("Today")
        compose.setContent {
            CompositionLocalProvider(LocalHapticFeedback provides recorder) {
                NorthstarTheme(reduceMotion = true) {
                    Box(Modifier.fillMaxSize()) {
                        WeaveTabPager(pages, selected, { selected = it }, tab = ::tabOf, modifier = Modifier.testTag("pager")) { page ->
                            WeaveText("$page body")
                        }
                    }
                }
            }
        }
        played.clear()
        compose.onNodeWithText("Tomorrow").performClick()
        compose.waitForIdle()
        assertEquals("a tap ticks once", listOf(HapticFeedbackType.SegmentTick), played.toList())
        played.clear()
        compose.onNodeWithTag("pager").performTouchInput {
            down(center)
            advanceEventTime(100)
            moveBy(Offset(-visibleSize.width * 0.8f, 0f))
            advanceEventTime(500)
            up()
        }
        compose.waitForIdle()
        assertEquals("a swipe ticks once", listOf(HapticFeedbackType.SegmentTick), played.toList())
        played.clear()
        compose.runOnIdle { selected = "Later" }
        compose.waitForIdle()
        assertEquals("a change from outside is silent", emptyList<HapticFeedbackType>(), played.toList())
        assertTrue("and the pages followed it", underMark("Later"))
    }

    /** A tap while the pages are still moving lands on the tab touched, and the tabs and pages agree at the end. */
    @Test
    fun aTapWhileThePagesAreMovingLandsOnTheTabTouched() {
        var selected by mutableStateOf("Today")
        val calls = mutableListOf<String>()
        compose.setWeaveContent(reduceMotion = true) {
            PagePager(pages, selected, { calls += it; selected = it }, Modifier.testTag("pager"))
        }
        compose.onNodeWithTag("pager").performTouchInput {
            down(center)
            advanceEventTime(20)
            moveBy(Offset(-visibleSize.width * 0.7f, 0f))
            up()
        }
        compose.onNodeWithText("Later").performClick()
        compose.waitForIdle()
        assertEquals("it ended on the tab touched", "Later", selected)
        assertEquals("and said so last", "Later", calls.last())
        assertTrue("the mark agrees", underMark("Later"))
    }

    /** The caller opens a page and a finger pulls it back on the way: page, tab and [selected] agree again. */
    @Test
    fun aFingerPullingBackACallersChangeIsAnswered() {
        var selected by mutableStateOf("Today")
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent { PagePager(pages, selected, { selected = it }, Modifier.testTag("pager")) }
        compose.mainClock.advanceTimeBy(500)
        selected = "Tomorrow"
        compose.mainClock.advanceTimeBy(96)
        compose.onNodeWithTag("pager").performTouchInput {
            down(center)
            repeat(10) { moveBy(Offset(visibleSize.width * 0.1f, 0f), 16) }
            advanceEventTime(400)
            up()
        }
        compose.mainClock.advanceTimeBy(3_000)
        compose.waitForIdle()
        assertTrue("$selected is open, the mark is elsewhere", underMark(selected))
    }

    /** A finger catching the page while a refused change goes back must not make the pager deaf. */
    @Test
    fun aFingerDuringARefusalDoesNotEndTheListening() {
        val calls = mutableListOf<String>()
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent { PagePager(pages, "Today", { calls += it }, Modifier.testTag("pager")) }
        compose.mainClock.advanceTimeBy(500)
        compose.onNodeWithText("Tomorrow").performClick()
        var frames = 0
        while (calls.isEmpty() && frames++ < 200) compose.mainClock.advanceTimeByFrame()
        val there = mark().left
        while (close(mark().left, there) && frames++ < 400) compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithTag("pager").performTouchInput { down(center); moveBy(Offset(-60f, 0f)); advanceEventTime(200); up() }
        compose.mainClock.advanceTimeBy(3_000)
        calls.clear()
        compose.onNodeWithText("Later").performClick()
        compose.mainClock.advanceTimeBy(3_000)
        assertEquals(listOf("Later"), calls)
    }

    /** A view model answers a little later (a database, another thread): the page waits there instead of jumping back. */
    @Test
    fun aSlowAnswerDoesNotBounceThePage() {
        var selected by mutableStateOf("Today")
        val calls = mutableListOf<String>()
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent { PagePager(pages, selected, { calls += it }, Modifier.testTag("pager")) }
        compose.mainClock.advanceTimeBy(500)
        compose.onNodeWithText("Tomorrow").performClick()
        var frames = 0
        while (calls.isEmpty() && frames++ < 200) compose.mainClock.advanceTimeByFrame()
        val there = mark().left
        repeat(8) {
            compose.mainClock.advanceTimeByFrame()
            assertTrue("it left again after $it frames", close(mark().left, there))
        }
        selected = "Tomorrow"
        repeat(30) {
            compose.mainClock.advanceTimeByFrame()
            assertTrue("it moved after the answer", close(mark().left, there))
        }
    }

    /** A tap is felt when it happens, not when the page has arrived. */
    @Test
    fun aTapTicksAtOnce() {
        val played = mutableListOf<HapticFeedbackType>()
        val recorder = object : HapticFeedback {
            override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
                played += hapticFeedbackType
            }
        }
        var selected by mutableStateOf("Today")
        compose.mainClock.autoAdvance = false
        compose.setContent {
            CompositionLocalProvider(LocalHapticFeedback provides recorder) {
                NorthstarTheme { PagePager(pages, selected, { selected = it }) }
            }
        }
        compose.mainClock.advanceTimeBy(500)
        compose.onNodeWithText("Tomorrow").performClick()
        compose.mainClock.advanceTimeBy(48)
        assertEquals("at once", 1, played.size)
        compose.mainClock.advanceTimeBy(3_000)
        assertEquals("and only once", 1, played.size)
    }

    // A pager alone on the page, with a body per value that is easy to find.
    @Composable
    private fun PagePager(
        values: List<String>,
        selected: String,
        onSelect: (String) -> Unit,
        modifier: Modifier = Modifier,
    ) {
        Box(Modifier.fillMaxSize()) {
            WeaveTabPager(values, selected, onSelect, tab = ::tabOf, modifier = modifier) { page ->
                WeaveText("$page body")
            }
        }
    }

    /** A page with a count it remembers across being pages away. */
    @Composable
    private fun CountedPage(page: String) {
        var count by rememberSaveable { mutableStateOf(0) }
        Column(Modifier.fillMaxSize().padding(Weave.space.space4)) {
            WeaveText("$page count $count", Modifier.testTag("count-$page"))
            WeaveButton("Add", { count++ }, modifier = Modifier.testTag("add-$page"))
        }
    }

    /** How far a scrolling row has been scrolled sideways, in pixels. */
    private fun scrollOf(tag: String): Float =
        compose.onNodeWithTag(tag).fetchSemanticsNode().config
            .getOrNull(SemanticsProperties.HorizontalScrollAxisRange)?.value?.invoke() ?: error("$tag does not scroll")

    private fun mark(): DpRect = compose.onNodeWithTag(SELECTION_MARK_TAG, useUnmergedTree = true).getBoundsInRoot()

    private fun boundsOfText(text: String): DpRect = compose.onNodeWithText(text, useUnmergedTree = true).getBoundsInRoot()

    /** True when the mark is over [label]'s tab: their centres are within a pixel of each other. */
    private fun underMark(label: String): Boolean {
        val m = mark()
        // The whole tab, not its word: a badge beside the word moves it off the middle.
        val cell = compose.onNodeWithText(label).getBoundsInRoot()
        return close((m.left + m.right) / 2, (cell.left + cell.right) / 2, 2f)
    }

    private fun close(a: androidx.compose.ui.unit.Dp, b: androidx.compose.ui.unit.Dp, tolerance: Float = 1f): Boolean =
        kotlin.math.abs((a - b).value) <= tolerance

    /** True when [text] exists at all — on screen or just beside it. */
    private fun composed(text: String): Boolean =
        compose.onAllNodesWithText(text, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()

    /**
     * True when a screen reader would skip [text]: one of its ancestors is marked hidden. The page next to the one on
     * screen is composed for the swipe, so it exists in the tree but must not be read.
     */
    private fun hiddenFromAReader(text: String): Boolean {
        var node: SemanticsNode? = compose.onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode()
        while (node != null) {
            if (node.config.getOrNull(SemanticsProperties.HideFromAccessibility) != null) return true
            node = node.parent
        }
        return false
    }
}