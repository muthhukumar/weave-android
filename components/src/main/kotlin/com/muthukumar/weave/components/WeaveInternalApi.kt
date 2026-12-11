package com.muthukumar.weave.components

/**
 * Building blocks that `:components-extended` and `:components-data` share with Core (press, ground,
 * selection colour, rolling digits). Not for apps: they move into foundation's Layer 0 (`WeaveSurface`,
 * `WeaveInteractive`) in PLAN Phase C and this annotation goes away.
 */
@RequiresOptIn(
    message = "Weave-internal building block, shared only with Weave's own component modules.",
    level = RequiresOptIn.Level.ERROR,
)
@Retention(AnnotationRetention.BINARY)
@Target(AnnotationTarget.FUNCTION, AnnotationTarget.PROPERTY, AnnotationTarget.CLASS)
public annotation class WeaveInternalApi
