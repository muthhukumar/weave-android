package com.muthukumar.weave.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import androidx.compose.ui.unit.LayoutDirection
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveGroupSeparator
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * A lazy group is a group: the same picture, the same corners that move when the ends change. A lazy section pins its
 * header, closes its rows, and composes only what is on screen.
 */
@RunWith(RobolectricTestRunner::class)
class WeaveLazyGroupTest {
    @get:Rule val compose = createComposeRule()


    /** Pixels where [other] differs from this image; the two must be the same size. */
    private fun PixelMap.changesFrom(other: PixelMap): Int {
        assertEquals("picture sizes", width to height, other.width to other.height)
        var changes = 0
        for (x in 0 until width) for (y in 0 until height) if (this[x, y] != other[x, y]) changes++
        return changes
    }

    /** Pixels of one dp (the test window is mdpi, and this is read from the node rather than assumed). */
    private val density: Float get() = compose.onNodeWithTag("list").fetchSemanticsNode().layoutInfo.density.density

    /** The pixels of the whole list, and where a node sits inside them. */
    private fun imageOf(tag: String): PixelMap = compose.onNodeWithTag(tag).captureToImage().toPixelMap()

    /** Where [tag] starts inside the list's picture, in pixels. */
    private fun originIn(tag: String, list: String = "list"): Pair<Int, Int> {
        val box = compose.onNodeWithTag(tag).getBoundsInRoot()
        val root = compose.onNodeWithTag(list).getBoundsInRoot()
        return ((box.left - root.left).value * density).toInt() to ((box.top - root.top).value * density).toInt()
    }

    /** Where [tag] ends inside the list's picture, in pixels. */
    private fun endIn(tag: String, list: String = "list"): Int {
        val box = compose.onNodeWithTag(tag).getBoundsInRoot()
        val root = compose.onNodeWithTag(list).getBoundsInRoot()
        return ((box.bottom - root.top).value * density).toInt()
    }

    /** The page's ground, read from the theme in composition (the list fills the width, so no pixel of it is bare). */
    private var pageGround: Color = Color.Unspecified

    private fun ground(): Color = pageGround

    /** Pixels in a [size] box at the bottom-start (or top-start) corner of [tag] that show [colour]. */
    private fun cornerPixels(tag: String, colour: Color, atTop: Boolean = false, size: Int = 16): Int {
        val image = imageOf("list")
        val (left, top) = originIn(tag)
        var painted = 0
        for (x in left until left + size) {
            for (y in if (atTop) top until top + size else endIn(tag) - size until endIn(tag)) {
                if (image[x, y] == colour) painted++
            }
        }
        return painted
    }

    /** One pixel inside [tag], [down] dp from its top and [across] dp from its start. */
    private fun pixelIn(tag: String, down: Dp, across: Dp = 40.dp): Color {
        val (left, top) = originIn(tag)
        return imageOf("list")[(left + (across.value * density).toInt()), (top + (down.value * density).toInt())]
    }



    @Test
    fun aLazyGroupLooksExactlyLikeAGroup() {
        val rows = listOf("Account", "Appearance", "Sign out")
        var theme by mutableStateOf(TestThemes.all.first())
        var mode by mutableStateOf(TestThemes.all.first().defaultLight)
        var separator by mutableStateOf(WeaveGroupSeparator.Gap)
        var count by mutableStateOf(1)
        compose.setContent {
            WeaveTheme(theme, mode = mode, animateColors = false, reduceMotion = true) {
                pageGround = Weave.colors.background
                Column {
                    // The same rows on the same room: two pictures to compare pixel for pixel.
                    Box(Modifier.testTag("eager").fillMaxWidth().height(216.dp).background(Weave.colors.background)) {
                        WeaveGroup(separator = separator, dividerInset = Weave.space.space4) {
                            rows.take(count).forEach { row -> item { WeaveListRow(row, value = "3", onClick = {}) } }
                        }
                    }
                    Box(Modifier.testTag("lazy").fillMaxWidth().height(216.dp).background(Weave.colors.background)) {
                        // Read outside the list: a LazyListScope is not a composition.
                        val inset = Weave.space.space4
                        LazyColumn {
                            weaveGroup(key = "group", items = rows.take(count), itemKey = { it }, separator = separator, dividerInset = inset) { row ->
                                WeaveListRow(row, value = "3", onClick = {})
                            }
                        }
                    }
                }
            }
        }
        for (t in TestThemes.all) for (m in t.modes) for (sep in WeaveGroupSeparator.entries) for (n in 1..3) {
            theme = t
            mode = m
            separator = sep
            count = n
            compose.waitForIdle()
            val eager = imageOf("eager")
            val lazy = imageOf("lazy")
            val changes = lazy.changesFrom(eager)
            val where = buildList {
                for (x in 0 until eager.width) for (y in 0 until eager.height) if (eager[x, y] != lazy[x, y]) {
                    if (size < 8) add("($x,$y) ${eager[x, y]} vs ${lazy[x, y]}")
                }
            }
            assertEquals("${t.name} ${m.key}, $sep, $n row(s): a lazy group must be the same picture, $where", 0, changes)
        }
    }

    @Test
    fun lazyGroupDividersFollowLeadingIconsLikeAGroupAndSurviveRecomposition() {
        val rows = listOf("Account", "Appearance", "Sign out")
        var tick by mutableStateOf(0)
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                pageGround = Weave.colors.background
                Column {
                    Box(Modifier.testTag("eager").fillMaxWidth().height(216.dp).background(if (tick >= 0) Weave.colors.background else Color.Unspecified)) {
                        WeaveGroup(separator = WeaveGroupSeparator.Divider) {
                            rows.forEach { row ->
                                item { WeaveListRow(row, leading = { WeaveIcon(Weave.icons.bell, null) }, value = "3", onClick = {}) }
                            }
                        }
                    }
                    Box(Modifier.testTag("lazy").fillMaxWidth().height(216.dp).background(Weave.colors.background)) {
                        LazyColumn {
                            weaveGroup(key = "group", items = rows, itemKey = { it }, separator = WeaveGroupSeparator.Divider) { row ->
                                WeaveListRow(row, leading = { WeaveIcon(Weave.icons.bell, null) }, value = "3", onClick = {})
                            }
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
        assertEquals("leading icons align the lazy group's dividers with the group", 0, imageOf("lazy").changesFrom(imageOf("eager")))
        // A parent recomposition hands the lazy group a fresh divider state; rows re-report their cached text start.
        tick = 1
        compose.waitForIdle()
        assertEquals("the lazy group still matches the group after recomposition", 0, imageOf("lazy").changesFrom(imageOf("eager")))
    }

    @Test
    fun lazyGroups() = compose.weaveSnapshot("WeaveLazyGroup", weaveVariants(TestThemes.all)) {
        Column {
            val gapRows = listOf("Account", "Appearance", "Sign out")
            val dividerRows = listOf("Notifications", "Quiet hours")
            // Tall enough for the three rows and the two that follow at 200% text, so nothing is cut at the edge.
            LazyColumn(Modifier.fillMaxWidth().height(576.dp)) {
                weaveSection(key = "settings", title = "Settings", count = 3) {
                    weaveGroup(key = "gap", items = gapRows, itemKey = { it }) { row ->
                        WeaveListRow(row, value = "On", onClick = {})
                    }
                }
                // Between two groups, as a Column's spacing would: a group adds nothing above or below itself.
                item(key = "space") { Spacer(Modifier.height(Weave.space.space4)) }
                weaveGroup(key = "divider", items = dividerRows, itemKey = { it }, separator = WeaveGroupSeparator.Divider) { row ->
                    WeaveListRow(row, chevron = true, onClick = {})
                }
            }
        }
    }

    @Test
    fun aLazyGroupReadsRightToLeftLikeAGroup() {
        val rows = listOf("Account", "Appearance", "Sign out")
        var separator by mutableStateOf(WeaveGroupSeparator.Gap)
        compose.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                NorthstarTheme {
                    pageGround = Weave.colors.background
                pageGround = Weave.colors.background
                    Column {
                        Box(Modifier.testTag("eager").fillMaxWidth().height(216.dp).background(Weave.colors.background)) {
                            WeaveGroup(separator = separator, dividerInset = Weave.space.space4) {
                                rows.forEach { row -> item { WeaveListRow(row, value = "3", onClick = {}) } }
                            }
                        }
                        Box(Modifier.testTag("lazy").fillMaxWidth().height(216.dp).background(Weave.colors.background)) {
                            val inset = Weave.space.space4
                            LazyColumn {
                                weaveGroup(key = "group", items = rows, itemKey = { it }, separator = separator, dividerInset = inset) { row ->
                                    WeaveListRow(row, value = "3", onClick = {})
                                }
                            }
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
        for (sep in WeaveGroupSeparator.entries) {
            separator = sep
            compose.waitForIdle()
            assertEquals(
                "$sep, right to left: the lazy group must be the same picture as the group",
                0,
                imageOf("lazy").changesFrom(imageOf("eager")),
            )
        }
        val title = compose.onAllNodesWithText("Account", useUnmergedTree = true)[0].getBoundsInRoot()
        assertTrue("a right-to-left row starts on the right", title.left.value > 150f)
    }



    @Test
    fun theLastRowRoundsOverFramesWhenTheRowBelowItLeaves() {
        var rows by mutableStateOf(listOf("A", "B"))
        compose.setContent {
            NorthstarTheme {
                pageGround = Weave.colors.background
                Box(Modifier.fillMaxWidth().background(Weave.colors.background)) {
                    LazyColumn(Modifier.testTag("list").fillMaxWidth().height(288.dp)) {
                        weaveGroup(key = "group", items = rows, itemKey = { it }) { row ->
                            WeaveListRow(row, Modifier.testTag("row$row"), value = "3", onClick = {})
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
        val ground = ground()
        assertEquals("a first row is square at its bottom", 0, cornerPixels("rowA", ground))
        compose.mainClock.autoAdvance = false
        rows = listOf("A")
        Snapshot.sendApplyNotifications()
        val seen = mutableListOf<Int>()
        repeat(24) {
            compose.mainClock.advanceTimeByFrame()
            seen += cornerPixels("rowA", ground)
        }
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        assertTrue("the corner took ${seen.distinct().size} values rather than a few frames: $seen", seen.distinct().size > 4)
        assertEquals("and ends up round", cornerPixels("rowA", ground), seen.last())
    }

    @Test
    fun theLastRowSquaresOffOverFramesWhenARowArrivesBelowIt() {
        var rows by mutableStateOf(listOf("A"))
        compose.setContent {
            NorthstarTheme {
                pageGround = Weave.colors.background
                Box(Modifier.fillMaxWidth().background(Weave.colors.background)) {
                    LazyColumn(Modifier.testTag("list").fillMaxWidth().height(288.dp)) {
                        weaveGroup(key = "group", items = rows, itemKey = { it }) { row ->
                            WeaveListRow(row, Modifier.testTag("row$row"), value = "3", onClick = {})
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
        val ground = ground()
        assertTrue("a single row is round at its bottom", cornerPixels("rowA", ground) > 20)
        compose.mainClock.autoAdvance = false
        rows = listOf("A", "B")
        Snapshot.sendApplyNotifications()
        val seen = mutableListOf<Int>()
        repeat(24) {
            compose.mainClock.advanceTimeByFrame()
            seen += cornerPixels("rowA", ground)
        }
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        assertTrue("the corner took ${seen.distinct().size} values rather than a few frames: $seen", seen.distinct().size > 4)
        assertEquals("and ends up square", 0, cornerPixels("rowA", ground))
    }

    @Test
    fun theNewFirstRowRoundsOverFramesWhenTheRowAboveItLeaves() {
        var rows by mutableStateOf(listOf("A", "B"))
        compose.setContent {
            NorthstarTheme {
                pageGround = Weave.colors.background
                Box(Modifier.fillMaxWidth().background(Weave.colors.background)) {
                    LazyColumn(Modifier.testTag("list").fillMaxWidth().height(288.dp)) {
                        weaveGroup(key = "group", items = rows, itemKey = { it }) { row ->
                            WeaveListRow(row, Modifier.testTag("row$row"), value = "3", onClick = {})
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
        val ground = ground()
        assertEquals("a second row is square at its top", 0, cornerPixels("rowB", ground, atTop = true))
        compose.mainClock.autoAdvance = false
        rows = listOf("B")
        Snapshot.sendApplyNotifications()
        val seen = mutableListOf<Int>()
        repeat(24) {
            compose.mainClock.advanceTimeByFrame()
            seen += cornerPixels("rowB", ground, atTop = true)
        }
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        assertTrue("the corner took ${seen.distinct().size} values rather than a few frames: $seen", seen.distinct().size > 4)
    }

    @Test
    fun aRowKeepsItsCornersWhileItFadesOut() {
        var rows by mutableStateOf(listOf("A", "B"))
        compose.setContent {
            NorthstarTheme {
                pageGround = Weave.colors.background
                Box(Modifier.fillMaxWidth().background(Weave.colors.background)) {
                    LazyColumn(Modifier.testTag("list").fillMaxWidth().height(288.dp)) {
                        weaveGroup(key = "group", items = rows, itemKey = { it }) { row ->
                            WeaveListRow(row, Modifier.testTag("row$row"), value = "3", onClick = {})
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
        val ground = ground()
        // Where the row that leaves was: after it is gone it is no longer a node, but its picture still is.
        val rowGround = pixelIn("rowB", 8.dp)
        val (leavingLeft, leavingTop) = originIn("rowB")
        val leavingEnd = endIn("rowB")
        assertTrue("a row has a ground of its own", rowGround != ground)
        compose.mainClock.autoAdvance = false
        rows = listOf("A")
        Snapshot.sendApplyNotifications()
        repeat(3) { compose.mainClock.advanceTimeByFrame() }
        val image = imageOf("list")
        val leaving = image[leavingLeft + (40f * density).toInt(), leavingTop + (8f * density).toInt()]
        var corners = 0
        for (x in leavingLeft until leavingLeft + 24) for (y in leavingEnd - 24 until leavingEnd) if (image[x, y] == ground) corners++
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        assertTrue("the removed row keeps its round corner ($corners pixels of ground)", corners > 20)
        assertTrue("the removed row fades rather than being cut: $leaving, not $rowGround and not $ground", leaving != rowGround && leaving != ground)
    }



    @Test
    fun theSameItemInTwoGroupsIsTwoRows() {
        compose.setContent {
            NorthstarTheme {
                pageGround = Weave.colors.background
                LazyColumn(Modifier.fillMaxWidth()) {
                    weaveGroup(key = "first", items = listOf("Shared", "Mine"), itemKey = { it }) { WeaveListRow("$it one", onClick = {}) }
                    weaveGroup(key = "second", items = listOf("Shared", "Yours"), itemKey = { it }) { WeaveListRow("$it two", onClick = {}) }
                }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithText("Shared one").assertExists()
        compose.onNodeWithText("Shared two").assertExists()
    }

    @Test
    fun anItemThatMovesToAnotherGroupIsShownThere() {
        var groupA by mutableStateOf(listOf("Kept", "Moved"))
        var groupB by mutableStateOf(listOf("Other"))
        compose.setContent {
            NorthstarTheme {
                pageGround = Weave.colors.background
                LazyColumn(Modifier.fillMaxWidth()) {
                    weaveGroup(key = "a", items = groupA, itemKey = { it }) { WeaveListRow("$it A", onClick = {}) }
                    weaveGroup(key = "b", items = groupB, itemKey = { it }) { WeaveListRow("$it B", onClick = {}) }
                }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithText("Moved A").assertExists()
        groupA = listOf("Kept")
        groupB = listOf("Moved", "Other")
        compose.waitForIdle()
        compose.onNodeWithText("Moved A").assertDoesNotExist()
        compose.onNodeWithText("Moved B").assertExists()
    }

    @Test
    fun theRowsKeysSurviveProcessDeath() {
        val state = LazyListState()
        val tester = StateRestorationTester(compose)
        tester.setContent {
            NorthstarTheme {
                pageGround = Weave.colors.background
                LazyColumn(state = state, modifier = Modifier.testTag("list").fillMaxWidth().height(360.dp)) {
                    weaveGroup(key = "many", items = (0 until 200).toList(), itemKey = { it }) { index ->
                        WeaveListRow("Row $index", value = "3", onClick = {})
                    }
                }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithTag("list").performScrollToIndex(40)
        compose.waitForIdle()
        compose.onNodeWithText("Row 40").assertExists()
        tester.emulateSavedInstanceStateRestore()
        compose.waitForIdle()
        compose.onNodeWithText("Row 40").assertExists()
        assertEquals("the same row is still the first one", 40, state.firstVisibleItemIndex)
    }



    @Test
    fun aStickyHeaderStaysAtTheTopOfItsSectionAndTheNextOnePushesIt() {
        val state = LazyListState()
        compose.setContent {
            NorthstarTheme {
                pageGround = Weave.colors.background
                LazyColumn(state = state, modifier = Modifier.testTag("list").fillMaxWidth().height(288.dp)) {
                    section("A", 20)
                    section("B", 20)
                }
            }
        }
        compose.waitForIdle()
        val listTop = compose.onNodeWithTag("list").getBoundsInRoot().top
        val resting = compose.onNodeWithText("A").getBoundsInRoot().top - listTop
        compose.onNodeWithTag("list").performScrollToIndex(4)
        compose.waitForIdle()
        assertEquals("A stays at the top while its rows scroll under it", resting, compose.onNodeWithText("A").getBoundsInRoot().top - listTop)
        compose.onNodeWithText("A0").assertDoesNotExist()
        compose.onNodeWithTag("list").performScrollToIndex(22)
        compose.waitForIdle()
        assertEquals("B takes the top", resting, compose.onNodeWithText("B").getBoundsInRoot().top - listTop)
        val pushed = runCatching { compose.onNodeWithText("A").getBoundsInRoot().top - listTop }.getOrNull()
        assertTrue("and pushes A up and off (A is at $pushed of $resting)", pushed == null || pushed < resting - 8.dp)
    }

    @Test
    fun aStickyHeaderCoversTheRowsUnderItCompletely() {
        val state = LazyListState()
        compose.setContent {
            NorthstarTheme {
                pageGround = Weave.colors.background
                Box(Modifier.fillMaxWidth().background(Weave.colors.background)) {
                    LazyColumn(state = state, modifier = Modifier.testTag("list").fillMaxWidth().height(288.dp)) {
                        section("A", 20)
                    }
                }
            }
        }
        compose.waitForIdle()
        val ground = ground()
        compose.onNodeWithTag("list").performScrollToIndex(6)
        compose.waitForIdle()
        // The band the pinned header paints under its own words: no row's ground may be read through it.
        val image = imageOf("list")
        val height = (12.dp.value * density).toInt()
        var rowsUnderIt = 0
        for (x in 0 until image.width) for (y in 0 until height) if (image[x, y] != ground) rowsUnderIt++
        assertEquals("no row shows through the pinned header", 0, rowsUnderIt)
    }

    /** Someone reads the middle of a long section and taps its pinned header: they stay at that header. */
    @Test
    fun aHeaderPinnedOverItsOwnRowsStaysWhenItIsClosed() {
        var closed by mutableStateOf(false)
        val state = LazyListState()
        compose.setContent {
            NorthstarTheme {
                LazyColumn(Modifier.testTag("list").fillMaxWidth().height(288.dp), state) {
                    weaveSection(key = "a", title = "Today", sticky = true, collapsed = closed, onCollapsedChange = { closed = it }, state = state) {
                        weaveGroup(key = "a", items = (0 until 40).toList(), itemKey = { it }) { WeaveListRow("Today $it", onClick = {}) }
                    }
                    weaveSection(key = "b", title = "Next", sticky = true) {
                        weaveGroup(key = "b", items = (0 until 100).toList(), itemKey = { it }) { WeaveListRow("Next $it", onClick = {}) }
                    }
                }
            }
        }
        compose.onNodeWithTag("list").performScrollToIndex(25)
        compose.waitForIdle()
        val top = compose.onNodeWithText("Today").getBoundsInRoot().top
        compose.onNodeWithText("Today").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Today").assertIsDisplayed()
        assertEquals("the header the finger is on stays under it", top, compose.onNodeWithText("Today").getBoundsInRoot().top)
        compose.onNodeWithText("Next 0").assertIsDisplayed()
    }

    @Test
    fun aClosedSectionStaysOnTheScreenWhenItIsClosedAtTheTop() {
        var closed by mutableStateOf(false)
        compose.setContent {
            NorthstarTheme {
                pageGround = Weave.colors.background
                LazyColumn(Modifier.testTag("list").fillMaxWidth().height(288.dp)) {
                    weaveSection(key = "a", title = "Today", sticky = true, collapsed = closed, onCollapsedChange = { closed = it }, count = 20) {
                        weaveGroup(key = "a", items = (0 until 20).toList(), itemKey = { it }) { index ->
                            WeaveListRow("Today $index", onClick = {})
                        }
                    }
                    section("Next", 20)
                }
            }
        }
        compose.waitForIdle()
        val listTop = compose.onNodeWithTag("list").getBoundsInRoot().top
        val resting = compose.onNodeWithText("Today").getBoundsInRoot().top - listTop
        compose.onNodeWithText("Today").performClick()
        compose.waitForIdle()
        assertEquals("the header stays where it was", resting, compose.onNodeWithText("Today").getBoundsInRoot().top - listTop)
        compose.onNodeWithText("Today 0").assertDoesNotExist()
        compose.onNodeWithText("Today").assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Collapsed"))
    }



    @Test
    fun closingASectionTakesItsRowsOutAndSaysSo() {
        var closed by mutableStateOf(false)
        compose.setContent {
            NorthstarTheme {
                pageGround = Weave.colors.background
                LazyColumn(Modifier.testTag("list").fillMaxWidth().height(360.dp)) {
                    weaveSection(key = "a", title = "Today", collapsed = closed, onCollapsedChange = { closed = it }, count = 3) {
                        weaveGroup(key = "a", items = listOf("One", "Two", "Three"), itemKey = { it }) { row ->
                            WeaveListRow(row, onClick = {})
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithText("One").assertExists()
        val header = compose.onNodeWithText("Today")
        header.assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Expanded"))
        header.performClick()
        compose.waitForIdle()
        compose.onNodeWithText("One").assertDoesNotExist()
        compose.onNodeWithText("Two").assertDoesNotExist()
        header.assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, "Collapsed"))
        header.performClick()
        compose.waitForIdle()
        compose.onNodeWithText("One").assertExists()
    }

    @Test
    fun threeQuickTapsEndWhereTheyShould() {
        var closed by mutableStateOf(false)
        var asked = mutableListOf<Boolean>()
        compose.setContent {
            NorthstarTheme {
                pageGround = Weave.colors.background
                LazyColumn(Modifier.fillMaxWidth()) {
                    weaveSection(key = "a", title = "Today", collapsed = closed, onCollapsedChange = { closed = it; asked += it }, count = 3) {
                        weaveGroup(key = "a", items = listOf("One", "Two", "Three"), itemKey = { it }) { row ->
                            WeaveListRow(row, onClick = {})
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        repeat(3) {
            compose.onNodeWithText("Today").performClick()
            compose.mainClock.advanceTimeByFrame()
        }
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        assertEquals("three taps asked for a state three times", listOf(true, false, true), asked)
        assertTrue("three taps from open end closed", closed)
        compose.onNodeWithText("One").assertDoesNotExist()
    }

    @Test
    fun whatIsBelowGlidesUpWhenASectionAboveCloses() {
        var closed by mutableStateOf(false)
        compose.setContent {
            NorthstarTheme {
                pageGround = Weave.colors.background
                LazyColumn(Modifier.testTag("list").fillMaxWidth().height(360.dp)) {
                    weaveSection(key = "a", title = "Above", collapsed = closed, onCollapsedChange = { closed = it }) {
                        // Two rows of the section above, so what is below is on screen on both sides of the change.
                        weaveGroup(key = "a", items = (0 until 2).toList(), itemKey = { it }) { WeaveListRow("Above $it", onClick = {}) }
                    }
                    weaveSection(key = "b", title = "Below") {
                        weaveGroup(key = "b", items = (0 until 20).toList(), itemKey = { it }) { WeaveListRow("Below $it", onClick = {}) }
                    }
                }
            }
        }
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        closed = true
        Snapshot.sendApplyNotifications()
        val seen = mutableListOf<Float>()
        repeat(20) {
            compose.mainClock.advanceTimeByFrame()
            seen += compose.onNodeWithText("Below").getBoundsInRoot().top.value
        }
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        assertTrue("the rows below glided up over ${seen.distinct().size} positions: $seen", seen.distinct().size > 4)
    }

    @Test
    fun theScrollPositionDoesNotJumpWhenASectionAboveCloses() {
        var closed by mutableStateOf(false)
        compose.setContent {
            NorthstarTheme {
                pageGround = Weave.colors.background
                LazyColumn(Modifier.testTag("list").fillMaxWidth().height(360.dp)) {
                    weaveSection(key = "a", title = "Above", collapsed = closed, onCollapsedChange = { closed = it }) {
                        weaveGroup(key = "a", items = (0 until 8).toList(), itemKey = { it }) { WeaveListRow("Above $it", onClick = {}) }
                    }
                    weaveSection(key = "b", title = "Below") {
                        weaveGroup(key = "b", items = (0 until 20).toList(), itemKey = { it }) { WeaveListRow("Below $it", onClick = {}) }
                    }
                }
            }
        }
        compose.waitForIdle()
        compose.onNodeWithTag("list").performScrollToIndex(12)
        compose.waitForIdle()
        val before = compose.onNodeWithText("Below 3").getBoundsInRoot().top
        closed = true
        compose.waitForIdle()
        assertEquals("the row on screen stayed where it was", before, compose.onNodeWithText("Below 3").getBoundsInRoot().top)
    }

    @Test
    fun aClosedSectionComposesNothing() {
        val composed = IntArray(2)
        var closed by mutableStateOf(true)
        compose.setContent {
            NorthstarTheme {
                pageGround = Weave.colors.background
                LazyColumn(Modifier.fillMaxWidth().height(360.dp)) {
                    weaveSection(key = "a", title = "Above", collapsed = closed, onCollapsedChange = { closed = it }) {
                        weaveGroup(key = "a", items = (0 until 40).toList(), itemKey = { it }) { index ->
                            composed[0]++
                            WeaveListRow("Above $index", onClick = {})
                        }
                    }
                    weaveSection(key = "b", title = "Below") {
                        weaveGroup(key = "b", items = (0 until 40).toList(), itemKey = { it }) { index ->
                            composed[1]++
                            WeaveListRow("Below $index", onClick = {})
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
        assertEquals("a closed section composes no row at all", 0, composed[0])
        assertTrue("the open one composes only what is on screen", composed[1] in 1..20)
        closed = false
        compose.waitForIdle()
        assertTrue("opening it composes only what is on screen", composed[0] in 1..20)
    }

    @Test
    fun reduceMotionClosesTheSectionAtOnce() {
        var closed by mutableStateOf(false)
        compose.setWeaveContent(reduceMotion = true) {
            LazyColumn(Modifier.fillMaxWidth().height(360.dp)) {
                weaveSection(key = "a", title = "Today", collapsed = closed, onCollapsedChange = { closed = it }) {
                    weaveGroup(key = "a", items = listOf("One", "Two"), itemKey = { it }) { row -> WeaveListRow(row, onClick = {}) }
                }
            }
        }
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        closed = true
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithText("One").assertDoesNotExist()
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }



    @Test
    fun aLongListComposesOnlyWhatIsOnScreen() {
        var composed = 0
        compose.setContent {
            NorthstarTheme {
                pageGround = Weave.colors.background
                LazyColumn(Modifier.testTag("list").fillMaxWidth().height(360.dp)) {
                    for (section in 0 until 100) {
                        weaveSection(key = "s$section", title = "Section $section", sticky = true, count = 100) {
                            weaveGroup(key = "g$section", items = (0 until 100).toList(), itemKey = { it }) { index ->
                                composed++
                                WeaveListRow("Row $section.$index", onClick = {})
                            }
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
        assertTrue("10,000 rows composed $composed of them", composed < 100)
    }

    @Test
    fun scrollingRecomposesNoRowOnScreen() {
        val composed = IntArray(200)
        compose.setContent {
            NorthstarTheme {
                pageGround = Weave.colors.background
                LazyColumn(Modifier.testTag("list").fillMaxWidth().height(360.dp)) {
                    weaveGroup(key = "many", items = (0 until 200).toList(), itemKey = { it }) { index ->
                        composed[index]++
                        WeaveListRow("Row $index", value = "3", onClick = {})
                    }
                }
            }
        }
        compose.waitForIdle()
        val before = composed.take(7).toList()
        assertEquals("every visible row composed once", List(7) { 1 }, before)
        compose.onNodeWithTag("list").performScrollToIndex(3)
        compose.waitForIdle()
        assertEquals("scrolling composed none of them again", before, composed.take(7).toList())
    }

    @Test
    fun togglingASectionComposesNoRowOfAnyOtherSection() {
        val composed = IntArray(100 * 20)
        var closed by mutableStateOf(false)
        val state = LazyListState(firstVisibleItemIndex = 90 * 21 + 4)
        compose.setContent {
            NorthstarTheme {
                pageGround = Weave.colors.background
                LazyColumn(state = state, modifier = Modifier.testTag("list").fillMaxWidth().height(360.dp)) {
                    for (section in 0 until 100) {
                        weaveSection(
                            key = "s$section",
                            title = "Section $section",
                            collapsed = if (section == 0) closed else null,
                            onCollapsedChange = if (section == 0) ({ open: Boolean -> closed = !open }) else null,
                        ) {
                            weaveGroup(key = "g$section", items = (0 until 20).toList(), itemKey = { it }) { index ->
                                composed[section * 20 + index]++
                                WeaveListRow("Row $section.$index", onClick = {})
                            }
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
        val seen = composed.indices.filter { composed[it] > 0 }.toSet()
        println("PROBE sections composed: " + seen.map { it / 20 }.distinct().sorted())
        assertTrue("no row of the closed section was composed", seen.none { it < 20 })
        closed = true
        compose.waitForIdle()
        val after = composed.indices.filter { composed[it] > 0 }.toSet()
        assertTrue("no row of another section came into being either", after.all { it >= 20 })
        assertEquals("and nothing new was composed at all", seen, after)
    }


    /** A sticky section of [rows] rows whose rows are titled "<name><index>". */
    private fun LazyListScope.section(name: String, rows: Int) {
        weaveSection(key = name, title = name, sticky = true, count = rows) {
            weaveGroup(key = name, items = (0 until rows).toList(), itemKey = { it }) { index ->
                WeaveListRow("$name$index", value = "3", onClick = {})
            }
        }
    }
}
