package com.muthukumar.weave

import androidx.compose.runtime.Immutable

/**
 * Gesture constants and fractions shared by every theme: how far a sheet must be dragged, how a swipe arms,
 * what a carousel dims to. Read them as `Weave.metrics`; they are not colours, spacing or type, so a theme
 * never changes them.
 *
 * Everything here is a fraction of something the component measures (a height, a width, a slot), or a ratio
 * between two sides, unless the name says otherwise.
 */
@Immutable
public data class WeaveMetrics(
    /** The tallest a bottom sheet may grow, as a share of the window height. */
    val sheetMaxHeight: Float = 0.92f,
    /** How far a sheet must be dragged down, as a share of its height, before letting go dismisses it. */
    val sheetDismissDistance: Float = 0.18f,
    /** The drawer's width as a share of the window; capped by `Weave.size.drawerMaxWidth`. */
    val drawerWidth: Float = 0.87f,
    /** How far a row must be swiped, as a share of its width, before the action is armed. */
    val swipeThreshold: Float = 0.35f,
    /** Where a two-stage swipe's second action arms, as a share of the row width. */
    val swipeSecondStage: Float = 0.70f,
    /** How much the revealed swipe icon grows as the action arms: 0.20 = up to a fifth larger. */
    val swipeIconGrowth: Float = 0.20f,
    /** The part of a pull that the content actually follows: 0.5 = half the finger's travel. */
    val pullResistance: Float = 0.5f,
    /** The furthest a pull may stretch the content, as a multiple of the refresh threshold. */
    val pullMaxOvershoot: Float = 1.5f,
    /** How much a carousel's neighbouring pages shrink: 0.08 = down to 92% at full offset. */
    val carouselScale: Float = 0.08f,
    /** The size a PIN dot or code digit starts from as it arrives: 0.6 = 60% of its own. */
    val pinDotStartScale: Float = 0.6f,
    /** How much a dragged reorder row grows: 1.02 = 2% larger while lifted. */
    val reorderLiftScale: Float = 1.02f,
    /** A thumbnail's width divided by its height (4:3). */
    val thumbnailRatio: Float = 4f / 3f,
    /** A media frame's width divided by its height (16:9). */
    val mediaRatio: Float = 16f / 9f,
    /** A bar chart bar's width as a share of its slot. */
    val chartBarWidth: Float = 0.56f,
    /** A bar chart bar's corner radius as a share of its width. */
    val chartBarCorner: Float = 0.25f,
    /** A heatmap cell's gap as a share of the cell. */
    val heatmapGap: Float = 0.14f,
    /** The slider thumb's radius as a share of the slider's height (the thumb is twice this across). */
    val sliderThumbRatio: Float = 0.2f,
    /** The largest system font scale a nav bar label follows before it stops growing. */
    val navLabelMaxScale: Float = 1.3f,
    /** The highest count a badge spells out; above it the badge reads "99+". */
    val badgeMaxCount: Int = 99,
) {
    public companion object {
        /** The one set of metrics: every theme shares them. */
        internal val Default = WeaveMetrics()
    }
}
