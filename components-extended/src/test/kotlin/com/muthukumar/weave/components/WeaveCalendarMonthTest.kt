package com.muthukumar.weave.components

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.createComposeRule
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import java.time.LocalDate
import java.time.YearMonth
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The month calendar with today fixed, in every theme. */
@RunWith(RobolectricTestRunner::class)
class WeaveCalendarMonthTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun calendar() = compose.weaveSnapshot("WeaveCalendarMonth", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        CompositionLocalProvider(LocalWeaveToday provides LocalDate.of(2026, 12, 9)) {
            WeaveCalendarMonth(YearMonth.of(2026, 12), selected = LocalDate.of(2026, 12, 11), marked = setOf(LocalDate.of(2026, 12, 14)))
        }
    }
}
