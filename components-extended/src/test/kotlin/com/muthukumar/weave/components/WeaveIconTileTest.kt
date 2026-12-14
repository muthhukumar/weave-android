package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.test.junit4.createComposeRule
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Icon tiles, meta chips and the copy button. */
@RunWith(RobolectricTestRunner::class)
class WeaveIconTileTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun tilesChipsAndCopy() = compose.weaveSnapshot("WeaveIconTile", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                WeaveIconTile(Weave.icons.calendar)
                WeaveIconTile(Weave.icons.warning, tint = Weave.colors.warning)
                WeaveMetaChip("Sun", icon = Weave.icons.calendar)
                WeaveMetaChip("Overdue", icon = Weave.icons.warning, color = Weave.colors.danger)
            }
            WeaveCopyButton("npm install")
        }
    }
}
