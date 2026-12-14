package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.ui.test.junit4.createComposeRule
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import java.time.DayOfWeek
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The pickers: slider, stepper, day picker and swatches. */
@RunWith(RobolectricTestRunner::class)
class WeaveSliderTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun pickers() = compose.weaveSnapshot("WeavePickers", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
            WeaveSlider(0.4f, {})
            WeaveStepper(3, {})
            WeaveDayPicker(setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY), {})
            WeaveSwatchPicker(
                listOf(
                    WeaveSwatch("Light", listOf(Weave.colors.background, Weave.colors.accent)),
                    WeaveSwatch("Dark", listOf(Weave.colors.text, Weave.colors.accent)),
                ),
                selected = 0,
                onSelect = {},
            )
        }
    }
}
