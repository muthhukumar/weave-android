package com.muthukumar.weave.testing

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Density
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveMode
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.WeaveThemeDefinition

/** Font scales every screenshot is taken at: default and the largest common accessibility setting. */
public val WeaveFontScales: List<Float> = listOf(1f, 2f)

/** One cell of the screenshot matrix. */
public data class WeaveVariant(val theme: WeaveThemeDefinition, val mode: WeaveMode, val fontScale: Float) {
    /** File-name id, e.g. `northstar_geistDark_font1.0`. */
    val id: String get() = "${theme.name}_${mode.key}_font$fontScale"
}

/**
 * Every mode of every theme × every font scale. Weave's own components use all three themes; an app
 * passes its one theme: `weaveVariants(listOf(NorthstarTheme.definition))`.
 */
public fun weaveVariants(
    themes: List<WeaveThemeDefinition>,
    fontScales: List<Float> = WeaveFontScales,
): List<WeaveVariant> = themes.flatMap { t -> t.modes.flatMap { m -> fontScales.map { WeaveVariant(t, m, it) } } }

/**
 * Renders [content] the way one matrix cell looks: the theme and mode, the font scale, reduced motion
 * (so every capture is the settled end state) and the mode's background behind it.
 */
@Composable
public fun WeaveVariantContent(variant: WeaveVariant, content: @Composable () -> Unit) {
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
 * @Test fun button() = compose.weaveSnapshot("WeaveButton", weaveVariants(allThemes)) { WeaveButton("Save") {} }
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

private const val SNAPSHOT_TAG = "weave-snapshot"
