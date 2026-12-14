package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.height
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Rows in groups: their look, their states and what they say to a screen reader. */
@RunWith(RobolectricTestRunner::class)
class WeaveListRowTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun groupedRows() = compose.weaveSnapshot("WeaveListRow", weaveVariants(TestThemes.all)) {
        Column {
            WeaveSectionHeader("Settings", actionText = "Edit", onAction = {})
            WeaveGroup {
                item { WeaveListRow("Notifications", subtitle = "Daily at 9:00", leading = { WeaveIcon(Weave.icons.clock, null) }, chevron = true, onClick = {}) }
                item { WeaveListRow("Sync", trailing = { WeaveSwitch(true, {}) }) }
                item { WeaveListRow("Plan", value = "Pro", trailing = { WeaveBadge("New", tone = WeaveTone.Accent) }) }
                item { WeaveListRow("Archived", enabled = false) }
            }
            WeaveFootnote("Notifications arrive at most once an hour.")
        }
    }
    @Test
    fun rowStates() = compose.weaveSnapshot("WeaveListRow_states", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        Column {
            WeaveSectionHeader("3 from earlier", color = Weave.colors.danger, actionText = "Review", onAction = {})
            WeaveSectionHeader("Home", leading = { Dot() }, onClick = {})
            WeaveGroup {
                item { WeaveListRow("Add deadline", quiet = true, chevron = true, onClick = {}) }
                item { WeaveListRow("Must", selected = true, onClick = {}) }
                item { WeaveListRow("Should", selected = false, onClick = {}) }
                item { WeaveListRow("Density", control = { WeaveSegmented(listOf("Comfortable", "Compact"), 0, {}) }) }
                item { WeaveListRow("Sync") }
            }
        }
    }
    /** A row that is one choice of several says so to screen readers; an ordinary row doesn't. */
    @Test
    fun aChoiceRowIsARadioButton() {
        var picked = ""
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                Column {
                    WeaveListRow("Must", selected = true, onClick = {})
                    WeaveListRow("Should", selected = false, onClick = { picked = "Should" })
                    WeaveListRow("Plain", onClick = {})
                    WeaveSectionHeader("Home", onClick = { picked = "Home" })
                }
            }
        }
        compose.onNodeWithText("Must").assertIsSelected()
        compose.onNodeWithText("Should").assertIsNotSelected().performClick()
        assertEquals("Should", picked)
        compose.onNodeWithText("Plain").assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Selected))
        compose.onNodeWithText("HOME").performClick()
        assertEquals("Home", picked)
    }
    @Composable
    private fun Dot() = WeaveSurface(Modifier.size(Weave.space.space2), shape = Weave.shapes.pill, ground = Weave.colors.paletteColor(0)) {}
    private fun bounds(tag: String) = compose.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
    private fun textBounds(text: String) = compose.onNodeWithText(text, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
    /** Leading, text and trailing share one centreline, and a row with a switch is as tall as one without. */
    @Test
    fun listRowsShareOneCentrelineAndOneHeight() {
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                Column {
                    WeaveListRow("Plain", Modifier.testTag("plain"))
                    WeaveListRow(
                        "Switch",
                        Modifier.testTag("switch"),
                        leading = { Box(Modifier.testTag("leading").size(Weave.size.iconLg)) },
                        trailing = { WeaveSwitch(true, {}, Modifier.testTag("trailing")) },
                    )
                    WeaveListRow("Control", Modifier.testTag("control"), control = { Box(Modifier.testTag("slot").fillMaxWidth().size(Weave.size.touchMin)) })
                }
            }
        }
        val row = bounds("switch")
        for (part in listOf(bounds("leading"), textBounds("Switch"), bounds("trailing"))) assertEquals(row.center.y, part.center.y, 1f)
        assertEquals(bounds("plain").height, row.height, 0f)
        // Both ends of every row sit on the same inset, the control's line included.
        val inset = textBounds("Plain").left
        assertEquals(inset, bounds("leading").left, 0f)
        assertEquals(row.right - inset, bounds("trailing").right, 0f)
        assertEquals(inset, bounds("slot").left, 0f)
        // The row leaves room under its control: a segmented control never touches the next row.
        assertEquals(12f, bounds("control").bottom - bounds("slot").bottom, 0f)
        // A control under the title does not push the title out of place.
        assertEquals(textBounds("Plain").center.y - bounds("plain").top, textBounds("Control").center.y - bounds("control").top, 1f)
    }
}
