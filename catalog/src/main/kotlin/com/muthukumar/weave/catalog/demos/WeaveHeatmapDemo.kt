package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveHeatmap]. */
@Composable
internal fun WeaveHeatmapDemo() {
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
