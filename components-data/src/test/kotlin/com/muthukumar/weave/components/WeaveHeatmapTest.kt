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
        val activity = listOf(
            0f, 0.04f, 0.2f, 0.45f, 0.7f, 0.9f, 1f,
            0.1f, 0f, 0.03f, 0.35f, 0.6f, 0.85f, 0f,
            0.25f, 0.5f, 0.05f, 0f, 0.75f, 1f, 0.4f,
            0f, 0.15f, 0.6f, 0.8f, 0.3f, 0f, 0.55f,
            0.9f, 0.2f, 0f, 0.02f, 0.5f, 0.7f, 0.1f,
            0.35f, 0.65f, 0.95f, 0.45f, 0.15f, 0f, 0.25f,
        )
        WeaveHeatmap(activity, columns = 7)
    }
}
