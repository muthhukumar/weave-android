package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.junit4.createComposeRule
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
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
    fun cards() = compose.weaveSnapshot("WeaveCard", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
            WeaveCard { WeaveText("Weekly review", style = Weave.type.title); WeaveText("Sunday", color = Weave.colors.textSecondary) }
            WeaveCard(onClick = {}) { WeaveText("Tappable card") }
        }
    }
}
