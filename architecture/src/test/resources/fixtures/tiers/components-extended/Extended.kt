package com.muthukumar.weave.components

/**
 * `components-extended` calls `components-data` (one way only: data may use extended) and a template: both forbidden.
 *
 * @param label the text shown.
 * @param modifier applied to the outer layout.
 */
@WeaveComponent(WeaveCategory.Inputs, since = "0.1.0")
@Composable
public fun WeaveExtSlider(label: String, modifier: Modifier = Modifier) {
    WeaveDataChart(label)
    WeaveListScreen(label)
}
