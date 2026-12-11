package com.muthukumar.weave

/** Where a component sits in docs/components.md and the catalog app. */
public enum class WeaveCategory { Text, Actions, Inputs, Display, Layout, Feedback, Overlays, Navigation }

/**
 * Marks every public Weave component. The architecture tests require it on each public `@Composable` in
 * `components`, and the docs generator reads it.
 *
 * @param category section in the docs and catalog.
 * @param since the Weave version that added the component, e.g. "0.1.0".
 */
@MustBeDocumented
@Target(AnnotationTarget.FUNCTION)
@Retention(AnnotationRetention.BINARY)
public annotation class WeaveComponent(val category: WeaveCategory, val since: String)
