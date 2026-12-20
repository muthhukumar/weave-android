package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveGroupSeparator
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import kotlin.math.abs
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

private typealias GroupTestItem = Pair<Any?, @Composable () -> Unit>

/**
 * A group item may emit several layouts or none: a row with a menu or dialog, two rows, nothing, or content that
 * appears later. Both the eager group and the lazy group stack all of it and keep the topmost text start for the
 * divider above, with or without a divider. Each case is checked by bounds, not only by not crashing.
 */

@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h1400dp-mdpi")
class WeaveGroupItemContentTest {
    @get:Rule val compose = createComposeRule()

    private data class Case(val prefix: String, val lazy: Boolean, val separator: WeaveGroupSeparator)

    private val cases = listOf(
        Case("eager-divider", lazy = false, WeaveGroupSeparator.Divider),
        Case("eager-gap", lazy = false, WeaveGroupSeparator.Gap),
        Case("lazy-divider", lazy = true, WeaveGroupSeparator.Divider),
        Case("lazy-gap", lazy = true, WeaveGroupSeparator.Gap),
    )

    @Composable
    private fun Cases(content: @Composable (prefix: String) -> List<GroupTestItem>) {
        Column(Modifier.fillMaxWidth()) {
            for (case in cases) {
                val items = content(case.prefix)
                Box(Modifier.fillMaxWidth().testTag(case.prefix)) {
                    if (case.lazy) {
                        LazyColumn(Modifier.fillMaxWidth().height(300.dp)) {
                            weaveGroup(
                                key = case.prefix,
                                items = items.indices.toList(),
                                itemKey = { items[it].first ?: it },
                                separator = case.separator,
                            ) { index -> items[index].second() }
                        }
                    } else {
                        WeaveGroup(Modifier.fillMaxWidth(), separator = case.separator) {
                            items.forEachIndexed { index, item -> item(key = item.first ?: index, content = item.second) }
                        }
                    }
                }
            }
        }
    }

    private fun bounds(tag: String): Rect = compose.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot

    private fun titleBounds(text: String): Rect =
        compose.onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot

    private fun close(a: Color, b: Color): Boolean =
        abs(a.red - b.red) <= 2.5f / 255f && abs(a.green - b.green) <= 2.5f / 255f && abs(a.blue - b.blue) <= 2.5f / 255f

    /** The divider pixels between [aboveTag] and [belowTag] in the picture of [groupTag]. */
    private fun divider(groupTag: String, aboveTag: String, belowTag: String, divider: Color): Pair<PixelMap, Int> {
        val image = compose.onNodeWithTag(groupTag).captureToImage().toPixelMap()
        val group = bounds(groupTag)
        val above = bounds(aboveTag)
        val below = bounds(belowTag)
        val top = (above.bottom - group.top).toInt()
        val bottom = (below.top - group.top).toInt() + 1
        val y = (top until bottom).firstOrNull { yy ->
            close(divider, image[image.width / 2, yy.coerceIn(0, image.height - 1)])
        } ?: error("no divider between $aboveTag and $belowTag in $groupTag")
        return image to y
    }

    private fun assertLtrDividerFollows(groupTag: String, aboveTag: String, belowTag: String, belowTitle: String, divider: Color) {
        val group = bounds(groupTag)
        val (image, y) = divider(groupTag, aboveTag, belowTag, divider)
        val expected = titleBounds(belowTitle).left - group.left
        for (x in 2 until (expected.toInt() - 2)) {
            assertFalse("$groupTag divider starts before $belowTitle at $x (expected $expected)", close(divider, image[x, y]))
        }
        val actual = (0 until image.width).firstOrNull { close(divider, image[it, y]) }
            ?: error("no divider pixel in $groupTag")
        assertTrue("$groupTag divider starts at $actual, expected $expected", actual in (expected.toInt() - 2)..(expected.toInt() + 2))
        assertTrue("$groupTag divider stretches to the end edge", close(divider, image[image.width - 3, y]))
    }

    private fun assertStacked(prefix: String, vararg tags: String) {
        for (tag in tags) {
            val b = bounds("$prefix-$tag")
            assertTrue("$prefix-$tag has a visible width: $b", b.width > 1f)
            assertTrue("$prefix-$tag has a visible height: $b", b.height > 1f)
        }
        for (i in 0 until tags.size - 1) {
            val first = bounds("$prefix-${tags[i]}")
            val second = bounds("$prefix-${tags[i + 1]}")
            assertTrue(
                "$prefix: ${tags[i]} ($first) sits above ${tags[i + 1]} ($second) without overlapping",
                first.bottom <= second.top + 1f,
            )
        }
    }

    private fun menuScenario(open: Boolean) {
        var divider = Color.Unspecified
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                divider = Weave.colors.divider
                Cases { prefix ->
                    listOf<GroupTestItem>(
                        null to { WeaveListRow("Above $prefix", Modifier.testTag("$prefix-above"), onClick = {}) },
                        null to {
                            WeaveListRow(
                                "Target $prefix",
                                Modifier.testTag("$prefix-target"),
                                leading = { WeaveIcon(Weave.icons.bell, null) },
                                onClick = {},
                            )
                            WeaveMenu(expanded = open, onDismiss = {}) { WeaveMenuItem("Rename", {}) }
                        },
                        null to { WeaveListRow("Below $prefix", Modifier.testTag("$prefix-below"), onClick = {}) },
                    )
                }
            }
        }
        compose.waitForIdle()
        for (case in cases) {
            assertStacked(case.prefix, "above", "target", "below")
            val group = bounds(case.prefix)
            val targetText = titleBounds("Target ${case.prefix}")
            assertTrue("the leading icon moves the target text past space4", targetText.left - group.left > 24f)
            if (case.separator == WeaveGroupSeparator.Divider) {
                assertLtrDividerFollows(case.prefix, "${case.prefix}-above", "${case.prefix}-target", "Target ${case.prefix}", divider)
                assertLtrDividerFollows(case.prefix, "${case.prefix}-target", "${case.prefix}-below", "Below ${case.prefix}", divider)
            }
        }
    }

    @Test
    fun rowWithClosedMenuKeepsRowAndDivider() = menuScenario(open = false)

    @Test
    fun rowWithOpenMenuKeepsRowAndDivider() = menuScenario(open = true)

    @Test
    fun rowWithClosedDialogKeepsRowAndDivider() {
        var divider = Color.Unspecified
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                divider = Weave.colors.divider
                Cases { prefix ->
                    listOf<GroupTestItem>(
                        null to { WeaveListRow("Above $prefix", Modifier.testTag("$prefix-above"), onClick = {}) },
                        null to {
                            WeaveListRow(
                                "Dialog row $prefix",
                                Modifier.testTag("$prefix-dialog-row"),
                                leading = { Box(Modifier.size(Weave.space.space6)) },
                                onClick = {},
                            )
                            WeaveDialog(visible = false, onDismiss = {}, title = "Closed dialog")
                        },
                        null to { WeaveListRow("Below $prefix", Modifier.testTag("$prefix-below"), onClick = {}) },
                    )
                }
            }
        }
        compose.waitForIdle()
        for (case in cases) {
            assertStacked(case.prefix, "above", "dialog-row", "below")
            if (case.separator == WeaveGroupSeparator.Divider) {
                assertLtrDividerFollows(case.prefix, "${case.prefix}-above", "${case.prefix}-dialog-row", "Dialog row ${case.prefix}", divider)
                assertLtrDividerFollows(case.prefix, "${case.prefix}-dialog-row", "${case.prefix}-below", "Below ${case.prefix}", divider)
            }
        }
    }

    @Test
    fun twoRowsInOneItemStackAndTheTopmostLineStartsTheDivider() {
        var divider = Color.Unspecified
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                divider = Weave.colors.divider
                Cases { prefix ->
                    listOf<GroupTestItem>(
                        null to { WeaveListRow("Above $prefix", Modifier.testTag("$prefix-above"), onClick = {}) },
                        null to {
                            WeaveListRow(
                                "First $prefix",
                                Modifier.testTag("$prefix-first"),
                                leading = { WeaveIcon(Weave.icons.bell, null) },
                                onClick = {},
                            )
                            WeaveListRow("Second $prefix", Modifier.testTag("$prefix-second"), onClick = {})
                        },
                        null to { WeaveListRow("Below $prefix", Modifier.testTag("$prefix-below"), onClick = {}) },
                    )
                }
            }
        }
        compose.waitForIdle()
        for (case in cases) {
            assertStacked(case.prefix, "above", "first", "second", "below")
            val group = bounds(case.prefix)
            val firstLeft = titleBounds("First ${case.prefix}").left - group.left
            val secondLeft = titleBounds("Second ${case.prefix}").left - group.left
            assertTrue("topmost row has a larger text start ($firstLeft) than the second row ($secondLeft)", firstLeft > secondLeft + 8f)
            if (case.separator == WeaveGroupSeparator.Divider) {
                val (image, y) = divider(case.prefix, "${case.prefix}-above", "${case.prefix}-first", divider)
                val actual = (0 until image.width).firstOrNull { close(divider, image[it, y]) }
                    ?: error("no divider above the two-row item in ${case.prefix}")
                assertTrue(
                    "${case.prefix}: divider starts at the topmost row $actual, not the second row $secondLeft",
                    actual in (firstLeft.toInt() - 2)..(firstLeft.toInt() + 2),
                )
                assertLtrDividerFollows(case.prefix, "${case.prefix}-second", "${case.prefix}-below", "Below ${case.prefix}", divider)
            }
        }
    }

    @Test
    fun itemEmittingNothingLeavesTheRowsAroundItVisible() {
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                Cases { prefix ->
                    listOf<GroupTestItem>(
                        null to { WeaveListRow("Above $prefix", Modifier.testTag("$prefix-above"), onClick = {}) },
                        null to { },
                        null to { WeaveListRow("Below $prefix", Modifier.testTag("$prefix-below"), onClick = {}) },
                    )
                }
            }
        }
        compose.waitForIdle()
        for (case in cases) {
            val group = bounds(case.prefix)
            val above = bounds("${case.prefix}-above")
            val below = bounds("${case.prefix}-below")
            assertTrue("${case.prefix}: above row is visible: $above", above.width > 1f && above.height > 1f)
            assertTrue("${case.prefix}: below row is visible: $below", below.width > 1f && below.height > 1f)
            assertTrue("${case.prefix}: below row sits below the above row", below.top >= above.bottom - 1f)
            assertTrue("${case.prefix}: group is visible", group.width > 1f && group.height > 1f)
        }
    }

    @Test
    fun itemStartsEmittingARowLaterAndJoinsTheStackAndDivider() {
        var show by mutableStateOf(false)
        var divider = Color.Unspecified
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                divider = Weave.colors.divider
                Cases { prefix ->
                    listOf<GroupTestItem>(
                        null to { WeaveListRow("Above $prefix", Modifier.testTag("$prefix-above"), onClick = {}) },
                        null to {
                            if (show) {
                                WeaveListRow(
                                    "Later $prefix",
                                    Modifier.testTag("$prefix-later"),
                                    leading = { WeaveIcon(Weave.icons.bell, null) },
                                    onClick = {},
                                )
                            }
                        },
                        null to { WeaveListRow("Below $prefix", Modifier.testTag("$prefix-below"), onClick = {}) },
                    )
                }
            }
        }
        compose.waitForIdle()
        for (case in cases) {
            assertTrue("${case.prefix}: later row is not there yet", bounds("${case.prefix}-above").height > 1f)
            assertTrue(compose.onAllNodesWithTag("${case.prefix}-later").fetchSemanticsNodes().isEmpty())
        }
        compose.runOnIdle { show = true }
        compose.waitForIdle()
        for (case in cases) {
            assertStacked(case.prefix, "above", "later", "below")
            if (case.separator == WeaveGroupSeparator.Divider) {
                assertLtrDividerFollows(case.prefix, "${case.prefix}-above", "${case.prefix}-later", "Later ${case.prefix}", divider)
                assertLtrDividerFollows(case.prefix, "${case.prefix}-later", "${case.prefix}-below", "Below ${case.prefix}", divider)
            }
        }
    }
}
