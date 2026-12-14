package com.muthukumar.weave.components

import androidx.compose.ui.test.junit4.createComposeRule
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** A single-choice list in every theme. */
@RunWith(RobolectricTestRunner::class)
class WeaveRadioListTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun radioList() = compose.weaveSnapshot("WeaveRadioList", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        WeaveRadioList(listOf("Light", "Dark", "System"), "System", {}, { it }, subtitle = { o -> "Follows the device".takeIf { o == "System" } })
    }
}
