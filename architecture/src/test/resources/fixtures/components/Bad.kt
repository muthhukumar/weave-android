package com.muthukumar.weave.components

@Composable
public fun Thing(label: String, enabled: Boolean = true, modifier: Modifier = Modifier) {
    Box(modifier.padding(12.dp)) {}
    val c = MaterialTheme.colorScheme.primary
}

/** Has everything but a proper modifier. TODO: finish. */
@WeaveComponent(WeaveCategory.Display, since = "0.1.0")
@Composable
public fun WeaveNoModifier(label: String) {}
