package com.muthukumar.weave.components

import androidx.compose.ui.test.junit4.createComposeRule
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The tooltip in every theme. */
@RunWith(RobolectricTestRunner::class)
class WeaveTooltipTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun tooltip() = compose.weaveSnapshot("WeaveTooltip", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        WeaveTooltip("Pin to top") { WeaveIcon(Weave.icons.pin, "Pin") }
    }
}
