package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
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
}
