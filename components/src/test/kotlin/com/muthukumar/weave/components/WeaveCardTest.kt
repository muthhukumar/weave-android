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

/** The card, resting and tappable. */
@RunWith(RobolectricTestRunner::class)
class WeaveCardTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun cards() = compose.weaveSnapshot("WeaveCard", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
            WeaveCard { WeaveText("Weekly review", style = Weave.type.title); WeaveText("Sunday", color = Weave.colors.textSecondary) }
            WeaveCard(onClick = {}) { WeaveText("Tappable card") }
        }
    }
}
