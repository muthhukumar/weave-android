package com.muthukumar.weave.components

import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.github.takahirom.roborazzi.captureRoboImage
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveIcons
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.testing.WeaveRoborazziOptions
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.theme.northstar.NorthstarMode
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** WeaveButton: every kind, state and size; its width while loading; its label when it has no room. */
@RunWith(RobolectricTestRunner::class)
class WeaveButtonTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun buttons() = compose.weaveSnapshot("WeaveButton", weaveVariants(TestThemes.all)) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                WeaveButton("Save", {})
                WeaveButton("Edit", {}, kind = WeaveButtonKind.Secondary)
                WeaveButton("Share", {}, kind = WeaveButtonKind.Tonal)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                WeaveButton("Cancel", {}, kind = WeaveButtonKind.Text)
                WeaveButton("Delete", {}, kind = WeaveButtonKind.Danger, icon = Weave.icons.delete)
                WeaveButton("Empty", {}, kind = WeaveButtonKind.DangerText)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                WeaveButton("Disabled", {}, enabled = false)
                WeaveButton("Saving", {}, loading = true)
            }
            WeaveButton("Continue", {}, fullWidth = true)
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                WeaveButton("Plan", {}, size = WeaveButtonSize.Small)
                WeaveButton("Skip", {}, kind = WeaveButtonKind.Secondary, size = WeaveButtonSize.Small)
                WeaveButton("New", {}, kind = WeaveButtonKind.Tonal, size = WeaveButtonSize.Small, icon = Weave.icons.add)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                WeaveButton("Add task", {}, kind = WeaveButtonKind.Text, size = WeaveButtonSize.Small, icon = Weave.icons.add)
                WeaveButton("Delete", {}, kind = WeaveButtonKind.DangerText, size = WeaveButtonSize.Small)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                WeaveButton("Next", {}, icon = Weave.icons.add, trailingIcon = Weave.icons.forward)
                WeaveButton("Open", {}, kind = WeaveButtonKind.Secondary, trailingIcon = Weave.icons.external)
            }
        }
    }

    /** The large size in every kind: the same fills, taller and with wider insets. */
    @Test
    fun largeButtons() = compose.weaveStateSnapshot("WeaveButton", "large") {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
            WeaveButton("Save changes", {}, size = WeaveButtonSize.Large)
            WeaveButton("Not now", {}, kind = WeaveButtonKind.Secondary, size = WeaveButtonSize.Large)
            WeaveButton("Add to today", {}, kind = WeaveButtonKind.Tonal, size = WeaveButtonSize.Large, icon = Weave.icons.add)
            WeaveButton("See all", {}, kind = WeaveButtonKind.Text, size = WeaveButtonSize.Large)
            WeaveButton("Delete project", {}, kind = WeaveButtonKind.Danger, size = WeaveButtonSize.Large, icon = Weave.icons.delete)
            WeaveButton("Empty trash", {}, kind = WeaveButtonKind.DangerText, size = WeaveButtonSize.Large)
            WeaveButton("Finish", {}, size = WeaveButtonSize.Large, trailingIcon = Weave.icons.forward)
        }
    }

    /** Loading with and without icons at the two compact sizes: the spinner stands in, nothing else moves. */
    @Test
    fun loadingButtons() = compose.weaveStateSnapshot("WeaveButton", "loading") {
        // One per row: at 200 % text even two loading buttons are wider than a phone, and a squeezed one would hide
        // the very thing this image is for.
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
            for (size in listOf(WeaveButtonSize.Small, WeaveButtonSize.Medium)) {
                WeaveButton("Saving", {}, loading = true, size = size)
                WeaveButton("Saving", {}, loading = true, size = size, icon = Weave.icons.add)
                WeaveButton("Saving", {}, loading = true, size = size, trailingIcon = Weave.icons.forward)
                WeaveButton("Saving", {}, loading = true, size = size, icon = Weave.icons.add, trailingIcon = Weave.icons.forward)
            }
        }
    }

    /** Loading in the large size, in the kinds that are not a filled button, and stretched full width. */
    @Test
    fun loadingButtonsLarge() = compose.weaveStateSnapshot("WeaveButton", "loadingLarge") {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
            WeaveButton("Saving", {}, loading = true, size = WeaveButtonSize.Large)
            WeaveButton("Saving", {}, loading = true, size = WeaveButtonSize.Large, icon = Weave.icons.add)
            WeaveButton("Saving", {}, loading = true, size = WeaveButtonSize.Large, trailingIcon = Weave.icons.forward)
            WeaveButton("Saving", {}, loading = true, size = WeaveButtonSize.Large, icon = Weave.icons.add, trailingIcon = Weave.icons.forward)
            WeaveButton("Saving", {}, loading = true, kind = WeaveButtonKind.Secondary, icon = Weave.icons.add, trailingIcon = Weave.icons.forward)
            WeaveButton("Saving", {}, loading = true, kind = WeaveButtonKind.Text, icon = Weave.icons.add)
            WeaveButton("Saving", {}, loading = true, size = WeaveButtonSize.Large, fullWidth = true)
        }
    }
    /** The keyboard's ring on a filled kind and on a text kind: one line, the button's own shape. */
    @Test
    fun primaryButtonFocus() = compose.weaveFocusSnapshot("WeaveButton", "focusPrimary", "save") {
        WeaveButton("Save", {}, Modifier.testTag("save"))
    }

    @Test
    fun textButtonFocus() = compose.weaveFocusSnapshot("WeaveButton", "focusText", "all") {
        WeaveButton("See all", {}, Modifier.testTag("all"), kind = WeaveButtonKind.Text)
    }

    /** A small button looks small but is as easy to hit: its edge, outside the drawn shape, still takes the tap. */
    @Test
    fun aSmallButtonKeepsTheFullTouchTarget() {
        var taps = 0
        var touch = 0.dp
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                touch = Weave.size.touchMin
                WeaveButton("Go", { taps++ }, Modifier.testTag("small"), size = WeaveButtonSize.Small)
            }
        }
        val bounds = compose.onNodeWithTag("small").getBoundsInRoot()
        assertEquals(touch, bounds.height)
        assertTrue("${bounds.width} wide", bounds.width >= touch)
        compose.onNodeWithTag("small").performTouchInput { click(topCenter + Offset(0f, 1f)) }
        assertEquals(1, taps)
    }

    /** The three sizes draw 32, 44 and 52dp tall from the size roles; Small and Medium sit in the 48dp target. */
    @Test
    fun theThreeSizesDrawFromTheControlRoles() {
        compose.setContent {
            NorthstarTheme(mode = NorthstarMode.GeistLight, reduceMotion = true) {
                Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space4)) {
                    WeaveButton("Small", {}, Modifier.testTag("small"), size = WeaveButtonSize.Small)
                    WeaveButton("Medium", {}, Modifier.testTag("medium"), size = WeaveButtonSize.Medium)
                    WeaveButton("Large", {}, Modifier.testTag("large"), size = WeaveButtonSize.Large)
                }
            }
        }
        for ((tag, expected, touch) in listOf(Triple("small", 32, 48), Triple("medium", 44, 48), Triple("large", 52, 52))) {
            val bounds = compose.onNodeWithTag(tag).getBoundsInRoot()
            assertTrue("$tag is at least the touch target: ${bounds.height}", bounds.height.value >= touch - 0.5f)
            assertEquals("$tag takes the expected touch box", touch.toFloat(), bounds.height.value, 0.5f)
            val map = compose.onNodeWithTag(tag).captureToImage().toPixelMap()
            val drawn = (0 until map.height).count { y -> map[INSIDE_THE_PADDING, y].luminance() < 0.2f }
            assertEquals("$tag draws $expected dp tall", expected, drawn)
        }
    }

    /** Disabled solid buttons take a muted ground; outlined keep a clear ground and muted border; text has no ground. */
    @Test
    fun disabledOnlySolidKindsMuteTheirGround() {
        var base = Color.Unspecified
        var surface = Color.Unspecified
        var controlGround = Color.Unspecified
        var border = Color.Unspecified
        compose.setContent {
            NorthstarTheme(mode = NorthstarMode.GeistLight, reduceMotion = true) {
                val c = Weave.colors
                base = c.background
                surface = c.surface
                controlGround = c.controlGround
                border = c.border
                Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space4)) {
                    WeaveButton("Solid", {}, Modifier.testTag("solid"), enabled = false)
                    WeaveButton("Outline", {}, Modifier.testTag("outline"), enabled = false, kind = WeaveButtonKind.Secondary)
                    WeaveButton("Text", {}, Modifier.testTag("text"), enabled = false, kind = WeaveButtonKind.Text)
                }
            }
        }
        fun near(a: Color, b: Color) =
            kotlin.math.abs(a.red - b.red) < 0.03f && kotlin.math.abs(a.green - b.green) < 0.03f && kotlin.math.abs(a.blue - b.blue) < 0.03f
        fun pixels(tag: String): PixelMap = compose.onNodeWithTag(tag).captureToImage().toPixelMap()
        fun ground(tag: String): Color {
            val map = pixels(tag)
            return map[map.width / 2, map.height - 4]
        }
        assertTrue("solid disabled uses the muted ground: ${ground("solid")}", near(ground("solid"), controlGround))
        assertTrue("outlined disabled keeps the clear surface: ${ground("outline")}", near(ground("outline"), surface))
        assertTrue("text disabled has no ground: ${ground("text")}", near(ground("text"), base))
        val outlined = pixels("outline")
        assertTrue(
            "outlined disabled keeps a muted border",
            (0..2).any { x -> outlined[x, outlined.height / 2].let { near(it, border) } },
        )
    }

    /** Compact and the same in every kind: 32dp drawn, whatever the touch target around it. */
    @Test
    fun aSmallButtonDrawsCompact() {
        compose.setContent {
            NorthstarTheme(mode = NorthstarMode.GeistLight, reduceMotion = true) {
                WeaveButton("Go to inbox", {}, Modifier.testTag("small"), size = WeaveButtonSize.Small)
            }
        }
        val map = compose.onNodeWithTag("small").captureToImage().toPixelMap()
        val drawn = (0 until map.height).count { y -> map[INSIDE_THE_PADDING, y].luminance() < 0.2f }
        assertEquals(32, drawn)
    }

    @Test
    fun disabledAndLoadingButtonsIgnoreTaps() {
        var taps = 0
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                Column {
                    WeaveButton("Off", { taps++ }, enabled = false)
                    WeaveButton("On", { taps++ })
                }
            }
        }
        compose.onNodeWithText("Off").performClick()
        compose.onNodeWithText("On").performClick()
        assertEquals(1, taps)
    }

    /**
     * Loading replaces what is drawn, never what is measured: with or without a leading icon, a trailing icon and a
     * label, at every size, the button is exactly as wide before, during and after, in both directions.
     */
    @Test
    fun loadingNeverChangesTheWidth() {
        var loading by mutableStateOf(false)
        val cases = WeaveButtonSize.entries.flatMap { size ->
            listOf(false, true).flatMap { leading ->
                listOf(false, true).map { trailing ->
                    Case(size, leading, trailing, tag = "${size.name}-$leading-$trailing")
                }
            }
        }
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                    for (case in cases) {
                        WeaveButton(
                            text = "Saving the draft",
                            onClick = {},
                            modifier = Modifier.testTag(case.tag),
                            loading = loading,
                            icon = if (case.leading) Weave.icons.add else null,
                            size = case.size,
                            trailingIcon = if (case.trailing) Weave.icons.forward else null,
                        )
                    }
                }
            }
        }
        val rest = cases.associate { it.tag to compose.onNodeWithTag(it.tag).getBoundsInRoot().width }
        compose.runOnIdle { loading = true }
        for (case in cases) {
            assertEquals("${case.tag} while loading", rest[case.tag], compose.onNodeWithTag(case.tag).getBoundsInRoot().width)
        }
        compose.runOnIdle { loading = false }
        for (case in cases) {
            assertEquals("${case.tag} once it is done", rest[case.tag], compose.onNodeWithTag(case.tag).getBoundsInRoot().width)
        }
    }

    /** While loading the label is still the node's text, said once, with "Loading" after it, and taps are ignored. */
    @Test
    fun loadingSaysTheLabelOnceWithItsStateAndIsDisabled() {
        var taps = 0
        var view: View? = null
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                view = LocalView.current
                WeaveButton("Save", { taps++ }, Modifier.testTag("save"), loading = true)
            }
        }
        val node = compose.onNodeWithTag("save").fetchSemanticsNode()
        val text = node.config.getOrNull(SemanticsProperties.Text).orEmpty().joinToString(" ") { it.text }
        assertEquals("the label is said once", "Save", text)
        assertNull("no description repeats it", node.config.getOrNull(SemanticsProperties.ContentDescription))
        assertEquals("the state follows the label", "Loading", node.config.getOrNull(SemanticsProperties.StateDescription))
        assertTrue("announced disabled", node.config.contains(SemanticsProperties.Disabled))
        // The platform's own node agrees, which is what a screen reader reads.
        val info = nodeInfo(view, "save")
        assertFalse("the platform node is disabled", info.isEnabled)
        assertEquals("Loading", info.stateDescription?.toString())
        compose.onNodeWithTag("save").performClick()
        assertEquals("a loading button takes no tap", 0, taps)
    }

    /** An icon that comes or goes slides the label aside; the button never jumps to its new width. */
    @Test
    fun anIconComesAndGoesWithoutAJump() {
        var icon by mutableStateOf<ImageVector?>(null)
        compose.setContent { NorthstarTheme(reduceMotion = false) { WeaveButton("Copy", {}, Modifier.testTag("b"), icon = icon) } }
        fun width() = compose.onNodeWithTag("b").fetchSemanticsNode().size.width
        compose.waitForIdle()
        val before = width()
        compose.mainClock.autoAdvance = false
        compose.runOnIdle { icon = WeaveIcons.Default.check }
        Snapshot.sendApplyNotifications()
        val widths = List(60) { compose.mainClock.advanceTimeByFrame(); width() }
        assertTrue("it grew: $before to ${widths.last()}", widths.last() > before)
        assertTrue("in steps, not at once: $widths", widths.toSet().size > 4)
    }

    /**
     * A label with no room ends in an ellipsis and the icons stay where they are: the leading one at the start, the
     * trailing one inside the end edge, both drawn.
     */
    @Test
    fun aLongLabelEllipsizesAndKeepsBothIconsInside() {
        var ink = 0.dp
        var inset = 0.dp
        var gap = 0.dp
        compose.setContent {
            NorthstarTheme(mode = NorthstarMode.GeistLight, reduceMotion = true) {
                ink = Weave.size.iconSm
                inset = Weave.space.space5
                gap = Weave.space.space2
                Box(Modifier.width(NARROW).background(Weave.colors.background).testTag("page")) {
                    WeaveButton(
                        "Continue to the next step of this long form",
                        {},
                        Modifier.fillMaxWidth().testTag("long"),
                        kind = WeaveButtonKind.Secondary,
                        icon = Weave.icons.add,
                        trailingIcon = Weave.icons.forward,
                    )
                }
            }
        }
        val text = textLayout("long")
        assertTrue("the label ends in an ellipsis", text.isLineEllipsized(0))
        val page = compose.onNodeWithTag("page").captureToImage().toPixelMap()
        val trailing = drawnInk(page, from = NARROW - inset - ink, to = NARROW - inset)
        val leading = drawnInk(page, from = inset, to = inset + ink)
        assertTrue("the leading icon is drawn ($leading dark pixels)", leading > 20)
        assertTrue("the trailing icon is drawn ($trailing dark pixels)", trailing > 20)
        // The label stops before the trailing icon: the gap between them is the two spaces the layout keeps free.
        val between = drawnInk(page, from = NARROW - inset - ink - gap, to = NARROW - inset - ink)
        assertEquals("nothing is drawn in the gap before the trailing icon", 0, between)
    }

    /**
     * At 200 % text the button grows to the room its label needs instead of cutting it: the label keeps its full
     * height and its one line, and the button is at least that tall.
     */
    @Test
    fun atTwoHundredPercentTextTheLabelHasTheRoomItNeeds() {
        compose.setContent {
            val density = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                NorthstarTheme(reduceMotion = true) {
                    Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space4)) {
                        WeaveButton("Save changes", {}, Modifier.testTag("medium"))
                        WeaveButton("Save changes", {}, Modifier.testTag("large"), size = WeaveButtonSize.Large)
                        WeaveButton("Save", {}, Modifier.testTag("small"), size = WeaveButtonSize.Small)
                    }
                }
            }
        }
        for (tag in listOf("medium", "large", "small")) {
            val text = textLayout(tag)
            val button = compose.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode()
            assertFalse("$tag cuts nothing off", text.isLineEllipsized(0))
            assertEquals("$tag keeps one line", 1, text.lineCount)
            assertTrue("$tag is at least as tall as its label", button.size.height >= text.size.height)
        }
    }
    /** Every state the catalog shows passes the accessibility audit: named once, sized for a finger, nothing clipped. */
    @Test
    fun everyStatePassesTheAccessibilityAudit() {
        compose.setWeaveContent {
            Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space4)) {
                WeaveButton("Save", {})
                WeaveButton("Cancel", {}, kind = WeaveButtonKind.Text)
                WeaveButton("Disabled", {}, enabled = false)
                WeaveButton("Saving", {}, loading = true, icon = Weave.icons.add, trailingIcon = Weave.icons.forward)
                WeaveButton("Saving", {}, loading = true)
                WeaveButton("Small", {}, size = WeaveButtonSize.Small)
                WeaveButton("Large action", {}, size = WeaveButtonSize.Large, trailingIcon = Weave.icons.forward)
            }
        }
        compose.assertWeaveA11y()
    }

    /** Reduce motion takes nothing away from the rule: the button is as wide on every frame as it was at rest. */
    @Test
    fun withReduceMotionTheLoadingButtonIsStillAtOnce() {
        var loading by mutableStateOf(false)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveButton("Save", {}, Modifier.testTag("save"), loading = loading, icon = Weave.icons.add, trailingIcon = Weave.icons.forward)
            }
        }
        repeat(2) { compose.mainClock.advanceTimeByFrame() }
        val rest = compose.onNodeWithTag("save").getBoundsInRoot().width
        compose.runOnIdle { loading = true }
        repeat(3) {
            compose.mainClock.advanceTimeByFrame()
            assertEquals("frame $it", rest, compose.onNodeWithTag("save").getBoundsInRoot().width)
        }
        assertTrue("disabled at once", compose.onNodeWithTag("save").fetchSemanticsNode().config.contains(SemanticsProperties.Disabled))
    }

    private data class Case(val size: WeaveButtonSize, val leading: Boolean, val trailing: Boolean, val tag: String)

    private fun textLayout(tag: String): TextLayoutResult {
        val node = compose.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode()
        val layouts = mutableListOf<TextLayoutResult>()
        // The text is the deepest node: walk to the one with a text layout.
        fun find(n: androidx.compose.ui.semantics.SemanticsNode): TextLayoutResult? {
            val action = n.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action
            if (action != null) {
                action(layouts)
                return layouts.lastOrNull()
            }
            for (child in n.children) find(child)?.let { return it }
            return null
        }
        return requireNotNull(find(node)) { "no text in $tag" }
    }

    private fun nodeInfo(view: View?, tag: String): AccessibilityNodeInfo {
        val node = compose.onNodeWithTag(tag).fetchSemanticsNode()
        val provider = requireNotNull(view?.accessibilityNodeProvider) { "the window has no accessibility provider" }
        return requireNotNull(provider.createAccessibilityNodeInfo(node.id)) { "the button node is not in the tree" }
    }

    /** Dark pixels in the columns [from] to [to), the ink of an icon or a word on the page's light ground. */
    private fun drawnInk(map: PixelMap, from: Dp, to: Dp): Int =
        (from.value.toInt() until to.value.toInt()).sumOf { x ->
            (0 until map.height).count { y -> map[x, y].luminance() < 0.5f && map[x, y].alpha > 0.5f }
        }

    private companion object {
        /** A column of pixels between a small button's edge and its label, past the corner. */
        const val INSIDE_THE_PADDING = 11

        /** The width a label is given when it cannot have all of it. */
        val NARROW = 200.dp
    }
}

/** The tag of the box whose picture a state snapshot captures. */
private const val STATE_TAG = "weave-state"

/**
 * One state group of a component, in every theme, mode and font scale, saved as
 * `src/test/snapshots/<folder>/<state>_<variant>.png`. `weaveSnapshot` gives each *name* a folder of its own, and a
 * component owns one folder, so a state's name goes in its file name instead.
 */
internal fun ComposeContentTestRule.weaveStateSnapshot(folder: String, state: String, content: @Composable () -> Unit) {
    var variant by mutableStateOf(weaveVariants(TestThemes.all).first())
    setContent {
        val density = LocalDensity.current
        CompositionLocalProvider(LocalDensity provides Density(density.density, variant.fontScale)) {
            WeaveTheme(variant.theme, mode = variant.mode, reduceMotion = true) {
                Box(Modifier.testTag(STATE_TAG).background(Weave.colors.background).padding(Weave.space.space4)) { content() }
            }
        }
    }
    for (next in weaveVariants(TestThemes.all)) {
        variant = next
        waitForIdle()
        onNodeWithTag(STATE_TAG).captureRoboImage("src/test/snapshots/$folder/${state}_${next.id}.png", roborazziOptions = WeaveRoborazziOptions)
    }
}

/**
 * The keyboard's focus on the node tagged [tag], in every theme and mode, saved as
 * `src/test/snapshots/<folder>/<state>_<theme>_<mode>_keyboard.png` — the same picture
 * `weaveKeyboardFocusSnapshot` takes, in the component's own folder.
 */
internal fun ComposeContentTestRule.weaveFocusSnapshot(folder: String, state: String, tag: String, content: @Composable () -> Unit) {
    var theme by mutableStateOf(TestThemes.all.first())
    var mode by mutableStateOf(TestThemes.all.first().defaultLight)
    setContent {
        val inputMode = LocalInputModeManager.current
        LaunchedEffect(inputMode) { inputMode.requestInputMode(InputMode.Keyboard) }
        WeaveTheme(theme, mode = mode, reduceMotion = true) {
            Box(Modifier.testTag(STATE_TAG).background(Weave.colors.background).padding(Weave.space.space4)) { content() }
        }
    }
    for (t in TestThemes.all) for (m in t.modes) {
        theme = t
        mode = m
        waitForIdle()
        onNodeWithTag(tag, useUnmergedTree = true).requestFocus()
        waitForIdle()
        onNodeWithTag(STATE_TAG).captureRoboImage("src/test/snapshots/$folder/${state}_${t.name}_${m.key}_keyboard.png", roborazziOptions = WeaveRoborazziOptions)
    }
}
