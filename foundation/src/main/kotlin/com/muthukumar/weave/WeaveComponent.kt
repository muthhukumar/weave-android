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

/**
 * Marks a component parameter whose changes the component animates itself (a tint that cross-fades, an
 * icon or image that swaps with a fade). Lint's "nothing changes instantly" rule accepts an `if`/`when`
 * passed straight to such a parameter, so callers do not wrap it in a second animation.
 *
 * On a content lambda (e.g. `WeaveSheetPages`' `page`) it means the component swaps that content with
 * motion, so an `if`/`when` inside the lambda is animated too.
 */
@Target(AnnotationTarget.VALUE_PARAMETER)
@Retention(AnnotationRetention.BINARY)
@MustBeDocumented
public annotation class WeaveAnimated
