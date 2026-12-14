package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The thumbnail card, the content panel and the stat row. */
@RunWith(RobolectricTestRunner::class)
class WeaveThumbnailCardTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun cards() = compose.weaveSnapshot("WeaveThumbnailCard", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
                WeaveThumbnailCard("Plan", Modifier.width(Weave.space.space18 * 2), meta = "2 h ago") { WeaveIcon(Weave.icons.file, null) }
                WeaveCanvas(Modifier.width(Weave.space.space18 * 2)) { WeaveText("Panel", Modifier) }
            }
            WeaveStatRow(listOf(WeaveStat("Done", "12"), WeaveStat("Streak", "5 d", caption = "best 9"), WeaveStat("Focus", "3 h")))
        }
    }
}
