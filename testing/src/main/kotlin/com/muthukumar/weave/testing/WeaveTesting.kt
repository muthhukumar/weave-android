package com.muthukumar.weave.testing

import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.View
import androidx.activity.ComponentActivity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalCursorBlinkEnabled
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.WindowSize
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.core.graphics.createBitmap
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.captureRoboImage
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveMode
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.WeaveThemeDefinition
import org.robolectric.Robolectric
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ActivityController
import java.util.TimeZone

/** Font scales every screenshot is taken at: default and the largest common accessibility setting. */
public val WeaveFontScales: List<Float> = listOf(1f, 2f)

/**
 * A window a test renders in. [Phone] is the test's own window (the `w360dp-h640dp-mdpi` qualifier in
 * `robolectric.properties`), so phone screenshots look exactly as they always have. Every other width renders in a
 * real window of that size at mdpi — 1280 × 800 px for [Tablet] — which `weaveSnapshot` and `weaveWindowSnapshot`
 * build for the cell; the image then has the width's real pixel size and hairlines stay one pixel.
 *
 * @param width the window width in dp (and, at mdpi, in pixels).
 * @param height the window height in dp (and, at mdpi, in pixels).
 */
public enum class WeaveTestWidth(public val width: Dp, public val height: Dp) {
    /** A current phone, 411 × 891 dp. The default: the test window itself, no extra window. */
    Phone(411.dp, 891.dp),

    /** A phone on its side: 891 × 411 dp. */
    PhoneLandscape(891.dp, 411.dp),

    /** An unfolded foldable: 673 × 841 dp. */
    Foldable(673.dp, 841.dp),

    /** A tablet: 1280 × 800 dp. */
    Tablet(1280.dp, 800.dp),
    ;

    /** The Robolectric qualifiers of a real window this size: dp at mdpi, one pixel per dp. */
    internal val qualifiers: String
        get() = "w${width.value.toInt()}dp-h${height.value.toInt()}dp-mdpi"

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
 * Renders [content] the way one matrix cell looks: the theme and mode, the font scale, reduced motion (so every
 * capture is the settled end state) and the mode's background behind it. The window comes from the test —
 * `weaveSnapshot` gives a non-phone cell a real window of its size; a phone cell is composed exactly as before
 * width variants existed, which keeps every existing screenshot pixel-identical.
 */
@Composable
public fun WeaveVariantContent(variant: WeaveVariant, content: @Composable () -> Unit) {
    VariantCell(variant, fill = variant.width != WeaveTestWidth.Phone, content = content)
}

@Composable
private fun VariantCell(variant: WeaveVariant, fill: Boolean, content: @Composable () -> Unit) {
    val density = LocalDensity.current
    // A blinking cursor is on or off by how many cells came before it: in a picture it always shows.
    CompositionLocalProvider(
        LocalDensity provides Density(density.density, variant.fontScale),
        LocalCursorBlinkEnabled provides false,
    ) {
        WeaveTheme(variant.theme, mode = variant.mode, reduceMotion = true) {
            Box(
                Modifier
                    .then(if (fill) Modifier.fillMaxSize() else Modifier)
                    .testTag(SNAPSHOT_TAG)
                    .background(Weave.colors.background)
                    .padding(Weave.space.space4),
            ) {
                content()
            }
        }
    }
}

/**
 * How much of a picture may differ. On a Mac, where the pictures are recorded, nothing: 1% of a phone picture is about
 * 2,300 pixels and hid a header 4 px too high. Other machines (CI on Linux, Windows) draw edges a little differently,
 * so they keep the 1%.
 */
public val WeaveRoborazziOptions: RoborazziOptions = RoborazziOptions(
    compareOptions = RoborazziOptions.CompareOptions(
        changeThreshold = if (System.getProperty("os.name").orEmpty().startsWith("Mac")) 0f else 0.01f,
    ),
)

/**
 * Runs [block] in a time zone where it is another day than where the picture was recorded: recording happens 14 hours
 * ahead of UTC, comparing 12 hours behind. So a picture that shows the real date or time fails at once, not only on the
 * next day. Fix such a picture by giving its content a fixed day.
 */
internal fun <T> onAnotherDay(recording: Boolean = System.getProperty("roborazzi.test.record") == "true", block: () -> T): T {
    val saved = TimeZone.getDefault()
    TimeZone.setDefault(TimeZone.getTimeZone(if (recording) "Etc/GMT-14" else "Etc/GMT+12"))
    try {
        return block()
    } finally {
        TimeZone.setDefault(saved)
    }
}

/**
 * Takes one screenshot of [content] per variant, saved as `src/test/snapshots/<name>/<variant id>.png`.
 * `./gradlew recordRoborazziDebug` records them; `weaveCheck` verifies them, so a visual change fails
 * until the snapshots are re-recorded and the diff is reviewed.
 *
 * A phone cell is the test window itself. Any other width is rendered in a real window of that size at mdpi, so a
 * tablet image really is 1280 × 800 px. Because that window replaces the test window, this runs every phone cell
 * first; call it once per test.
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
): Unit = onAnotherDay {
    require(variants.isNotEmpty()) { "weaveSnapshot(\"$name\") got no variants. Fix: pass weaveVariants(listOf(<theme>.definition))." }
    for ((variant, image) in cellImages(variants, content)) {
        image.captureRoboImage("src/test/snapshots/$name/${variant.id}.png", WeaveRoborazziOptions)
    }
}

/**
 * The image of every cell in [variants], in the variants' order — exactly the images [weaveSnapshot] writes, so a
 * test can assert their size without recording a snapshot. A phone cell is captured from the test window (call this
 * once per test: it sets the content); any other width gets a real window of its own.
 */
internal fun ComposeContentTestRule.cellImages(
    variants: List<WeaveVariant>,
    content: @Composable () -> Unit,
): List<Pair<WeaveVariant, Bitmap>> {
    val images = HashMap<WeaveVariant, Bitmap>()
    val phones = variants.filter { it.width == WeaveTestWidth.Phone }
    if (phones.isNotEmpty()) {
        var current by mutableStateOf(phones.first())
        setContent { WeaveVariantContent(current, content) }
        for (variant in phones) {
            current = variant
            waitForIdle()
            images[variant] = onNodeWithTag(SNAPSHOT_TAG).captureToImage().asAndroidBitmap()
        }
    }
    // A new qualifier replaces the test window, so every other width comes after every phone cell.
    for (variant in variants.filter { it.width != WeaveTestWidth.Phone }) {
        images[variant] = inRealWindow(
            variant.width,
            { VariantCell(variant, fill = true, content = content) },
        ) { _, view -> view.drawToBitmap() }
    }
    return variants.map { it to images.getValue(it) }
}

/**
 * Renders [content] in a real window of [width] at mdpi, hands the activity and its content view to [block], and
 * always restores the test window's qualifiers (and destroys the window) afterwards.
 */
private fun <T> ComposeContentTestRule.inRealWindow(
    width: WeaveTestWidth,
    content: @Composable () -> Unit,
    block: (ComponentActivity, ComposeView) -> T,
): T {
    val saved = RuntimeEnvironment.getQualifiers()
    var controller: ActivityController<ComponentActivity>? = null
    try {
        RuntimeEnvironment.setQualifiers(width.qualifiers)
        controller = Robolectric.buildActivity(ComponentActivity::class.java).setup()
        val activity = controller.get()
        val view = ComposeView(activity)
        activity.setContentView(view)
        view.setContent(content)
        shadowOf(Looper.getMainLooper()).idle()
        // The rule's clock drives every window of the test, so this settles this window's frames exactly as it
        // settles a phone cell's: content that waits for frames is captured in its settled state.
        waitForIdle()
        return block(activity, view)
    } finally {
        controller?.destroy()
        RuntimeEnvironment.setQualifiers(saved)
    }
}

/** Draws the view at its laid-out size: one pixel per dp at mdpi, which is what the width promises. */
private fun View.drawToBitmap(): Bitmap {
    check(width > 0 && height > 0) {
        "The window did not lay out (size ${width}×${height}). Fix: report this to P0-03; the width variants need a laid-out window."
    }
    return createBitmap(width, height).also { draw(Canvas(it)) }
}

/**
 * Like [weaveSnapshot], for content that opens its own window (dialogs, sheets, menus): captures the window
 * matched by [window] (`isDialog()` for `Dialog`-based overlays, `isPopup()` for popups) per variant, saved as
 * `src/test/snapshots/<name>/<variant id>.png`. Keep the overlay open in [content].
 *
 * A non-phone width opens the overlay inside a real window of that size, so an adaptive dialog sees the width it
 * will see on the device.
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
): Unit = onAnotherDay {
    require(variants.isNotEmpty()) { "weaveWindowSnapshot(\"$name\") got no variants. Fix: pass weaveVariants(listOf(<theme>.definition))." }
    val phones = variants.filter { it.width == WeaveTestWidth.Phone }
    if (phones.isNotEmpty()) {
        var current by mutableStateOf(phones.first())
        // The base window fills with the mode's background, so the overlay is captured over a real screen ground.
        setContent { WeaveVariantContent(current) { Box(Modifier.fillMaxSize()) { content() } } }
        for (variant in phones) {
            current = variant
            waitForIdle()
            onNode(window).captureRoboImage("src/test/snapshots/$name/${variant.id}.png", roborazziOptions = WeaveRoborazziOptions)
        }
    }
    for (variant in variants.filter { it.width != WeaveTestWidth.Phone }) {
        val image = realWindowWindowImage(variant, window, content)
        image.captureRoboImage("src/test/snapshots/$name/${variant.id}.png", WeaveRoborazziOptions)
    }
}

/**
 * The overlay's image in a real window of the variant's width: the window the overlay is opened in. [inspect] runs
 * while that window is still in place, so a test can read what the overlay's window reports.
 */
internal fun ComposeContentTestRule.realWindowWindowImage(
    variant: WeaveVariant,
    window: SemanticsMatcher,
    content: @Composable () -> Unit,
    inspect: (ComponentActivity) -> Unit = {},
): Bitmap = inRealWindow(
    variant.width,
    { VariantCell(variant, fill = true) { Box(Modifier.fillMaxSize()) { content() } } },
) { activity, _ ->
    inspect(activity)
    onNode(window).captureToImage().asAndroidBitmap()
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
 * node takes keyboard focus, so a focus-visible ring can be reviewed without a device.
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
): Unit = onAnotherDay {
    require(themes.isNotEmpty()) { "weaveKeyboardFocusSnapshot(\"$name\") got no themes. Fix: pass TestThemes.all." }
    focusCells(themes, tag, content) { theme, mode, _ ->
        onNodeWithTag(SNAPSHOT_TAG).captureRoboImage(
            "src/test/snapshots/$name/${theme.name}_${mode.key}_keyboard.png",
            roborazziOptions = WeaveRoborazziOptions,
        )
    }
}

/**
 * Composes [content] once in keyboard input mode, then for every mode of every theme focuses the node tagged [tag]
 * and hands the cell to [onCell] with a reader for the input mode the composition sees. [weaveKeyboardFocusSnapshot]
 * captures in [onCell]; a test can assert focus and input mode instead.
 */
internal fun ComposeContentTestRule.focusCells(
    themes: List<WeaveThemeDefinition>,
    tag: String,
    content: @Composable () -> Unit,
    onCell: (theme: WeaveThemeDefinition, mode: WeaveMode, inputMode: () -> InputMode) -> Unit,
) {
    require(themes.isNotEmpty()) { "focusCells got no themes. Fix: pass TestThemes.all." }
    var theme by mutableStateOf(themes.first())
    var mode by mutableStateOf(themes.first().defaultLight)
    var seen by mutableStateOf(InputMode.Touch)
    setContent {
        val inputModeManager = LocalInputModeManager.current
        val modeSeen = inputModeManager.inputMode
        SideEffect { seen = modeSeen }
        LaunchedEffect(inputModeManager) { inputModeManager.requestInputMode(InputMode.Keyboard) }
        CompositionLocalProvider(LocalCursorBlinkEnabled provides false) {
            WeaveTheme(theme, mode = mode, reduceMotion = true) {
                Box(Modifier.testTag(SNAPSHOT_TAG).background(Weave.colors.background).padding(Weave.space.space4)) {
                    content()
                }
            }
        }
    }
    for (t in themes) for (m in t.modes) {
        theme = t
        mode = m
        waitForIdle()
        onNodeWithTag(tag, useUnmergedTree = true).requestFocus()
        waitForIdle()
        onCell(t, m) { seen }
    }
}

internal const val SNAPSHOT_TAG = "weave-snapshot"

internal const val SCREEN_TAG = "weave-screen"

/** The window a cell is laid out in when a test forces one: the layout sees [width] × [height] dp. */
@Composable
private fun ForcedWindow(width: Dp, height: Dp, content: @Composable () -> Unit) {
    DeviceConfigurationOverride(DeviceConfigurationOverride.WindowSize(DpSize(width, height)), content)
}
