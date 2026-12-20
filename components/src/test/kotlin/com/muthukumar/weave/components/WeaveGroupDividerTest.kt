package com.muthukumar.weave.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.runtime.snapshots.SnapshotStateMap
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveGroupSeparator
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * Group dividers follow the text start of the row below them through layout alignment lines: plain, leading, mixed,
 * explicit inset, right-to-left, lazy/eager parity, skeleton parity, a row inside swipe actions, and selection mode
 * frame by frame. Two regression tests guard the lazy group's cost.
 */
@RunWith(RobolectricTestRunner::class)
class WeaveGroupDividerTest {
    @get:Rule val compose = createComposeRule()

    private fun bounds(tag: String): Rect = compose.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot

    private fun localBounds(tag: String, group: Rect): Rect {
        val b = bounds(tag)
        return Rect(b.left - group.left, b.top - group.top, b.right - group.left, b.bottom - group.top)
    }

    private fun close(a: Color, b: Color): Boolean =
        abs(a.red - b.red) <= 2.5f / 255f && abs(a.green - b.green) <= 2.5f / 255f && abs(a.blue - b.blue) <= 2.5f / 255f

    private fun titleBounds(text: String): Rect =
        compose.onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot

    /** The divider pixels between [aboveTag] and [belowTag] in the picture of [groupTag]. */
    private fun dividerRow(groupTag: String, aboveTag: String, belowTag: String, divider: Color): Pair<PixelMap, Int> {
        val image = compose.onNodeWithTag(groupTag).captureToImage().toPixelMap()
        val group = bounds(groupTag)
        val top = localBounds(aboveTag, group).bottom.toInt()
        val bottom = localBounds(belowTag, group).top.toInt() + 1
        val y = (top until bottom).firstOrNull { yy ->
            close(divider, image[image.width / 2, yy.coerceIn(0, image.height - 1)])
        } ?: error("no divider between $aboveTag and $belowTag")
        return image to y
    }

    /** Asserts the divider above [belowTag] starts at the left edge of [belowTitle] and runs to the end edge. */
    private fun assertLtrDividerFollows(groupTag: String, aboveTag: String, belowTag: String, belowTitle: String, divider: Color): Float {
        val group = bounds(groupTag)
        val (image, y) = dividerRow(groupTag, aboveTag, belowTag, divider)
        val expected = (titleBounds(belowTitle).left - group.left)
        for (x in 2 until (expected.toInt() - 2)) {
            assertFalse("divider starts before $belowTitle at $x (expected $expected)", close(divider, image[x, y]))
        }
        val actual = (0 until image.width).firstOrNull { close(divider, image[it, y]) }
            ?: error("no divider pixel between $aboveTag and $belowTag")
        assertTrue("divider starts at $actual, expected the text start $expected", actual in (expected.toInt() - 2)..(expected.toInt() + 2))
        assertTrue("divider stretches to the end edge", close(divider, image[image.width - 3, y]))
        return actual.toFloat()
    }

    @Test
    fun dividersFollowTheRowBelowForPlainLeadingAndMixedGroups() {
        var divider = Color.Unspecified
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                divider = Weave.colors.divider
                Column(Modifier.fillMaxWidth()) {
                    Box(Modifier.fillMaxWidth().testTag("plain")) {
                        WeaveGroup(Modifier.fillMaxWidth()) {
                            item { WeaveListRow("Plain one", Modifier.testTag("plain-1"), onClick = {}) }
                            item { WeaveListRow("Plain two", Modifier.testTag("plain-2"), onClick = {}) }
                        }
                    }
                    Box(Modifier.fillMaxWidth().testTag("leading")) {
                        WeaveGroup(Modifier.fillMaxWidth()) {
                            item {
                                WeaveListRow("Icon one", Modifier.testTag("leading-1"), leading = { WeaveIcon(Weave.icons.bell, null) }, onClick = {})
                            }
                            item {
                                WeaveListRow("Icon two", Modifier.testTag("leading-2"), leading = { WeaveIcon(Weave.icons.bell, null) }, onClick = {})
                            }
                        }
                    }
                    Box(Modifier.fillMaxWidth().testTag("mixed")) {
                        WeaveGroup(Modifier.fillMaxWidth()) {
                            item { WeaveListRow("Mix one", Modifier.testTag("mixed-1"), onClick = {}) }
                            item {
                                WeaveListRow("Mix two", Modifier.testTag("mixed-2"), leading = { WeaveIcon(Weave.icons.bell, null) }, onClick = {})
                            }
                            item { WeaveListRow("Mix three", Modifier.testTag("mixed-3"), onClick = {}) }
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
        val density = compose.onNodeWithTag("plain").fetchSemanticsNode().layoutInfo.density.density
        val plain = assertLtrDividerFollows("plain", "plain-1", "plain-2", "Plain two", divider)
        val leading = assertLtrDividerFollows("leading", "leading-1", "leading-2", "Icon two", divider)
        val mixedToLeading = assertLtrDividerFollows("mixed", "mixed-1", "mixed-2", "Mix two", divider)
        val mixedToPlain = assertLtrDividerFollows("mixed", "mixed-2", "mixed-3", "Mix three", divider)
        assertEquals("a plain row keeps the space4 start", 16f * density, plain, 2f)
        val leadingText = (titleBounds("Icon two").left - bounds("leading").left)
        assertTrue("a leading icon moves the text past space4", leadingText > 20f * density)
        assertEquals("a leading row moves its divider under its text", leadingText, leading, 2f)
        assertEquals("the mixed group's divider follows the leading row below it", mixedToLeading, leading, 2f)
        assertEquals("the mixed group's next divider follows the plain row below it", mixedToPlain, plain, 2f)
    }

    @Test
    fun explicitDividerInsetWinsOverTheRowsText() {
        var divider = Color.Unspecified
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                divider = Weave.colors.divider
                Box(Modifier.fillMaxWidth().testTag("group")) {
                    WeaveGroup(Modifier.fillMaxWidth(), dividerInset = Weave.space.space2) {
                        item {
                            WeaveListRow("Explicit one", Modifier.testTag("e-1"), leading = { WeaveIcon(Weave.icons.bell, null) }, onClick = {})
                        }
                        item {
                            WeaveListRow("Explicit two", Modifier.testTag("e-2"), leading = { WeaveIcon(Weave.icons.bell, null) }, onClick = {})
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
        val density = compose.onNodeWithTag("group").fetchSemanticsNode().layoutInfo.density.density
        val (image, y) = dividerRow("group", "e-1", "e-2", divider)
        val expected = 8f * density
        val actual = (0 until image.width).firstOrNull { close(divider, image[it, y]) } ?: error("no divider")
        assertEquals("dividerInset forces the start", expected, actual.toFloat(), 2f)
        assertFalse("the forced inset does not follow the leading text", actual.toFloat() >= titleBounds("Explicit two").left - bounds("group").left - 2f)
    }

    @Test
    fun rightToLeftDividersFollowTheTextsRightEdge() {
        var divider = Color.Unspecified
        compose.setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                NorthstarTheme(reduceMotion = true) {
                    divider = Weave.colors.divider
                    Box(Modifier.fillMaxWidth().testTag("group")) {
                        WeaveGroup(Modifier.fillMaxWidth()) {
                            item {
                                WeaveListRow("Rtl one", Modifier.testTag("rtl-1"), leading = { WeaveIcon(Weave.icons.bell, null) }, onClick = {})
                            }
                            item {
                                WeaveListRow("Rtl two", Modifier.testTag("rtl-2"), leading = { WeaveIcon(Weave.icons.bell, null) }, onClick = {})
                            }
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
        val group = bounds("group")
        val (image, y) = dividerRow("group", "rtl-1", "rtl-2", divider)
        val expectedRight = titleBounds("Rtl two").right - group.left
        for (x in (expectedRight.toInt() + 3) until image.width - 1) {
            assertFalse("right-to-left divider starts past the text's right edge at $x (expected $expectedRight)", close(divider, image[x, y]))
        }
        val actualRight = (image.width - 1 downTo 0).firstOrNull { close(divider, image[it, y]) }
            ?: error("no right-to-left divider pixel")
        assertTrue("divider starts at $actualRight, expected the text's right edge $expectedRight", actualRight in (expectedRight.toInt() - 2)..(expectedRight.toInt() + 2))
        assertTrue("right-to-left divider stretches to the left end", close(divider, image[2, y]))
        assertTrue("the right-to-left text starts on the right", expectedRight > group.width / 2f)
    }

    @Test
    fun lazyGroupAutoDividersMatchAnEagerGroupForMixedRows() {
        val rows = listOf("Account", "Notifications", "Sign out")
        fun leading(row: String) = row == "Notifications"
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                Column(Modifier.fillMaxWidth()) {
                    Box(Modifier.testTag("eager").fillMaxWidth().height(216.dp).background(Weave.colors.background)) {
                        WeaveGroup(Modifier.fillMaxWidth(), separator = WeaveGroupSeparator.Divider) {
                            rows.forEach { row ->
                                item {
                                    WeaveListRow(
                                        row,
                                        leading = if (leading(row)) {
                                            { WeaveIcon(Weave.icons.bell, null) }
                                        } else {
                                            null
                                        },
                                        value = "3",
                                        onClick = {},
                                    )
                                }
                            }
                        }
                    }
                    Box(Modifier.testTag("lazy").fillMaxWidth().height(216.dp).background(Weave.colors.background)) {
                        LazyColumn(Modifier.fillMaxWidth().height(216.dp)) {
                            weaveGroup(key = "group", items = rows, itemKey = { it }, separator = WeaveGroupSeparator.Divider) { row ->
                                WeaveListRow(
                                    row,
                                    leading = if (leading(row)) {
                                        { WeaveIcon(Weave.icons.bell, null) }
                                    } else {
                                        null
                                    },
                                    value = "3",
                                    onClick = {},
                                )
                            }
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
        val eager = compose.onNodeWithTag("eager").captureToImage().toPixelMap()
        val lazy = compose.onNodeWithTag("lazy").captureToImage().toPixelMap()
        assertEquals("same picture size", eager.width to eager.height, lazy.width to lazy.height)
        var changes = 0
        for (x in 0 until eager.width) for (y in 0 until eager.height) if (eager[x, y] != lazy[x, y]) changes++
        assertEquals("a lazy mixed group aligns each divider like the eager group", 0, changes)
    }

    @Test
    fun skeletonRowWithLeadingSlotLinesItsDividerUpWithTheLoadedRow() {
        var divider = Color.Unspecified
        var space4 = 0.dp
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                divider = Weave.colors.divider
                space4 = Weave.space.space4
                Column(Modifier.fillMaxWidth()) {
                    Box(Modifier.fillMaxWidth().testTag("skeleton")) {
                        WeaveGroup(Modifier.fillMaxWidth(), separator = WeaveGroupSeparator.Divider) {
                            item { WeaveSkeletonRow(Modifier.testTag("sk-1"), index = 0, leading = true, twoLine = false) }
                            item { WeaveSkeletonRow(Modifier.testTag("sk-2"), index = 1, leading = true, twoLine = false) }
                        }
                    }
                    Box(Modifier.fillMaxWidth().testTag("loaded")) {
                        WeaveGroup(Modifier.fillMaxWidth(), separator = WeaveGroupSeparator.Divider) {
                            item {
                                WeaveListRow(
                                    "Loaded one",
                                    Modifier.testTag("ld-1"),
                                    leading = { Box(Modifier.size(Weave.space.space10)) },
                                    onClick = {},
                                )
                            }
                            item {
                                WeaveListRow(
                                    "Loaded two",
                                    Modifier.testTag("ld-2"),
                                    leading = { Box(Modifier.size(Weave.space.space10)) },
                                    onClick = {},
                                )
                            }
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
        val skGroup = bounds("skeleton")
        val ldGroup = bounds("loaded")
        val (skImage, skY) = dividerRow("skeleton", "sk-1", "sk-2", divider)
        val (ldImage, ldY) = dividerRow("loaded", "ld-1", "ld-2", divider)
        val skStart = (0 until skImage.width).first { close(divider, skImage[it, skY]) }
        val ldStart = (0 until ldImage.width).first { close(divider, ldImage[it, ldY]) }
        val ldText = titleBounds("Loaded two").left - ldGroup.left
        assertEquals("skeleton divider starts at the loaded divider start", ldStart.toFloat(), skStart.toFloat(), 2f)
        assertEquals("loaded divider starts at its text", ldText, ldStart.toFloat(), 2f)
        val density = compose.onNodeWithTag("skeleton").fetchSemanticsNode().layoutInfo.density.density
        assertTrue("skeleton divider is past the plain space4 start", skStart > (space4.value * density))
        assertTrue("groups have the same width", abs(skGroup.width - ldGroup.width) <= 1f)
    }

    @Test
    fun theDividerFollowsTheTextInTheSameFrameAsSelectionModeOpens() {
        var divider = Color.Unspecified
        var checked by mutableStateOf<Boolean?>(null)
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                divider = Weave.colors.divider
                Box(Modifier.fillMaxWidth().testTag("group")) {
                    WeaveGroup(Modifier.fillMaxWidth(), separator = WeaveGroupSeparator.Divider) {
                        item { WeaveListRow("Row one", Modifier.testTag("row-1"), onClick = {}) }
                        item { WeaveListRow("Row two", Modifier.testTag("row-2"), checked = checked, onClick = {}) }
                    }
                }
            }
        }
        compose.waitForIdle()
        compose.mainClock.autoAdvance = false
        checked = false
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeByFrame()
        val positions = mutableListOf<Float>()
        repeat(20) {
            compose.mainClock.advanceTimeByFrame()
            val group = bounds("group")
            val titleLeft = titleBounds("Row two").left - group.left
            val (image, y) = dividerRow("group", "row-1", "row-2", divider)
            val dividerStart = (0 until image.width).firstOrNull { close(divider, image[it, y]) }?.toFloat()
                ?: error("no divider while selection mode opens")
            assertEquals("divider must follow the text in the same frame", titleLeft, dividerStart, 2f)
            positions += dividerStart
        }
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        assertTrue("the checkbox opened over several frames: ${positions.distinct().size}", positions.distinct().size > 4)
        assertTrue("the divider moved right as the text moved right", positions.last() > positions.first() + 8f)
    }

    @Immutable
    private data class DividerItem(val id: Int, val title: String)

    @Test
    fun scrollingALazyGroupBy300DpWritesNoDividerStateAndRecomposesNoVisibleRow() {
        val counts = IntArray(30)
        val state = LazyListState()
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                LazyColumn(state = state, modifier = Modifier.testTag("list").fillMaxWidth().height(360.dp)) {
                    weaveGroup(
                        key = "many",
                        items = (0 until 30).toList(),
                        itemKey = { it },
                        separator = WeaveGroupSeparator.Divider,
                    ) { index ->
                        counts[index]++
                        WeaveListRow("Row $index", Modifier.testTag("row-$index"), value = "3", onClick = {})
                    }
                }
            }
        }
        compose.waitForIdle()
        val before = counts.copyOf()
        assertTrue("some rows are visible", before.any { it > 0 })
        val density = compose.onNodeWithTag("list").fetchSemanticsNode().layoutInfo.density.density
        val writes = mutableListOf<Any>()
        val handle = Snapshot.registerGlobalWriteObserver { writes += it }
        try {
            repeat(10) {
                compose.runOnIdle { state.dispatchRawDelta(30f * density) }
                compose.waitForIdle()
            }
        } finally {
            handle.dispose()
        }
        val moved = state.firstVisibleItemIndex
        assertTrue("the list scrolled by 300dp (first item now $moved)", moved > 0)
        val dividerStateWrites = writes.count { it is SnapshotStateMap<*, *> }
        assertEquals("scrolling wrote divider state that redraws every divider", 0, dividerStateWrites)
        for (i in before.indices) {
            if (before[i] == 0) continue
            assertEquals("visible row $i was recomposed during a plain scroll", before[i], counts[i])
        }
    }

    @Test
    fun changingOneItemOfALazyGroupDoesNotRecomposeTheOtherRows() {
        val counts = IntArray(20)
        var items by mutableStateOf((0 until 20).map { DividerItem(it, "Row $it") })
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                val rowContent: @Composable LazyItemScope.(DividerItem) -> Unit = remember {
                    { item ->
                        counts[item.id]++
                        WeaveListRow(item.title, onClick = {})
                    }
                }
                LazyColumn(Modifier.testTag("list").fillMaxWidth().height(360.dp)) {
                    weaveGroup(key = "rows", items = items, itemKey = { it.id }, separator = WeaveGroupSeparator.Divider, itemContent = rowContent)
                }
            }
        }
        compose.waitForIdle()
        val visibleBefore = (0 until 20).filter { counts[it] > 0 }
        assertTrue("several rows are visible", visibleBefore.size >= 4)
        val before = counts.copyOf()
        items = items.map { if (it.id == visibleBefore[2]) it.copy(title = "Row ${it.id} edited") else it }
        compose.waitForIdle()
        assertTrue("the changed row recomposed", counts[visibleBefore[2]] > before[visibleBefore[2]])
        for (id in visibleBefore) {
            if (id == visibleBefore[2]) continue
            assertEquals("unchanged visible row $id was recomposed", before[id], counts[id])
        }
    }
}

