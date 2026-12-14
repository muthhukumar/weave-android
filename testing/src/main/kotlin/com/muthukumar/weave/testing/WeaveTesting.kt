package com.muthukumar.weave.testing

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.WindowSize
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveMode
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.WeaveThemeDefinition

/** Font scales every screenshot is taken at: default and the largest common accessibility setting. */
public val WeaveFontScales: List<Float> = listOf(1f, 2f)

/**
 * A window a test renders in. [Phone] is the Robolectric window itself (the `w360dp-h640dp-mdpi` qualifier in
 * `robolectric.properties`), so screenshots taken with it look exactly as they did before width variants existed.
 * Every other width forces the size with `DeviceConfigurationOverride.WindowSize`, which scales the density to fit
 * the test window: the layout sees the right width in dp, the image keeps the test window's pixel size.
 *
 * @param width the window width the layout is given.
 * @param height the window height the layout is given.
 */
public enum class WeaveTestWidth(public val width: Dp, public val height: Dp) {
    /** A current phone, 411 × 891 dp. The default: the Robolectric window, no override. */
    Phone(411.dp, 891.dp),

    /** A phone on its side: 891 × 411 dp. */
    PhoneLandscape(891.dp, 411.dp),

    /** An unfolded foldable: 673 × 841 dp. */
    Foldable(673.dp, 841.dp),

    /** A tablet: 1280 × 800 dp. */
    Tablet(1280.dp, 800.dp),
    ;

    /** The suffix a non-phone width adds to a screenshot file name, e.g. `_tablet`. */
    internal val fileNameSuffix: String
        get() = when (this) {
            Phone -> "phone"
            PhoneLandscape -> "phoneLandscape"
            Foldable -> "foldable"
            Tablet -> "tablet"
        }

    public companion object {
        /** Every width, for adaptive components: `weaveVariants(TestThemes.all, widths = WeaveTestWidth.all)`. */
        public val all: List<WeaveTestWidth> = entries
    }
}

/** One cell of the screenshot matrix: a theme, its mode, a font scale and a window width. */
public data class WeaveVariant(
    val theme: WeaveThemeDefinition,
    val mode: WeaveMode,
    val fontScale: Float,
    /** The window this cell renders in; [WeaveTestWidth.Phone], the test window itself, by default. */
    val width: WeaveTestWidth = WeaveTestWidth.Phone,
) {
    /**
     * File-name id, e.g. `northstar_geistDark_font1.0`. A non-phone width appends its name in lower camel case
     * (`northstar_geistDark_font1.0_tablet`); phone cells keep the names they had before width variants existed.
     */
    val id: String
        get() = "${theme.name}_${mode.key}_font$fontScale" + if (width == WeaveTestWidth.Phone) "" else "_${width.fileNameSuffix}"
}

/**
 * Every mode of every theme × every font scale × every width. Weave's own components use all three themes; an app
 * passes its one theme: `weaveVariants(listOf(NorthstarTheme.definition))`.
 *
 * The default widths are phone only, so the file names and pixels of existing screenshots do not change. An
 * adaptive component adds `widths = WeaveTestWidth.all` to also capture the landscape, foldable and tablet layouts.
 *
 * @param themes the themes to render in, e.g. `TestThemes.all`.
 * @param fontScales the font scales to render at; 1.0 and 2.0 by default.
 * @param widths the windows to render in; the phone default only.
 */
public fun weaveVariants(
    themes: List<WeaveThemeDefinition>,
    fontScales: List<Float> = WeaveFontScales,
    widths: List<WeaveTestWidth> = listOf(WeaveTestWidth.Phone),
): List<WeaveVariant> = themes.flatMap { theme ->
    theme.modes.flatMap { mode -> fontScales.flatMap { scale -> widths.map { w -> WeaveVariant(theme, mode, scale, w) } } }
}

/**
 * Renders [content] the way one matrix cell looks: the theme and mode, the font scale, the window width, reduced
 * motion (so every capture is the settled end state) and the mode's background behind it. A phone cell is composed
 * exactly as before width variants existed, which keeps every existing screenshot pixel-identical.
 */
@Composable
public fun WeaveVariantContent(variant: WeaveVariant, content: @Composable () -> Unit) {
    if (variant.width == WeaveTestWidth.Phone) {
        VariantCell(variant, content)
    } else {
        ForcedWindow(variant.width.width, variant.width.height) { VariantCell(variant, content) }
    }
}

/** The window a width variant lays out in: the layout sees [width] × [height] dp, the density fits the test window. */
@Composable
private fun ForcedWindow(width: Dp, height: Dp, content: @Composable () -> Unit) {
    DeviceConfigurationOverride(DeviceConfigurationOverride.WindowSize(DpSize(width, height)), content)
}

@Composable
private fun VariantCell(variant: WeaveVariant, content: @Composable () -> Unit) {
    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density, variant.fontScale)) {
        WeaveTheme(variant.theme, mode = variant.mode, reduceMotion = true) {
            Box(Modifier.testTag(SNAPSHOT_TAG).background(Weave.colors.background).padding(Weave.space.space4)) {
                content()
            }
        }
    }
}

/** Small anti-aliasing differences between machines (macOS vs CI Linux) are not regressions. */
public val WeaveRoborazziOptions: RoborazziOptions = RoborazziOptions(
    compareOptions = RoborazziOptions.CompareOptions(changeThreshold = 0.01f),
)

/**
 * Takes one screenshot of [content] per variant, saved as `src/test/snapshots/<name>/<variant id>.png`.
 * `./gradlew recordRoborazziDebug` records them; `weaveCheck` verifies them, so a visual change fails
 * until the snapshots are re-recorded and the diff is reviewed.
 *
 * ```
 * @get:Rule val compose = createComposeRule()
 * @Test fun button() = compose.weaveSnapshot("WeaveButton", weaveVariants(TestThemes.all)) { WeaveButton("Save") {} }
 * ```
 */
public fun ComposeContentTestRule.weaveSnapshot(
    name: String,
    variants: List<WeaveVariant>,
    content: @Composable () -> Unit,
) {
    require(variants.isNotEmpty()) { "weaveSnapshot(\"$name\") got no variants. Fix: pass weaveVariants(listOf(<theme>.definition))." }
    var current by mutableStateOf(variants.first())
    setContent { WeaveVariantContent(current, content) }
    for (v in variants) {
        current = v
        waitForIdle()
        onNodeWithTag(SNAPSHOT_TAG).captureRoboImage("src/test/snapshots/$name/${v.id}.png", roborazziOptions = WeaveRoborazziOptions)
    }
}

/**
 * Like [weaveSnapshot], for content that opens its own window (dialogs, sheets, menus): captures the window
 * matched by [window] (`isDialog()` for `Dialog`-based overlays, `isPopup()` for popups) per variant, saved as
 * `src/test/snapshots/<name>/<variant id>.png`. Keep the overlay open in [content].
 *
 * ```
 * @Test fun dialog() = compose.weaveWindowSnapshot("WeaveDialog", weaveVariants(allThemes, listOf(1f))) {
 *     WeaveDialog(true, {}, "Delete project?", confirmText = "Delete", onConfirm = {})
 * }
 * ```
 */
public fun ComposeContentTestRule.weaveWindowSnapshot(
    name: String,
    variants: List<WeaveVariant>,
    window: SemanticsMatcher = isDialog(),
    content: @Composable () -> Unit,
) {
    require(variants.isNotEmpty()) { "weaveWindowSnapshot(\"$name\") got no variants. Fix: pass weaveVariants(listOf(<theme>.definition))." }
    var current by mutableStateOf(variants.first())
    // The base window fills with the mode's background, so the overlay is captured over a real screen ground.
    setContent { WeaveVariantContent(current) { Box(Modifier.fillMaxSize()) { content() } } }
    for (v in variants) {
        current = v
        waitForIdle()
        onNode(window).captureRoboImage("src/test/snapshots/$name/${v.id}.png", roborazziOptions = WeaveRoborazziOptions)
    }
}

/**
 * Sets [content] on the rule in [theme] (its light mode), in [window] and with [reduceMotion] — the starting point
 * for behaviour and accessibility tests that need a theme, which plain `setContent` does not provide.
 *
 * Every TestThemes file in this repository adds an internal overload without the theme, so a module's tests write
 * `compose.setWeaveContent { … }` and get Northstar.
 *
 * @param theme the theme to render in, e.g. `NorthstarTheme.definition`.
 * @param window the window size; [WeaveTestWidth.Phone] is 411 × 891 dp.
 * @param reduceMotion true renders the settled end state with no animation (for screenshot-style assertions).
 * @param content the UI under test.
 */
public fun ComposeContentTestRule.setWeaveContent(
    theme: WeaveThemeDefinition,
    window: WeaveTestWidth = WeaveTestWidth.Phone,
    reduceMotion: Boolean = false,
    content: @Composable () -> Unit,
) {
    setContent {
        ForcedWindow(window.width, window.height) {
            WeaveTheme(theme, mode = theme.defaultLight, reduceMotion = reduceMotion) {
                Box(Modifier.fillMaxSize().background(Weave.colors.background).testTag(SCREEN_TAG)) { content() }
            }
        }
    }
}

/**
 * Renders [content] once per mode of every theme and runs [assertWeaveA11y] on each, so a demo, recipe or flow that
 * throws or breaks an accessibility rule fails here instead of on a phone. The assertion message names the theme and
 * mode that failed.
 *
 * ```
 * @Test fun renders() = compose.weaveRenderCheck(TestThemes.all) { WeaveButtonDemo() }
 * ```
 *
 * @param themes the themes to render in, e.g. `TestThemes.all`.
 * @param content the UI to render in every theme and mode.
 */
public fun ComposeContentTestRule.weaveRenderCheck(themes: List<WeaveThemeDefinition>, content: @Composable () -> Unit) {
    require(themes.isNotEmpty()) { "weaveRenderCheck got no themes. Fix: pass TestThemes.all." }
    var theme by mutableStateOf(themes.first())
    var mode by mutableStateOf(themes.first().defaultLight)
    setContent {
        WeaveTheme(theme, mode = mode, reduceMotion = true) {
            Box(Modifier.fillMaxSize().background(Weave.colors.background)) { content() }
        }
    }
    for (t in themes) for (m in t.modes) {
        theme = t
        mode = m
        waitForIdle()
        val failure = try {
            assertWeaveA11y()
            null
        } catch (e: AssertionError) {
            e
        }
        if (failure != null) throw AssertionError("weaveRenderCheck: ${t.name} ${m.key} — ${failure.message}", failure)
    }
}

/**
 * Captures the keyboard-focused state of the node tagged [tag], one screenshot per mode of every theme, saved as
 * `src/test/snapshots/<name>/<theme>_<mode>_keyboard.png`. The window is put in keyboard input mode and the tagged
 * node is focused with the keyboard, so a focus-visible ring can be reviewed without a device.
 *
 * ```
 * @Test fun focus() = compose.weaveKeyboardFocusSnapshot("WeaveButton_focus", "save", TestThemes.all) {
 *     WeaveButton("Save", onClick = {}, modifier = Modifier.testTag("save"))
 * }
 * ```
 *
 * @param name the snapshot folder under `src/test/snapshots/`.
 * @param tag the test tag of the focusable node to focus.
 * @param themes the themes to focus in, e.g. `TestThemes.all`.
 * @param content the UI under test; it must contain a node with [tag].
 */
public fun ComposeContentTestRule.weaveKeyboardFocusSnapshot(
    name: String,
    tag: String,
    themes: List<WeaveThemeDefinition>,
    content: @Composable () -> Unit,
) {
    require(themes.isNotEmpty()) { "weaveKeyboardFocusSnapshot(\"$name\") got no themes. Fix: pass TestThemes.all." }
    var theme by mutableStateOf(themes.first())
    var mode by mutableStateOf(themes.first().defaultLight)
    setContent {
        val inputMode = LocalInputModeManager.current
        LaunchedEffect(inputMode) { inputMode.requestInputMode(InputMode.Keyboard) }
        WeaveTheme(theme, mode = mode, reduceMotion = true) {
            Box(Modifier.testTag(SNAPSHOT_TAG).background(Weave.colors.background).padding(Weave.space.space4)) {
                content()
            }
        }
    }
    for (t in themes) for (m in t.modes) {
        theme = t
        mode = m
        waitForIdle()
        onNodeWithTag(tag, useUnmergedTree = true).requestFocus()
        waitForIdle()
        onNodeWithTag(SNAPSHOT_TAG).captureRoboImage(
            "src/test/snapshots/$name/${t.name}_${m.key}_keyboard.png",
            roborazziOptions = WeaveRoborazziOptions,
        )
    }
}

internal const val SNAPSHOT_TAG = "weave-snapshot"

internal const val SCREEN_TAG = "weave-screen"
