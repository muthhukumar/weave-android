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
    /** Inset inside a card, tile or any card-like container: the distance from its edge to its content. */
    val cardInset: Dp,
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

/** Sizes: touch targets, rows, icons, avatars, control circles and layout widths. */
@Immutable
public data class WeaveSize(
    /** Minimum touch target (≥ 48dp, validated). */
    val touchMin: Dp,
    /** Comfortable row height (a theme with `compact` rows uses [rowCompact]). */
    val rowComfortable: Dp,
    /** Compact row height. */
    val rowCompact: Dp,
    /** A small inline icon. */
    val iconSm: Dp,
    /** The default icon: buttons, rows, nav bar. */
    val iconMd: Dp,
    /** A leading icon or a hero affordance. */
    val iconLg: Dp,
    /** Set by the theme from its `compact` parameter. */
    val compact: Boolean = false,
    /** A tiny icon inside a chip or a badge. */
    val iconXs: Dp = 12.dp,
    /** An extra-large icon, a hero or an empty state. */
    val iconXl: Dp = 32.dp,
    /** The smallest avatar: a dense comment thread. */
    val avatarXs: Dp = 24.dp,
    /** A small avatar: a row. */
    val avatarSm: Dp = 32.dp,
    /** The default avatar: a row with two lines, a card header. */
    val avatarMd: Dp = 40.dp,
    /** The minimum height of a two-line row. */
    val rowTwoLine: Dp = 64.dp,
    /** A large avatar: a profile header, a card hero. */
    val avatarLg: Dp = 56.dp,
    /** A hero avatar: a profile screen. */
    val avatarXl: Dp = 80.dp,
    /** A small button, chip or small icon-button circle; its touch target stays [touchMin]. */
    val controlSm: Dp = 32.dp,
    /** A medium button or an icon-button circle; its touch target stays [touchMin]. */
    val controlMd: Dp = 44.dp,
    /** A large button. The FAB has its own 56dp height (space14) and is not part of the button scale. */
    val controlLg: Dp = 52.dp,
    /** The width of a navigation rail. */
    val railWidth: Dp = 80.dp,
    /** The width of a list pane beside a detail pane. */
    val listPaneWidth: Dp = 360.dp,
    /** The widest reading column of ordinary content (see `Modifier.weaveContentWidth`). */
    val contentMaxWidth: Dp = 640.dp,
    /** The widest column of long-form reading (documents, articles). */
    val readingMaxWidth: Dp = 720.dp,
    /** The widest dialog. */
    val dialogMaxWidth: Dp = 432.dp,
    /** The widest a state's supporting text runs; the layout keeps it a readable column. */
    val stateTextMaxWidth: Dp = 280.dp,
    /** The widest snackbar. */
    val snackbarMaxWidth: Dp = 504.dp,
    /** The widest bottom sheet on a wide window. */
    val sheetMaxWidth: Dp = 640.dp,
    /** The widest drawer; a [WeaveMetrics.drawerWidth] share of the window is capped by it. */
    val drawerMaxWidth: Dp = 360.dp,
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
