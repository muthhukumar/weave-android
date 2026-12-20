package com.muthukumar.weave.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.layout.LookaheadScope
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.theme.northstar.NorthstarMode
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Selection-mode dividers follow the text that slides past the checkbox, both into and out of selection mode. */
@RunWith(RobolectricTestRunner::class)
class WeaveSelectionDividerTest {
    @get:Rule val compose = createComposeRule()

    private fun close(a: Color, b: Color): Boolean =
        abs(a.red - b.red) <= 2.5f / 255f && abs(a.green - b.green) <= 2.5f / 255f && abs(a.blue - b.blue) <= 2.5f / 255f

    private fun selectionDividerFollowsText(mode: NorthstarMode) {
        var divider = Color.Unspecified
        var checked by mutableStateOf<Boolean?>(null)
        val titles = listOf("Invoice 204", "Invoice 205", "Invoice 206")
        compose.setContent {
            LookaheadScope {
                NorthstarTheme(mode = mode, reduceMotion = false) {
                    divider = Weave.colors.divider
                    LazyColumn(Modifier.fillMaxWidth().height(240.dp).testTag("list")) {
                        weaveGroup(key = "invoices", items = titles, itemKey = { it }) { title ->
                            WeaveListRow(title, Modifier.testTag("row-$title"), checked = checked, onClick = {})
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
        fun assertDividerFollowsText(label: String): Float {
            val list = compose.onNodeWithTag("list").fetchSemanticsNode().boundsInRoot
            val title = compose.onNodeWithText("Invoice 205", useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
            val above = compose.onNodeWithTag("row-Invoice 204").fetchSemanticsNode().boundsInRoot
            val below = compose.onNodeWithTag("row-Invoice 205").fetchSemanticsNode().boundsInRoot
            val image = compose.onNodeWithTag("list").captureToImage().toPixelMap()
            val y = ((above.bottom - list.top).toInt() until (below.top - list.top + 1).toInt()).firstOrNull { yy ->
                close(divider, image[image.width / 2, yy])
            } ?: error("no divider above Invoice 205 ($label)")
            val start = (0 until image.width).firstOrNull { close(divider, image[it, y]) }
                ?: error("no divider start ($label)")
            val textStart = title.left - list.left
            assertEquals("$label: divider follows the text start", textStart, start.toFloat(), 2f)
            assertTrue("$label: divider runs to the row's end", close(divider, image[image.width - 3, y]))
            return textStart
        }
        val closedStart = assertDividerFollowsText("closed")
        compose.mainClock.autoAdvance = false
        checked = true
        Snapshot.sendApplyNotifications()
        repeat(20) { compose.mainClock.advanceTimeByFrame() }
        val openStart = assertDividerFollowsText("opened")
        assertTrue("the checkbox opens the text's room: $closedStart -> $openStart", openStart > closedStart + 8f)
        checked = null
        Snapshot.sendApplyNotifications()
        repeat(20) { compose.mainClock.advanceTimeByFrame() }
        val clearedStart = assertDividerFollowsText("cleared")
        assertEquals("clearing selection returns the text and its divider", closedStart, clearedStart, 2f)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }

    @Test
    fun selectionDividerFollowsTextInLightMode() = selectionDividerFollowsText(NorthstarMode.GeistLight)

    @Test
    fun selectionDividerFollowsTextInDarkMode() = selectionDividerFollowsText(NorthstarMode.GeistDark)
}
