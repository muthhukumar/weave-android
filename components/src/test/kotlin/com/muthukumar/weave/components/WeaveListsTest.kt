package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Rows, groups, cards, accordions and the other list and layout pieces. */
@RunWith(RobolectricTestRunner::class)
class WeaveListsTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun groupedRows() = compose.weaveSnapshot("WeaveListRow", weaveVariants(TestThemes.all)) {
        Column {
            WeaveSectionHeader("Settings", actionText = "Edit", onAction = {})
            WeaveGroup {
                WeaveListRow("Notifications", subtitle = "Daily at 9:00", leading = { WeaveIconTile(Weave.icons.clock) }, chevron = true, onClick = {})
                WeaveListRow("Sync", trailing = { WeaveSwitch(true, {}) })
                WeaveListRow("Plan", value = "Pro", trailing = { WeaveBadge("New", tone = WeaveTone.Accent) })
                WeaveListRow("Archived", enabled = false)
            }
            WeaveFootnote("Notifications arrive at most once an hour.")
        }
    }

    @Test
    fun cards() = compose.weaveSnapshot("WeaveCard", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
            WeaveCard { WeaveText("Weekly review", style = Weave.type.title); WeaveMetaChip("Sun", icon = Weave.icons.calendar) }
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
                WeaveThumbnailCard("Plan", Modifier.width(Weave.space.space18 * 2), meta = "2 h ago") { WeaveIcon(Weave.icons.file, null) }
                WeaveCanvas(Modifier.width(Weave.space.space18 * 2)) { WeaveText("Panel", Modifier) }
            }
            WeaveStatRow(listOf(WeaveStat("Done", "12"), WeaveStat("Streak", "5 d", caption = "best 9"), WeaveStat("Focus", "3 h")))
        }
    }

    @Test
    fun expandables() = compose.weaveSnapshot("WeaveAccordion", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
            WeaveAccordion("Week 1", expanded = true, onExpandedChange = {}, subtitle = "3 of 6", progress = 0.5f) { WeaveText("Read chapter 1") }
            WeaveAccordion("Week 2", expanded = false, onExpandedChange = {}) { WeaveText("Hidden") }
            WeaveDisclosureRow("Ran 4 commands", expanded = true, onExpandedChange = {}) { WeaveInlineCode("git status") }
        }
    }

    @Test
    fun accordionOpensItsBody() {
        var open by mutableStateOf(false)
        compose.setContent {
            NorthstarTheme(reduceMotion = true) { WeaveAccordion("Week 1", open, { open = it }) { WeaveText("Body") } }
        }
        compose.onNodeWithText("Body").assertDoesNotExist()
        compose.onNodeWithText("Week 1").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("Body").assertExists()
    }
}
