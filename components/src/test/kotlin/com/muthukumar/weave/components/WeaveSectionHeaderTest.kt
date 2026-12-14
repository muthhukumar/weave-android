package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Section headers and their slots. */
@RunWith(RobolectricTestRunner::class)
class WeaveSectionHeaderTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun headerSlots() = compose.weaveSnapshot("WeaveSectionHeader", weaveVariants(TestThemes.all)) {
        Column {
            WeaveSectionHeader("Plain")
            WeaveSectionHeader("Home", leading = { Dot() }, trailing = { WeaveText("12") })
            WeaveGroup { item { WeaveListRow("Water the plants", value = "Today") } }
            WeaveSectionHeader("Filters", trailing = { WeaveText("3") }, actionText = "New", onAction = {})
        }
    }
    @Composable
    private fun Dot() = WeaveSurface(Modifier.size(Weave.space.space2), shape = Weave.shapes.pill, ground = Weave.colors.paletteColor(0)) {}
}
