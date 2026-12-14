package com.muthukumar.weave.components

/**
 * Core calls an opt-in tier's component (extended, data) and a template: all three forbidden.
 *
 * @param label the text shown.
 * @param modifier applied to the outer layout.
 */
@WeaveComponent(WeaveCategory.Display, since = "0.1.0")
@Composable
public fun WeaveCard(label: String, modifier: Modifier = Modifier) {
    WeaveExtSlider(label)
    WeaveDataChart(label)
    WeaveListScreen(label)
}
