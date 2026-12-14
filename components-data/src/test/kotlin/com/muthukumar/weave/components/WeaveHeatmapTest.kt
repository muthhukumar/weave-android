package com.muthukumar.weave.components

import androidx.compose.ui.test.junit4.createComposeRule
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The heatmap grid. */
@RunWith(RobolectricTestRunner::class)
class WeaveHeatmapTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun heatmap() = compose.weaveSnapshot("WeaveHeatmap", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        WeaveHeatmap(List(14) { (it % 5) / 4f }, columns = 7)
    }
}
