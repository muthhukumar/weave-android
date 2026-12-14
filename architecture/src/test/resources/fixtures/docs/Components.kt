package com.muthukumar.weave.catalog.docs

/**
 * A button that saves, with keywords the index searches.
 *
 * @param text the label shown.
 * @param modifier applied to the outer layout.
 */
@WeaveComponent(WeaveCategory.Actions, since = "0.2.0", keywords = ["save", "primary action"])
@Composable
public fun WeaveFancyButton(text: String, modifier: Modifier = Modifier) {
    WeaveText(text, modifier)
}

/**
 * A plain label for tests. Use it nowhere.
 *
 * @param text the label shown.
 * @param modifier applied to the outer layout.
 */
@WeaveComponent(WeaveCategory.Text, since = "0.1.0")
@Composable
public fun WeavePlain(text: String, modifier: Modifier = Modifier) {
    WeaveText(text, modifier)
}
