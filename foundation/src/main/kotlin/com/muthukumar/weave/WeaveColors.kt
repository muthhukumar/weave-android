package com.muthukumar.weave

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

/**
 * Colour roles. Every theme sets every role in every mode (tokens/<theme>.tokens.json); optional roles
 * are derived when a theme leaves them out. Use roles by meaning, never by look: `danger` for
 * destructive and error, not "the red one".
 */
@Immutable
public data class WeaveColors(
    /** App background. Every screen starts here. */
    val background: Color,
    /** Cards, grouped lists, input wells. */
    val surface: Color,
    /** Sheets, menus, popovers. */
    val surfaceRaised: Color,
    /** Dialogs, command palettes, a dragged item. */
    val surfaceOverlay: Color,
    /** Dimmer behind sheets and dialogs. */
    val scrim: Color,
    /** Hairline between rows. */
    val divider: Color,
    /** Card and input borders. */
    val border: Color,
    /** Control borders that must reach 3:1 (unchecked boxes, switch tracks). */
    val borderStrong: Color,
    /** Primary text and icons. */
    val text: Color,
    /** Metadata, secondary labels. */
    val textSecondary: Color,
    /** Placeholders, timestamps. Still ≥ 4.5:1. */
    val textTertiary: Color,
    /** Disabled labels only. Never for information. */
    val textDisabled: Color,
    /** Interactive state: switch on, progress, checkmarks, the selected item. Also the default [primary]. */
    val accent: Color,
    /** Pressed state of accent fills. */
    val accentPressed: Color,
    /** Tinted ground for selected or highlighted items. */
    val accentSubtle: Color,
    /** Text and icons on accent fills. */
    val onAccent: Color,
    /** Accent used as text or a thin icon on background/surface (≥ 4.5:1). */
    val accentText: Color,
    /** The strongest call to action: primary button, FAB, send. Same as [accent] unless a theme splits them. */
    val primary: Color,
    /** Text and icons on [primary] fills. */
    val onPrimary: Color,
    /** Errors, destructive actions, overdue. Always paired with a word or icon. */
    val danger: Color,
    /** Ground for error banners and the delete swipe track. */
    val dangerSubtle: Color,
    /** Text and icons on danger fills. */
    val onDanger: Color,
    /** Done, verified, money in. */
    val success: Color,
    val successSubtle: Color,
    /** Needs attention soon. */
    val warning: Color,
    val warningSubtle: Color,
    /** Neutral information: offline, syncing, links. */
    val info: Color,
    val infoSubtle: Color,
    /** Keyboard / D-pad focus ring. */
    val focusRing: Color,
    /** Text selection highlight. */
    val selection: Color,
    /** Ground of round icon buttons and similar small controls. Defaults to [surfaceRaised]. */
    val controlGround: Color = surfaceRaised,
    /** Ground behind the selected nav bar destination. Defaults to [accentSubtle]. */
    val navSelected: Color = accentSubtle,
    /** Icon and label of the selected nav bar destination. Defaults to [accentText]. */
    val onNavSelected: Color = accentText,
    /** The app's signature colour: brand mark, the assistant's thinking indicator. Defaults to [accent]. */
    val brand: Color = accent,
    /** Fill of loading placeholders (`WeaveSkeleton`), visible on background and surface. Defaults to 17% text over [surface]. */
    val skeleton: Color = lerp(surface, text, 0.17f),
    /** Ground of sheets; grouped [surface] rows sit on it. Defaults to [background]. */
    val sheetGround: Color = background,
    /** Eight categorical colours for tags, projects and chart series. Index with [paletteColor]. */
    val palette: List<Color>,
) {
    /** Categorical colour for any index (wraps around), e.g. a project's colour. */
    public fun paletteColor(index: Int): Color = palette[Math.floorMod(index, palette.size)]
}
