package com.muthukumar.weave

import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.text.TextStyle

/** One colour mode of a theme, e.g. Northstar's "geistDark". Generated per theme. */
@Immutable
public data class WeaveMode(val key: String, val isDark: Boolean, val colors: WeaveColors)

/** Everything a theme defines. Generated from tokens/<theme>.tokens.json; apps never build one by hand. */
@Immutable
public data class WeaveThemeDefinition(
    val name: String,
    val displayName: String,
    val modes: List<WeaveMode>,
    val defaultDark: WeaveMode,
    val defaultLight: WeaveMode,
    val type: WeaveType,
    val shapes: WeaveShapes,
    val space: WeaveSpace,
    val size: WeaveSize,
    val motion: WeaveMotionTokens,
    val style: WeaveStyle,
    /** Icon roles; [WeaveIcons.Default] unless the theme's tokens set `"style": {"icons": "custom"}`. */
    val icons: WeaveIcons = WeaveIcons.Default,
)

private fun missing(what: String): Nothing = error(
    "Weave.$what was read outside a Weave theme. Wrap the UI in your app's theme, e.g. " +
        "NorthstarTheme { … } (or WeaveTheme(definition) { … } in tests and previews).",
)

internal val LocalWeaveTheme = staticCompositionLocalOf<WeaveThemeDefinition> { missing("theme") }
internal val LocalWeaveMode = staticCompositionLocalOf<WeaveMode> { missing("mode") }
internal val LocalWeaveColors = staticCompositionLocalOf<WeaveColors> { missing("colors") }
internal val LocalWeaveType = staticCompositionLocalOf<WeaveType> { missing("type") }
internal val LocalWeaveShapes = staticCompositionLocalOf<WeaveShapes> { missing("shapes") }
internal val LocalWeaveSpace = staticCompositionLocalOf<WeaveSpace> { missing("space") }
internal val LocalWeaveSize = staticCompositionLocalOf<WeaveSize> { missing("size") }
internal val LocalWeaveMotion = staticCompositionLocalOf<WeaveMotion> { missing("motion") }
internal val LocalWeaveStyle = staticCompositionLocalOf<WeaveStyle> { missing("style") }
internal val LocalWeaveIcons = staticCompositionLocalOf<WeaveIcons> { missing("icons") }
internal val LocalWeaveHaptics = staticCompositionLocalOf<WeaveHaptics> { missing("haptics") }

/** Line widths, remembered per density: the hairline is one pixel, whatever the screen. */
internal val LocalWeaveStroke = staticCompositionLocalOf<WeaveStroke> { missing("stroke") }

/**
 * The current theme's values. The only way app and component code gets colours, type, shapes,
 * spacing, sizes, icons, motion and haptics: `Weave.colors.accent`, `Weave.type.body`, `Weave.icons.add`,
 * `Weave.motion.enter()`. The groups every theme shares — `metrics`, `opacity`, `stroke`, `timing` — are constants.
 */
public object Weave {
    public val colors: WeaveColors @Composable @ReadOnlyComposable get() = LocalWeaveColors.current
    public val type: WeaveType @Composable @ReadOnlyComposable get() = LocalWeaveType.current
    public val shapes: WeaveShapes @Composable @ReadOnlyComposable get() = LocalWeaveShapes.current
    public val space: WeaveSpace @Composable @ReadOnlyComposable get() = LocalWeaveSpace.current
    public val size: WeaveSize @Composable @ReadOnlyComposable get() = LocalWeaveSize.current
    public val motion: WeaveMotion @Composable @ReadOnlyComposable get() = LocalWeaveMotion.current
    public val style: WeaveStyle @Composable @ReadOnlyComposable get() = LocalWeaveStyle.current
    /** The haptic grammar; silent where [LocalWeaveHapticsEnabled] is false. */
    public val haptics: WeaveHaptics
        @Composable @ReadOnlyComposable
        get() = if (LocalWeaveHapticsEnabled.current) LocalWeaveHaptics.current else WeaveHaptics.Silent
    /** Icon roles: `Weave.icons.close`. Show them with `WeaveIcon`. */
    public val icons: WeaveIcons @Composable @ReadOnlyComposable get() = LocalWeaveIcons.current
    /** The active mode (key and whether it is dark). */
    public val mode: WeaveMode @Composable @ReadOnlyComposable get() = LocalWeaveMode.current
    /** The active theme definition. */
    public val theme: WeaveThemeDefinition @Composable @ReadOnlyComposable get() = LocalWeaveTheme.current
    /**
     * The ink of whatever this content sits on: `text` at the theme root, the surface's content colour inside
     * a [WeaveSurface]. Text and icons default to it.
     */
    public val contentColor: Color @Composable @ReadOnlyComposable get() = LocalWeaveContentColor.current
    /** The text style content inherits: `type.body` at the theme root, or what a [WeaveSurface] sets. */
    public val textStyle: TextStyle @Composable @ReadOnlyComposable get() = LocalWeaveTextStyle.current
    /**
     * The window this UI is laid out in: its size class and dp size, whether a pointer is present, and whether a
     * hardware keyboard is attached. Provided by the outermost [WeaveTheme] from the real window, so the same screen
     * has one answer everywhere; inside a dialog or a popup it keeps the screen's window.
     *
     * ```
     * if (Weave.window.width == WeaveWidthClass.Expanded) Row { list(); detail() } else list()
     * ```
     */
    public val window: WeaveWindow @Composable @ReadOnlyComposable
        get() = LocalWeaveWindow.current ?: missing("window")
    /** Gesture constants and fractions: sheet height, swipe thresholds, ratios. The same in every theme. */
    public val metrics: WeaveMetrics get() = WeaveMetrics.Default
    /** The alphas Weave draws with: hover, press, a dimmed neighbour, a spinner's track. The same in every theme. */
    public val opacity: WeaveOpacity get() = WeaveOpacity.Default
    /** Line widths: hairline, emphasis, focus ring, chart line, icon stroke. The same in every theme. */
    public val stroke: WeaveStroke @Composable @ReadOnlyComposable get() = LocalWeaveStroke.current
    /** Reading pauses in milliseconds: snackbar, "Copied", tooltip, undo. The same in every theme. */
    public val timing: WeaveTiming get() = WeaveTiming.Default
}

/** True when the system "Remove animations" setting is on. Previews never reduce. */
@Composable
private fun systemReducesMotion(): Boolean {
    if (LocalInspectionMode.current) return false
    val context = LocalContext.current
    return remember(context) {
        runCatching { Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f }
            .getOrDefault(false)
    }
}

/**
 * Applies a Weave theme. Apps call their generated wrapper (e.g. `NorthstarTheme { }`), which calls this.
 *
 * The outermost theme also provides `Weave.window`: it watches the window's size and the pointer, so components
 * read one [WeaveWindow] instead of the configuration. A nested theme keeps the window it finds.
 *
 * @param mode the colour mode; null follows the system (the theme's default dark or light mode).
 * @param reduceMotion null follows the system "Remove animations" setting; true/false is an app override.
 * @param compact list density: compact rows when true.
 * @param hapticsEnabled false turns off every haptic Weave plays (the system touch-feedback setting always wins).
 * @param animateColors true cross-fades every colour when the mode or theme changes. Pass false when the
 *   change is shown another way, such as a `WeaveThemeReveal` circle: the new look is then crisp at once,
 *   with no grey cross-fade under the circle.
 */
@Composable
public fun WeaveTheme(
    theme: WeaveThemeDefinition,
    mode: WeaveMode? = null,
    reduceMotion: Boolean? = null,
    compact: Boolean = false,
    hapticsEnabled: Boolean = true,
    animateColors: Boolean = true,
    content: @Composable () -> Unit,
) {
    val active = mode ?: if (isSystemInDarkTheme()) theme.defaultDark else theme.defaultLight
    val reduced = reduceMotion ?: systemReducesMotion()
    val pxPerDp = LocalDensity.current.density
    val motion = remember(theme.motion, reduced, pxPerDp) { WeaveMotion(theme.motion, reduced, pxPerDp) }
    val density = LocalDensity.current
    val stroke = remember(density) { WeaveStroke(density) }
    val colors = if (animateColors) animatedColors(active.colors, motion) else active.colors
    val scheme = materialBridge(colors, active.isDark)
    val typography = remember(theme.type) { materialTypography(theme.type) }
    MaterialTheme(colorScheme = scheme, typography = typography) {
        ProvideWeaveWindow {
            CompositionLocalProvider(
                LocalWeaveTheme provides theme,
                LocalWeaveMode provides active,
                LocalWeaveColors provides colors,
                LocalWeaveType provides theme.type,
                LocalWeaveShapes provides theme.shapes,
                LocalWeaveSpace provides theme.space,
                LocalWeaveSize provides theme.size.copy(compact = compact),
                LocalWeaveMotion provides motion,
                LocalWeaveStyle provides theme.style,
                LocalWeaveIcons provides theme.icons,
                LocalWeaveHaptics provides rememberWeaveHaptics(),
                LocalWeaveStroke provides stroke,
                LocalWeaveHapticsEnabled provides hapticsEnabled,
                LocalTextSelectionColors provides TextSelectionColors(handleColor = colors.accent, backgroundColor = colors.selection),
                LocalIndication provides ripple(color = colors.text),
                LocalWeaveContentColor provides colors.text,
                // While the theme cross-fades, every colour is already animating: components follow it exactly.
                LocalWeaveColorDriven provides (colors != active.colors),
                LocalWeaveColorEpoch provides if (animateColors) null else active.colors,
                LocalWeaveTextStyle provides theme.type.body,
                content = content,
            )
        }
    }
}

/**
 * Material 3 is plumbing only (date pickers, text selection handles). Its scheme is mapped onto Weave
 * roles so any stock M3 piece Weave uses internally matches the theme. Apps never read it.
 */
private fun materialBridge(c: WeaveColors, dark: Boolean) = (if (dark) darkColorScheme() else lightColorScheme()).copy(
    primary = c.accent, onPrimary = c.onAccent, primaryContainer = c.accentSubtle, onPrimaryContainer = c.text,
    secondary = c.accent, onSecondary = c.onAccent, secondaryContainer = c.accentSubtle, onSecondaryContainer = c.text,
    tertiary = c.info, background = c.background, onBackground = c.text,
    surface = c.background, onSurface = c.text, surfaceVariant = c.surface, onSurfaceVariant = c.textSecondary,
    surfaceTint = Color.Transparent, surfaceContainerLowest = c.background, surfaceContainerLow = c.surface,
    surfaceContainer = c.surface, surfaceContainerHigh = c.surfaceRaised, surfaceContainerHighest = c.surfaceOverlay,
    outline = c.border, outlineVariant = c.divider, error = c.danger, onError = c.onDanger,
    errorContainer = c.dangerSubtle, onErrorContainer = c.text, scrim = c.scrim,
)

/** Material text styles, built from Weave's roles so every Material part inside the theme uses Weave's font. */
private fun materialTypography(t: WeaveType): Typography = Typography(
    displayLarge = t.numeral,
    displayMedium = t.numeral,
    displaySmall = t.display,
    headlineLarge = t.headline,
    headlineMedium = t.title,
    headlineSmall = t.titleSmall,
    titleLarge = t.title,
    titleMedium = t.titleSmall,
    titleSmall = t.label,
    bodyLarge = t.body,
    bodyMedium = t.callout,
    bodySmall = t.caption,
    labelLarge = t.bodyStrong,
    labelMedium = t.label,
    labelSmall = t.caption,
)

/** Colours cross-fade with the `color` motion spec when the mode or theme changes. */
@Composable
private fun animatedColors(target: WeaveColors, motion: WeaveMotion): WeaveColors {
    @Composable
    fun a(c: Color): Color = animateColorAsState(c, motion.color(), label = "weave-color").value
    // Every role of WeaveColors is here, one per line: a role left out would snap instead of cross-fading.
    return WeaveColors(
        background = a(target.background), surface = a(target.surface), surfaceRaised = a(target.surfaceRaised),
        surfaceOverlay = a(target.surfaceOverlay), scrim = a(target.scrim),
        divider = a(target.divider), border = a(target.border), borderStrong = a(target.borderStrong),
        text = a(target.text), textSecondary = a(target.textSecondary), textTertiary = a(target.textTertiary),
        textDisabled = a(target.textDisabled),
        accent = a(target.accent), accentSubtle = a(target.accentSubtle), onAccent = a(target.onAccent),
        accentText = a(target.accentText), primary = a(target.primary), onPrimary = a(target.onPrimary),
        danger = a(target.danger), dangerSubtle = a(target.dangerSubtle), dangerText = a(target.dangerText),
        onDanger = a(target.onDanger),
        success = a(target.success), successSubtle = a(target.successSubtle), successText = a(target.successText),
        warning = a(target.warning), warningSubtle = a(target.warningSubtle), warningText = a(target.warningText),
        info = a(target.info), infoSubtle = a(target.infoSubtle), infoText = a(target.infoText),
        focusRing = a(target.focusRing), selection = a(target.selection), highlight = a(target.highlight),
        chartGrid = a(target.chartGrid), chartAxis = a(target.chartAxis),
        codeInline = a(target.codeInline), codeInlineGround = a(target.codeInlineGround),
        diffAddedGround = a(target.diffAddedGround), diffRemovedGround = a(target.diffRemovedGround),
        syntaxKeyword = a(target.syntaxKeyword), syntaxString = a(target.syntaxString),
        syntaxNumber = a(target.syntaxNumber), syntaxComment = a(target.syntaxComment),
        syntaxType = a(target.syntaxType), syntaxFunction = a(target.syntaxFunction),
        trendUp = a(target.trendUp), trendDown = a(target.trendDown),
        controlGround = a(target.controlGround), navSelected = a(target.navSelected),
        onNavSelected = a(target.onNavSelected), brand = a(target.brand),
        skeleton = a(target.skeleton), sheetGround = a(target.sheetGround),
        palette = target.palette.map { a(it) },
    )
}
