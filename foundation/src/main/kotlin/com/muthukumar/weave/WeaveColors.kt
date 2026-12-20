package com.muthukumar.weave

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance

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
    /** Danger as text or a thin icon on any ground, [dangerSubtle] included (≥ 4.5:1). Mixed from [danger] when the theme leaves it out. */
    val dangerText: Color,
    /** Text and icons on danger fills. */
    val onDanger: Color,
    /** Done, verified, money in. */
    val success: Color,
    /** Ground behind success text: a completed row, a positive delta. */
    val successSubtle: Color,
    /** Success as text or a thin icon on any ground (≥ 4.5:1). */
    val successText: Color,
    /** Needs attention soon. */
    val warning: Color,
    /** Ground behind warning text. */
    val warningSubtle: Color,
    /** Warning as text or a thin icon on any ground (≥ 4.5:1). */
    val warningText: Color,
    /** Neutral information: offline, syncing, links. */
    val info: Color,
    /** Ground behind info text. */
    val infoSubtle: Color,
    /** Info as text or a thin icon on any ground (≥ 4.5:1). */
    val infoText: Color,
    /** Keyboard / D-pad focus ring. */
    val focusRing: Color,
    /** Text selection highlight. */
    val selection: Color,
    /** Ground behind marked text: search matches and hovered, focused or pressed links. Text on it stays ≥ 4.5:1. Derived from [background] and [warning] when the theme leaves it out. */
    val highlight: Color,
    /** Grid lines of a chart or heatmap. Derived from [divider] when the theme leaves it out. */
    val chartGrid: Color,
    /** Axis labels and lines of a chart. Derived from [textTertiary] when the theme leaves it out. */
    val chartAxis: Color,
    /** Inline code text, on [codeInlineGround]. Derived from [accentText] when the theme leaves it out. */
    val codeInline: Color,
    /** Ground of inline code. Derived from [accentSubtle] when the theme leaves it out. */
    val codeInlineGround: Color,
    /** Ground of an added line in a diff. Derived from [successSubtle] when the theme leaves it out. */
    val diffAddedGround: Color,
    /** Ground of a removed line in a diff. Derived from [dangerSubtle] when the theme leaves it out. */
    val diffRemovedGround: Color,
    /** Keywords in code. Derived from [accentText] when the theme leaves it out. */
    val syntaxKeyword: Color,
    /** Strings in code. Derived from [successText] when the theme leaves it out. */
    val syntaxString: Color,
    /** Numbers in code. Derived from [warningText] when the theme leaves it out. */
    val syntaxNumber: Color,
    /** Comments in code. Derived from [textTertiary] when the theme leaves it out. */
    val syntaxComment: Color,
    /** Types and classes in code. Derived from [infoText] when the theme leaves it out. */
    val syntaxType: Color,
    /** Function names in code. Derived from [text] when the theme leaves it out. */
    val syntaxFunction: Color,
    /** A rising value: money in, a metric up. Derived from [successText] when the theme leaves it out. */
    val trendUp: Color,
    /** A falling value: money out, a metric down. Derived from [dangerText] when the theme leaves it out. */
    val trendDown: Color,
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

/**
 * Black or white, whichever contrasts more with [ground]: the ink for text and icons on a solid status fill
 * (`danger`, `success`, `warning`, `info`, a brand mark). A translucent [ground] is measured as if it were
 * opaque, because a solid fill is painted over whatever is behind it.
 *
 * @param ground the fill the ink sits on.
 */
public fun WeaveColors.contentOn(ground: Color): Color =
    if (contrast(Color.White, ground) >= contrast(Color.Black, ground)) Color.White else Color.Black

/** WCAG 2.2 contrast ratio, from each colour's relative luminance ([Color.luminance] ignores alpha). */
private fun contrast(a: Color, b: Color): Double {
    val la = a.luminance()
    val lb = b.luminance()
    return (maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)
}
