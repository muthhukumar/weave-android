package com.muthukumar.weave.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.height
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** A group's rows grow in and out with motion. */
@RunWith(RobolectricTestRunner::class)
class WeaveGroupTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun animatedItemExpandsInAndCollapsesOut() {
        var on by mutableStateOf(false)
        compose.setContent {
            NorthstarTheme {
                WeaveGroup(Modifier.testTag("group")) {
                    item { WeaveListRow("Reminders") }
                    animatedItem(on, "quiet") { WeaveListRow("Quiet hours") }
                }
            }
        }
        compose.onNodeWithText("Quiet hours").assertDoesNotExist()
        val closed = compose.onNodeWithTag("group").getBoundsInRoot().height
        compose.mainClock.autoAdvance = false
        on = true
        Snapshot.sendApplyNotifications()
        repeat(3) { compose.mainClock.advanceTimeByFrame() }
        // Mid-expand the group is between its closed and open heights: the row grows in, it does not pop.
        val mid = compose.onNodeWithTag("group").getBoundsInRoot().height
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        val open = compose.onNodeWithTag("group").getBoundsInRoot().height
        assertTrue("closed $closed, mid $mid, open $open", mid > closed && mid < open)
        on = false
        compose.waitForIdle()
        compose.onNodeWithText("Quiet hours").assertDoesNotExist()
        assertEquals(closed, compose.onNodeWithTag("group").getBoundsInRoot().height)
    }
}
