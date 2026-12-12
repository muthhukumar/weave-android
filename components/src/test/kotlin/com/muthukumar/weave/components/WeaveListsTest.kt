package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.getBoundsInRoot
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
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Rows, groups, headers, footnotes and cards. */
@RunWith(RobolectricTestRunner::class)
class WeaveListsTest {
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
    fun headerSlots() = compose.weaveSnapshot("WeaveSectionHeader", weaveVariants(TestThemes.all)) {
        Column {
            WeaveSectionHeader("Plain")
            WeaveSectionHeader("Home", leading = { Dot() }, trailing = { WeaveText("12") })
            WeaveGroup { item { WeaveListRow("Water the plants", value = "Today") } }
            WeaveSectionHeader("Filters", trailing = { WeaveText("3") }, actionText = "New", onAction = {})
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

    @Test
    fun cards() = compose.weaveSnapshot("WeaveCard", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
            WeaveCard { WeaveText("Weekly review", style = Weave.type.title); WeaveText("Sunday", color = Weave.colors.textSecondary) }
            WeaveCard(onClick = {}) { WeaveText("Tappable card") }
        }
    }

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
