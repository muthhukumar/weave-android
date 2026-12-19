package com.muthukumar.weave

import androidx.compose.runtime.Immutable

/**
 * The alphas Weave draws with: hover and press layers, a dimmed neighbour, a spinner's track. Read them as
 * `Weave.opacity`; a colour's own alpha is separate (see `Weave.colors` and `contentOn`).
 *
 * Every value is an alpha in 0…1. Use one of these instead of a literal, so a layer reads the same in every
 * component and theme.
 */
@Immutable
public data class WeaveOpacity(
    /** A pointer-hover layer over the content colour, on the ground. */
    val hover: Float = 0.08f,
    /** A focus ground, where a ring is not used; rings themselves use `Weave.stroke.focus`. */
    val focus: Float = 0.12f,
    /** The press wash, in the surface's own outline at its content colour. */
    val pressed: Float = 0.10f,
    /** A dragged item's ink, where it is drawn over other content. */
    val dragged: Float = 0.16f,
    /** A de-emphasised item: a neighbouring carousel page, a disabled-looking extra. */
    val dimmed: Float = 0.40f,
    /** A spinner or progress track, over its own colour. */
    val track: Float = 0.18f,
    /** An icon tile's soft ground, in the icon's tint. */
    val tileGround: Float = 0.14f,
    /** A skeleton's highlight in light mode, mixed from its fill toward the text colour. */
    val skeletonHighlightLight: Float = 0.09f,
    /** A skeleton's highlight in dark mode; a dark fill needs more to show it. */
    val skeletonHighlightDark: Float = 0.16f,
    /** The faintest a "thinking" dot gets as its wave passes. */
    val thinkingMin: Float = 0.40f,
) {
    public companion object {
        /** The one set of alphas: every theme shares them. */
        internal val Default = WeaveOpacity()
    }
}
