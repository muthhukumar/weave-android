package com.muthukumar.weave.testing

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import com.muthukumar.weave.WeaveForEach
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** WeaveForEach: new items animate in, removed ones stay until their exit ends, then go. */
@RunWith(RobolectricTestRunner::class)
class WeaveForEachTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun itemsPresentAtFirstCompositionAppearAtFullSizeAtOnce() {
        // A lazy-list item scrolling into view composes its WeaveForEach for the first time: its rows must
        // not expand from nothing, or the list changes length under the user's finger.
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                Column(Modifier.testTag("list")) { WeaveForEach(listOf("a", "b"), key = { it }) { BasicText(it) } }
            }
        }
        compose.mainClock.advanceTimeByFrame()
        val first = compose.onNodeWithTag("list").fetchSemanticsNode().size.height
        compose.mainClock.advanceTimeBy(2_000)
        val settled = compose.onNodeWithTag("list").fetchSemanticsNode().size.height
        assertTrue(settled > 0)
        assertEquals(settled, first)
    }

    @Test
    fun addedItemsAnimateInAndRemovedItemsAnimateOut() {
        var items by mutableStateOf(listOf("a", "b"))
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                Column(Modifier.testTag("list")) { WeaveForEach(items, key = { it }) { BasicText(it) } }
            }
        }
        compose.mainClock.advanceTimeBy(2_000)
        compose.onNodeWithText("a").assertExists()

        items = listOf("a", "b", "c")
        Snapshot.sendApplyNotifications() // the clock is paused, so deliver the change by hand
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeByFrame()
        // Mid-animation: "c" is composed but still entering, so the list has not reached its full height.
        compose.onNodeWithText("c").assertExists()
        val entering = compose.onNodeWithTag("list").fetchSemanticsNode().size.height
        compose.mainClock.advanceTimeBy(2_000)
        assertTrue(compose.onNodeWithTag("list").fetchSemanticsNode().size.height > entering)

        items = listOf("a", "c")
        Snapshot.sendApplyNotifications() // the clock is paused, so deliver the change by hand
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeByFrame()
        // "b" is leaving, not gone yet.
        compose.onNodeWithText("b").assertExists()
        compose.mainClock.advanceTimeBy(2_000)
        compose.onNodeWithText("b").assertDoesNotExist()
        compose.onNodeWithText("c").assertExists()
    }
}
