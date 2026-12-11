package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveWindowSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * Sheets, dialogs and menus open in their own windows: their behaviour is tested here and each window is
 * screenshotted with weaveWindowSnapshot in every theme and mode.
 */
@RunWith(RobolectricTestRunner::class)
class WeaveOverlaysTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun menuRowsAndPages() = compose.weaveSnapshot("WeaveMenuItem", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        Column {
            WeaveMenuItem("Rename", {}, icon = Weave.icons.edit)
            WeaveMenuItem("Sort by date", {}, icon = Weave.icons.sort, subtitle = "Newest first", selected = true)
            WeaveMenuItem("Delete", {}, icon = Weave.icons.delete, danger = true)
            WeaveSheetPages(listOf("Settings", "Theme")) { WeaveText("Page: $it") }
        }
    }

    @Test
    fun dialogWindow() = compose.weaveWindowSnapshot("WeaveDialog", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        WeaveDialog(true, {}, "Delete project?", text = "Its 12 tasks go too.", confirmText = "Delete", onConfirm = {}, danger = true)
    }

    @Test
    fun sheetWindow() = compose.weaveWindowSnapshot("WeaveSheet", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        WeaveSheet(true, {}, title = "Sort by") {
            WeaveRadioList(listOf("Due date", "Priority", "Title"), "Due date", {}, { it })
            WeaveButton("Apply", {}, fullWidth = true)
        }
    }

    @Test
    fun menuWindow() = compose.weaveWindowSnapshot("WeaveMenu", weaveVariants(TestThemes.all, fontScales = listOf(1f)), window = isPopup()) {
        WeaveMenu(expanded = true, onDismiss = {}) {
            WeaveMenuItem("Rename", {}, icon = Weave.icons.edit)
            WeaveMenuItem("Sort by date", {}, icon = Weave.icons.sort, selected = true)
            WeaveMenuItem("Delete", {}, icon = Weave.icons.delete, danger = true)
        }
    }

    @Test
    fun sheetShowsAndLeavesWithMotion() {
        var visible by mutableStateOf(true)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = false) {
                WeaveSheet(visible, { visible = false }, title = "Sort by") { WeaveText("Due date") }
            }
        }
        compose.mainClock.advanceTimeBy(2_000)
        compose.onNodeWithText("Due date").assertExists()
        compose.onNodeWithText("Sort by").assertExists()
        visible = false
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithText("Due date").assertExists() // still sliding away
        compose.mainClock.advanceTimeBy(2_000)
        compose.onNodeWithText("Due date").assertDoesNotExist()
    }

    @Test
    fun dialogConfirms() {
        var confirmed = false
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveDialog(true, {}, "Delete project?", text = "Its tasks go too.", confirmText = "Delete", onConfirm = { confirmed = true }, danger = true)
            }
        }
        compose.onNodeWithText("Its tasks go too.").assertExists()
        compose.onNodeWithText("Delete").performClick()
        assertTrue(confirmed)
    }

    @Test
    fun menuShowsItsItems() {
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveMenu(expanded = true, onDismiss = {}) { WeaveMenuItem("Rename", {}) }
            }
        }
        compose.onNodeWithText("Rename").assertExists()
    }
}
