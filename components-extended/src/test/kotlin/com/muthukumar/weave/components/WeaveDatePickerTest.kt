package com.muthukumar.weave.components

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Density
import androidx.compose.ui.test.onNodeWithText
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.testing.weaveWindowSnapshot
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The date picker: its dialog, and the exit it shares with the other pickers. */
@RunWith(RobolectricTestRunner::class)
class WeaveDatePickerTest {
    @get:Rule val compose = createComposeRule()

    /** Every overlay built on a dialog or sheet inherits its closing motion: none disappears in one frame. */
    @Test
    fun pickersAndOptionSheetsPlayTheirExit() {
        var open by mutableStateOf(true)
        var which by mutableStateOf(0)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                WeaveDatePicker(open && which == 0, {}, {}, title = "Overlay 0")
                WeaveTimePicker(open && which == 1, {}, { _, _ -> }, title = "Overlay 1")
                WeaveOptionSheet(open && which == 2, {}, "Overlay 2", listOf("English", "Tamil"), "English", {}, { it })
            }
        }
        for (i in 0..2) {
            which = i
            open = true
            Snapshot.sendApplyNotifications()
            // The window attaches once the main thread is idle; only then does its opening run on the test clock.
            compose.mainClock.advanceTimeByFrame()
            compose.onNodeWithText("Overlay $i").assertExists()
            compose.mainClock.advanceTimeBy(2_000)
            open = false
            Snapshot.sendApplyNotifications()
            val seen = List(40) {
                compose.mainClock.advanceTimeByFrame()
                compose.onAllNodesWithText("Overlay $i").fetchSemanticsNodes().size
            }
            assertTrue("overlay $i left at once: $seen", seen.take(8).all { it == 1 })
            compose.mainClock.advanceTimeBy(2_000)
            compose.onNodeWithText("Overlay $i").assertDoesNotExist()
        }
    }
    @Test
    fun datePickerRealState() = compose.weaveWindowSnapshot("WeaveDatePicker", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        val today = LocalDate.of(2026, 12, 9)
        val picked = LocalDate.of(2026, 12, 11)
        CompositionLocalProvider(LocalWeaveToday provides today) {
            WeaveDatePicker(
                visible = true,
                onDismiss = {},
                onConfirm = {},
                initialMillis = picked.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
                title = "Pick a date",
            )
        }
    }

    @Test
    fun daysStayCircularInTheDialogAt320dpAnd200PercentText() {
        val picked = LocalDate.of(2026, 12, 11)
        val today = LocalDate.of(2026, 12, 9)
        compose.setContent {
            val base = LocalDensity.current
            NorthstarTheme(reduceMotion = true) {
                CompositionLocalProvider(LocalDensity provides Density(base.density, 2f), LocalWeaveToday provides today) {
                    WeaveDatePicker(
                        visible = true,
                        onDismiss = {},
                        onConfirm = {},
                        initialMillis = picked.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli(),
                        title = "Pick a date",
                    )
                }
            }
        }
        compose.waitForIdle()
        val density = compose.onNodeWithTag(calendarDayTag(picked), useUnmergedTree = true).fetchSemanticsNode().layoutInfo.density.density
        for (day in listOf(picked, today)) {
            val bounds = compose.onNodeWithTag(calendarDayTag(day), useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
            assertEquals("day " + day + " is a circle in the dialog", bounds.width, bounds.height, 0.6f)
            assertTrue("day " + day + " stays under 40dp: " + bounds.width, bounds.width <= 40f * density + 0.6f)
        }
    }

    @Test
    fun datePickersOpenInADialog() {
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveDatePicker(visible = true, onDismiss = {}, onConfirm = {})
                WeaveTimePicker(visible = true, onDismiss = {}, onConfirm = { _, _ -> })
            }
        }
        compose.waitForIdle()
        compose.onNodeWithText("Pick a date").assertExists()
        compose.onNodeWithText("Pick a time").assertExists()
    }
}
