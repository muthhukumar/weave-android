package com.muthukumar.weave.templates

/**
 * Templates may use every tier, and nothing may use a template: allowed here.
 *
 * @param label the text shown.
 * @param modifier applied to the outer layout.
 */
@WeaveTemplate(WeaveTemplateKind.Collection, since = "0.2.0")
@Composable
public fun WeaveListScreen(label: String, modifier: Modifier = Modifier) {
    WeaveCard(label)
    WeaveExtSlider(label)
    WeaveDataChart(label)
}
