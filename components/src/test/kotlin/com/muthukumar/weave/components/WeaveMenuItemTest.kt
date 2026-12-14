package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.click
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.Role
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.weaveKeyboardFocusSnapshot
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Menu rows: a selected row, a subtitle, a danger row, and the pages inside a sheet. */
@RunWith(RobolectricTestRunner::class)
class WeaveMenuItemTest {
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

    /** Every state of a row, at both font scales: shortcut, selected, subtitle, disabled, danger and a long label. */
    @Test
    fun menuItemStates() = compose.weaveSnapshot("WeaveMenuItem_states", weaveVariants(TestThemes.all)) {
        Column {
            WeaveMenuItem("Rename", {}, icon = Weave.icons.edit, shortcut = "Ctrl+R")
            WeaveMenuItem("Sort by date", {}, icon = Weave.icons.sort, selected = true)
            WeaveMenuItem("Move to…", {}, subtitle = "Choose a project")
            WeaveMenuItem("Share", {}, icon = Weave.icons.share, enabled = false)
            WeaveMenuItem("Delete", {}, icon = Weave.icons.delete, danger = true)
            WeaveMenuItem("A label long enough to need a second line and never a third one", {}, shortcut = "Ctrl+Shift+Alt+D")
        }
    }

    /** The keyboard ring on a row, in every theme and mode. */
    @Test
    fun menuItemFocus() = compose.weaveKeyboardFocusSnapshot("WeaveMenuItem_focus", "rename", TestThemes.all) {
        WeaveMenuItem("Rename", {}, Modifier.testTag("rename"), icon = Weave.icons.edit, shortcut = "Ctrl+R")
    }

    /** The selected row is an option: a screen reader says it is selected and what kind of row it is. */
    @Test
    fun theSelectedRowIsAnnouncedAsSelected() {
        compose.setContent { NorthstarTheme(reduceMotion = true) { WeaveMenuItem("Sort by date", {}, selected = true) } }
        compose.onNodeWithText("Sort by date")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.RadioButton))
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.Selected, true))
    }

    /** A disabled row says so, takes no tap, and leaves the menu open. */
    @Test
    fun aDisabledRowTakesNoTap() {
        var acted = 0
        compose.setContent { NorthstarTheme(reduceMotion = true) { WeaveMenuItem("Archive", { acted++ }, enabled = false) } }
        compose.onNodeWithText("Archive").assertIsNotEnabled()
        compose.onNodeWithText("Archive").performTouchInput { click() }
        assertEquals(0, acted)
    }

    /** The shortcut is a hint for a keyboard, not words: a screen reader does not read "Ctrl+D" at all. */
    @Test
    fun theShortcutIsNotReadOut() {
        compose.setContent { NorthstarTheme(reduceMotion = true) { WeaveMenuItem("Rename", {}, shortcut = "Ctrl+D") } }
        val texts = compose.onNodeWithText("Rename").fetchSemanticsNode().config[SemanticsProperties.Text].map { it.text }
        assertFalse(texts.any { it.contains("Ctrl") })
    }

    /** The shortcut gives way rather than squeezing the label under half the row. */
    @Test
    fun aLongShortcutGivesWayToTheLabel() {
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                Box(Modifier.width(200.dp)) { WeaveMenuItem("Short", {}, shortcut = "Ctrl+Shift+Alt+D") }
            }
        }
        val row = compose.onNodeWithText("Short").fetchSemanticsNode().size.width
        val layouts = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
        compose.onNodeWithText("Short", useUnmergedTree = true).fetchSemanticsNode()
            .config[SemanticsActions.GetTextLayoutResult]?.action?.invoke(layouts)
        val labelWidth = layouts.last().layoutInput.constraints.maxWidth
        assertTrue("the label may be " + labelWidth + " of " + row, labelWidth >= row / 2)
    }

    /** A row in a parent with no width limit (a row that scrolls sideways) lays out instead of crashing. */
    @Test
    fun aRowInAnUnboundedParentLaysOut() {
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                Row(Modifier.horizontalScroll(rememberScrollState())) {
                    WeaveMenuItem("Unbounded", {}, icon = Weave.icons.edit, shortcut = "Ctrl+D")
                }
            }
        }
        compose.onNodeWithText("Unbounded").assertExists()
    }

    /** A 60-letter label wraps to two lines at most. */
    @Test
    fun aLongLabelTakesTwoLinesAtMost() {
        val long = "M".repeat(60)
        compose.setContent { NorthstarTheme(reduceMotion = true) { Box(Modifier.width(200.dp)) { WeaveMenuItem(long, {}) } } }
        val layouts = mutableListOf<androidx.compose.ui.text.TextLayoutResult>()
        compose.onNodeWithText(long, useUnmergedTree = true).fetchSemanticsNode()
            .config[SemanticsActions.GetTextLayoutResult]?.action?.invoke(layouts)
        assertTrue("the label took " + layouts.last().lineCount + " lines", layouts.last().lineCount <= 2)
    }
}
