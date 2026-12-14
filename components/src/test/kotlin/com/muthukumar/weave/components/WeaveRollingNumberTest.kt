package com.muthukumar.weave.components

import androidx.compose.ui.test.junit4.createComposeRule
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The rolling number in every theme. */
@RunWith(RobolectricTestRunner::class)
class WeaveRollingNumberTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun rollingNumber() = compose.weaveSnapshot("WeaveRollingNumber", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        WeaveRollingNumber("1,204")
    }
}
