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

/** WeaveDivider: full width, inset, and the stronger border colour, between text rows. */
@RunWith(RobolectricTestRunner::class)
class WeaveDividerTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun variants() = compose.weaveSnapshot("WeaveDivider", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
            WeaveText("Full width")
            WeaveDivider()
            WeaveText("Inset")
            WeaveDivider(inset = Weave.space.space8)
            WeaveText("Border colour")
            WeaveDivider(color = Weave.colors.border)
        }
    }
}
