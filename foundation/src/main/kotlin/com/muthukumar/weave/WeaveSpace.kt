package com.muthukumar.weave

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Spacing. The 4dp scale (`space1` = 4dp … `space18` = 72dp) is shared by every theme; the semantic
 * values are set per theme. Prefer the semantic value when one fits.
 */
@Immutable
public data class WeaveSpace(
    /** Left/right inset of screen content. */
    val screenGutter: Dp,
    /** Gap between sections of a screen. */
    val sectionGap: Dp,
    /** Gap between stacked rows or cards. */
    val rowGap: Dp,
    /** Inset inside sheets and dialogs. */
    val sheetInset: Dp,
) {
    val space0: Dp get() = 0.dp
    val space05: Dp get() = 2.dp
    val space1: Dp get() = 4.dp
    val space2: Dp get() = 8.dp
    val space3: Dp get() = 12.dp
    val space4: Dp get() = 16.dp
    val space5: Dp get() = 20.dp
    val space6: Dp get() = 24.dp
    val space8: Dp get() = 32.dp
    val space10: Dp get() = 40.dp
    val space14: Dp get() = 56.dp
    val space18: Dp get() = 72.dp

    public companion object {
        /** Every dp value on the scale. Lint allows these literals; anything else needs a token. */
        public val Scale: List<Dp> = listOf(0.dp, 2.dp, 4.dp, 8.dp, 12.dp, 16.dp, 20.dp, 24.dp, 32.dp, 40.dp, 56.dp, 72.dp)
    }
}

/** Sizes. `rowHeight` follows the density the app chose in its theme (comfortable or compact). */
@Immutable
public data class WeaveSize(
    /** Minimum touch target (≥ 48dp, validated). */
    val touchMin: Dp,
    val rowComfortable: Dp,
    val rowCompact: Dp,
    val iconSm: Dp,
    val iconMd: Dp,
    val iconLg: Dp,
    /** Set by the theme from its `compact` parameter. */
    val compact: Boolean = false,
) {
    /** Height of a standard list row at the current density. */
    val rowHeight: Dp get() = if (compact) rowCompact else rowComfortable
}

/** How a theme separates layers. Components read this; apps rarely need it. */
public enum class WeaveElevation { Borders, Shadows, Tonal }

@Immutable
public data class WeaveStyle(
    val elevation: WeaveElevation,
    /** Section headers in capitals (true) or as written (false). */
    val uppercaseHeaders: Boolean = true,
    /** The nav bar shows a label under each icon (true) or icons only (false). */
    val navLabels: Boolean = true,
)
