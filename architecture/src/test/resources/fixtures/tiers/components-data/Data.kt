package com.muthukumar.weave.components

/**
 * `components-data` may use `components-extended` (A8) but never a template: the last call is forbidden.
 *
 * @param label the text shown.
 * @param modifier applied to the outer layout.
 */
@WeaveComponent(WeaveCategory.Charts, since = "0.2.0")
@Composable
public fun WeaveDataChart(label: String, modifier: Modifier = Modifier) {
    WeaveExtSlider(label)
    WeaveListScreen(label)
}
