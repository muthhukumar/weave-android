package com.muthukumar.weave.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** WeaveVisible: shown for a value, and leaving with the last value still on screen. */
@RunWith(RobolectricTestRunner::class)
class WeaveVisibleTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun shown() = compose.weaveSnapshot("WeaveVisible", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        WeaveVisible("Couldn't save. Check your connection.") { WeaveText(it, color = Weave.colors.danger) }
    }

    @Test
    fun keepsTheLastValueWhileLeaving() {
        var error by mutableStateOf<String?>(null)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = false) { WeaveVisible(error) { WeaveText(it) } }
        }
        compose.mainClock.advanceTimeBy(2_000)
        compose.onNodeWithText("Too short").assertDoesNotExist()

        error = "Too short"
        Snapshot.sendApplyNotifications() // the clock is paused, so deliver the change by hand
        compose.mainClock.advanceTimeBy(2_000)
        compose.onNodeWithText("Too short").assertExists()

        error = null
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeByFrame()
        // Leaving: still showing the last value, not blank.
        compose.onNodeWithText("Too short").assertExists()
        compose.mainClock.advanceTimeBy(2_000)
        compose.onNodeWithText("Too short").assertDoesNotExist()
    }
}
