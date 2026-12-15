package com.muthukumar.weave.templates

/**
 * A list of records, a screen an app fills with data.
 *
 * @param title the screen title.
 * @param modifier applied to the outer layout.
 */
@WeaveTemplate(WeaveTemplateKind.Collection, since = "0.2.0", keywords = ["inbox", "task list"])
@Composable
public fun WeaveListScreen(title: String, modifier: Modifier = Modifier) {
    WeaveText(title, modifier)
}
