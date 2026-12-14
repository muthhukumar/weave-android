package com.muthukumar.weave.components

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.testing.weaveWindowSnapshot
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The full-screen sheet: its window, its X, and the overlays that open over it. */
@RunWith(RobolectricTestRunner::class)
class WeaveFullScreenSheetTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun fullScreenSheetWindow() = compose.weaveWindowSnapshot("WeaveFullScreenSheet", weaveVariants(TestThemes.all)) {
        WeaveFullScreenSheet(true, {}, "New task", "Create", {}) {
            WeaveTextField("Water the plants", {}, label = "Title")
            WeaveTextField("", {}, label = "Notes", singleLine = false, minLines = 3, helper = "Optional")
            WeaveSegmented(listOf("Low", "Normal", "High"), 1, {})
        }
    }
    /** The frame a closing sheet leaves on, measured on the code the primitives were moved from: it may not grow. */
    @Test
    fun aClosingFullScreenSheetLeavesOnTheFrameItAlwaysHas() {
        var visible by mutableStateOf(true)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                WeaveFullScreenSheet(visible, { visible = false }, "New task", null, {}) { WeaveText("Form") }
            }
        }
        compose.mainClock.advanceTimeBy(2_000)
        compose.mainClock.advanceTimeByFrame()
        visible = false
        Snapshot.sendApplyNotifications()
        var frames = 0
        val window: SemanticsMatcher = isDialog()
        while (compose.onAllNodes(window, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() && frames < 500) {
            compose.mainClock.advanceTimeByFrame()
            frames++
        }
        assertEquals(22, frames)
    }

    /** It closes with an X, never with a back arrow, and its action is reported (and greyed out when disabled). */
    @Test
    fun fullScreenSheetClosesWithAnXAndReportsItsAction() {
        var closed = 0
        var created = 0
        var enabled by mutableStateOf(false)
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveFullScreenSheet(true, { closed++ }, "New task", "Create", { created++ }, actionEnabled = enabled) { WeaveText("Form") }
            }
        }
        compose.onNodeWithContentDescription("Back").assertDoesNotExist()
        compose.onNodeWithText("Create").performClick()
        assertEquals(0, created)
        enabled = true
        compose.onNodeWithText("Create").performClick()
        compose.onNodeWithContentDescription("Close").performClick()
        assertEquals(1 to 1, created to closed)
    }
    /** Pickers and menus open over it, in windows of their own, and it stays mounted underneath. */
    @Test
    fun dialogsAndMenusOpenOverAFullScreenSheet() {
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveFullScreenSheet(true, {}, "New task", "Create", {}) {
                    WeaveText("Form")
                    WeaveMenu(expanded = true, onDismiss = {}) { WeaveMenuItem("Home", {}) }
                    WeaveDialog(true, {}, "Discard?")
                }
            }
        }
        for (text in listOf("Form", "Home", "Discard?")) compose.onNodeWithText(text).assertIsDisplayed()
    }
}
