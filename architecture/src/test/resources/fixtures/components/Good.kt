package com.muthukumar.weave.components

/**
 * A labelled thing. Use it to show a short label.
 *
 * @param label the text shown.
 */
@WeaveComponent(WeaveCategory.Display, since = "0.1.0")
@Composable
public fun WeaveThing(label: String, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Box(modifier.padding(Weave.space.space2).size(0.dp)) {}
}

@Preview
@Composable
private fun WeaveThingPreview() {
    WeaveThing("x")
}

/** A state holder for WeaveThing: returns a value, so it is not a component and needs no component shape. */
@Composable
public fun rememberThingState(): ThingState = ThingState()
