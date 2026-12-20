package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveGroupSeparator
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** A row inside [WeaveSwipeActions] still provides its text start, so the group's divider aligns with its text. */
@RunWith(RobolectricTestRunner::class)
class WeaveSwipeActionsDividerTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun aRowInsideSwipeActionsLinesTheDividerAboveItUpWithItsText() {
        var divider = Color.Unspecified
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                divider = Weave.colors.divider
                Box(Modifier.fillMaxWidth().testTag("group")) {
                    WeaveGroup(Modifier.fillMaxWidth(), separator = WeaveGroupSeparator.Divider) {
                        item { WeaveListRow("Top row", Modifier.testTag("row-1"), onClick = {}) }
                        item {
                            WeaveSwipeActions(endActions = listOf(WeaveSwipeAction(Weave.icons.delete, "Delete") {})) {
                                WeaveListRow(
                                    "Swiped row",
                                    Modifier.testTag("row-2"),
                                    leading = { WeaveIcon(Weave.icons.bell, null) },
                                    onClick = {},
                                )
                            }
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
        val group = compose.onNodeWithTag("group").fetchSemanticsNode().boundsInRoot
        val image = compose.onNodeWithTag("group").captureToImage().toPixelMap()
        fun local(tag: String): Rect {
            val b = compose.onNodeWithTag(tag).fetchSemanticsNode().boundsInRoot
            return Rect(b.left - group.left, b.top - group.top, b.right - group.left, b.bottom - group.top)
        }
        val above = local("row-1")
        val below = local("row-2")
        val y = (above.bottom.toInt() until below.top.toInt() + 1).firstOrNull { yy ->
            val c = image[image.width / 2, yy.coerceIn(0, image.height - 1)]
            abs(c.red - divider.red) <= 2.5f / 255f && abs(c.green - divider.green) <= 2.5f / 255f && abs(c.blue - divider.blue) <= 2.5f / 255f
        } ?: error("no divider above the swipe row")
        val title = compose.onNodeWithText("Swiped row", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        val expected = title.left - group.left
        fun close(c: Color) = abs(c.red - divider.red) <= 2.5f / 255f && abs(c.green - divider.green) <= 2.5f / 255f && abs(c.blue - divider.blue) <= 2.5f / 255f
        for (x in 2 until expected.toInt() - 2) assertTrue("divider starts before the swipe row's text at $x", !close(image[x, y]))
        val actual = (0 until image.width).first { close(image[it, y]) }
        assertEquals("divider starts at the swipe row's text start", expected, actual.toFloat(), 2f)
    }
}
