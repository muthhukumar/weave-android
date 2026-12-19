package com.muthukumar.weave.components

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.WeaveThemeDefinition
import com.muthukumar.weave.testing.WeaveTestWidth
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveKeyboardFocusSnapshot
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The bottom action bar: its slots, divider, stacking, insets, taps, focus and snapshots. */
@RunWith(RobolectricTestRunner::class)
class WeaveBottomActionBarTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    @Test
    fun bottomActionBar() = compose.weaveSnapshot("WeaveBottomActionBar", weaveVariants(TestThemes.all)) {
        WeaveBottomActionBar(
            leading = {
                Column {
                    WeaveText("Total", style = Weave.type.caption, color = Weave.colors.textSecondary)
                    WeaveAmountText(1_299_00, "INR")
                }
            },
            actions = { WeaveButton("Pay", onClick = {}) },
        )
    }

    @Test
    fun states() = compose.weaveSnapshot("WeaveBottomActionBar_states", weaveVariants(TestThemes.all)) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
            WeaveBottomActionBar(
                leading = {
                    Column {
                        WeaveText("Total", style = Weave.type.caption, color = Weave.colors.textSecondary)
                        WeaveAmountText(1_299_00, "INR")
                    }
                },
                actions = {
                    WeaveButton("Edit", {}, kind = WeaveButtonKind.Secondary)
                    WeaveButton("Pay", {})
                },
            )
            WeaveBottomActionBar(
                divider = false,
                leading = { WeaveText("Free delivery on orders over ₹499", style = Weave.type.callout, color = Weave.colors.textSecondary) },
                actions = { WeaveButton("Checkout", {}) },
            )
            WeaveBottomActionBar(actions = { WeaveButton("Save changes", {}) })
        }
    }

    @Test
    fun adaptive() = compose.weaveSnapshot(
        "WeaveBottomActionBar_adaptive",
        weaveVariants(TestThemes.all, fontScales = listOf(1f), widths = WeaveTestWidth.all),
    ) {
        WeaveBottomActionBar(
            leading = {
                Column {
                    WeaveText("Total", style = Weave.type.caption, color = Weave.colors.textSecondary)
                    WeaveAmountText(1_299_00, "INR")
                }
            },
            actions = { WeaveButton("Pay", onClick = {}) },
        )
    }

    @Test
    fun focus() = compose.weaveKeyboardFocusSnapshot("WeaveBottomActionBar_focus", "pay") {
        WeaveBottomActionBar(
            leading = { WeaveText("Total", Modifier.testTag("total")) },
            actions = { WeaveButton("Pay", {}, Modifier.testTag("pay")) },
        )
    }

    private fun bounds(tag: String): DpRect = compose.onNodeWithTag(tag).getBoundsInRoot()

    private fun textLayout(text: String): TextLayoutResult {
        val layouts = mutableListOf<TextLayoutResult>()
        val action = compose.onAllNodesWithText(text, useUnmergedTree = true).fetchSemanticsNodes().first()
            .config[SemanticsActions.GetTextLayoutResult]
        action.action?.invoke(layouts)
        return layouts.last()
    }

    @Test
    fun leadingSitsAtTheStartAndActionsAtTheEndWithGutterAndGround() {
        var gutter = 0.dp
        var bg = Color.Unspecified
        var divider = Color.Unspecified
        compose.setWeaveContent(reduceMotion = true) {
            gutter = Weave.space.screenGutter
            bg = Weave.colors.background
            divider = Weave.colors.divider
            WeaveBottomActionBar(
                modifier = Modifier.testTag("bar"),
                leading = { WeaveText("Total ₹1,299", Modifier.testTag("leading"), style = Weave.type.bodyStrong) },
                actions = { WeaveButton("Pay", {}, Modifier.testTag("pay")) },
            )
        }
        compose.waitForIdle()
        val bar = bounds("bar")
        val leading = bounds("leading")
        val pay = bounds("pay")
        assertEquals("the leading starts at the gutter", (bar.left + gutter).value, leading.left.value, 1.5f)
        assertEquals("the action ends at the gutter", (bar.right - gutter).value, pay.right.value, 1.5f)
        assertTrue("the leading is above the actions' bottom", leading.top >= bar.top)
        assertTrue("the action is inside the bar", pay.bottom <= bar.bottom + 0.5.dp && pay.top >= bar.top - 0.5.dp)
        val image = compose.onNodeWithTag("bar").captureToImage().toPixelMap()
        assertColor("the top line is the divider", divider, image[image.width / 2, 0])
        assertColor("the ground is the background", bg, image[image.width / 2, image.height - 1])
        compose.assertWeaveA11y()
    }

    @Test
    fun withoutLeadingActionsStandAtTheEnd() {
        var gutter = 0.dp
        var gap = 0.dp
        compose.setWeaveContent(reduceMotion = true) {
            gutter = Weave.space.screenGutter
            gap = Weave.space.space2
            WeaveBottomActionBar(
                modifier = Modifier.testTag("bar"),
                actions = {
                    WeaveButton("Edit", {}, Modifier.testTag("edit"), kind = WeaveButtonKind.Secondary)
                    WeaveButton("Share", {}, Modifier.testTag("share"))
                },
            )
        }
        compose.waitForIdle()
        val bar = bounds("bar")
        val edit = bounds("edit")
        val share = bounds("share")
        assertEquals("the last action ends at the gutter", (bar.right - gutter).value, share.right.value, 1.5f)
        assertEquals("the gap between buttons", (edit.right + gap).value, share.left.value, 1.5f)
        assertTrue("the actions are not stretched: ${edit.width}", edit.left > bar.left + gutter + 60.dp)
        assertEquals(edit.height.value, share.height.value, 0.5f)
        assertTrue(edit.bottom <= bar.bottom + 0.5.dp && share.bottom <= bar.bottom + 0.5.dp)
    }

    @Test
    fun oneActionWithWeightFillsTheBar() {
        var gutter = 0.dp
        compose.setWeaveContent(reduceMotion = true) {
            gutter = Weave.space.screenGutter
            WeaveBottomActionBar(
                modifier = Modifier.testTag("bar"),
                actions = { WeaveButton("Continue", {}, Modifier.testTag("wide").weight(1f)) },
            )
        }
        compose.waitForIdle()
        val bar = bounds("bar")
        val wide = bounds("wide")
        assertEquals("left edge at the gutter", (bar.left + gutter).value, wide.left.value, 1.5f)
        assertEquals("right edge at the gutter", (bar.right - gutter).value, wide.right.value, 1.5f)
        assertTrue("the weighted button fills the bar: ${wide.width} in ${bar.width}", wide.width > bar.width * 0.9f)
    }

    @Test
    fun atTwoHundredPercentOnNarrowWidthButtonsMoveToTheirOwnRow() {
        var theme by mutableStateOf<WeaveThemeDefinition>(TestThemes.default)
        compose.setContent {
            WeaveTheme(theme, mode = theme.defaultLight, reduceMotion = true) {
                val density = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(density.density, 2f)) {
                    Box(Modifier.width(320.dp).testTag("box")) {
                        WeaveBottomActionBar(
                            modifier = Modifier.testTag("bar"),
                            leading = {
                                Column(Modifier.testTag("leading")) {
                                    WeaveText("Total", style = Weave.type.caption, color = Weave.colors.textSecondary)
                                    WeaveAmountText(12_499_00, "INR")
                                }
                            },
                            actions = {
                                WeaveButton("Cancel", {}, Modifier.testTag("edit"), kind = WeaveButtonKind.Secondary)
                                WeaveButton("Pay", {}, Modifier.testTag("pay"))
                            },
                        )
                    }
                }
            }
        }
        for (t in TestThemes.all) {
            theme = t
            compose.waitForIdle()
            val box = bounds("box")
            val bar = bounds("bar")
            val leading = bounds("leading")
            val edit = bounds("edit")
            val pay = bounds("pay")
            assertTrue("${t.name}: the bar fits the box", bar.right <= box.right + 0.5.dp && bar.left >= box.left - 0.5.dp)
            assertTrue("${t.name}: the leading is whole inside the bar", leading.right <= bar.right + 0.5.dp && leading.left >= bar.left - 0.5.dp)
            assertTrue("${t.name}: the buttons are on their own row", edit.top >= leading.bottom - 0.5.dp && pay.top >= leading.bottom - 0.5.dp)
            assertEquals("${t.name}: the two buttons share a row", edit.top.value, pay.top.value, 1f)
            assertTrue("${t.name}: the short button is whole", edit.right <= bar.right + 0.5.dp && edit.left >= bar.left - 0.5.dp)
            assertTrue("${t.name}: the primary button is whole", pay.right <= bar.right + 0.5.dp && pay.left >= bar.left - 0.5.dp)
            assertTrue("${t.name}: the two buttons do not overlap", edit.right <= pay.left + 0.5.dp || pay.right <= edit.left + 0.5.dp)
            assertTrue("${t.name}: nothing ended in an ellipsis", !textLayout("Pay").isLineEllipsized(0) && !textLayout("Cancel").isLineEllipsized(0))
            compose.assertWeaveA11y()
        }
    }

    @Test
    fun leadingWrapsWhileButtonsStayWhole() {
        val long = "Standard delivery to Anna Nagar, Chennai 600040, Tamil Nadu, India"
        var gutter = 0.dp
        compose.setWeaveContent(reduceMotion = true) {
            gutter = Weave.space.screenGutter
            WeaveBottomActionBar(
                modifier = Modifier.testTag("bar"),
                leading = { WeaveText(long, Modifier.testTag("leading"), style = Weave.type.callout) },
                actions = { WeaveButton("Pay", {}, Modifier.testTag("pay")) },
            )
        }
        compose.waitForIdle()
        val bar = bounds("bar")
        val leading = bounds("leading")
        val pay = bounds("pay")
        val layout = textLayout(long)
        assertTrue("the leading wrapped: ${layout.lineCount} lines", layout.lineCount > 1)
        assertTrue("the leading does not overlap the button", leading.right <= pay.left + 0.5.dp)
        assertTrue("the button is inside the bar", pay.right <= bar.right + 0.5.dp && pay.left >= bar.left - 0.5.dp)
        val payLayout = textLayout("Pay")
        assertTrue("the button label is whole", !payLayout.isLineEllipsized(0) && payLayout.lineCount == 1)
        assertTrue("the button is not squeezed", pay.width >= 48.dp)
        assertEquals("the leading starts at the gutter", (bar.left + gutter).value, leading.left.value, 1.5f)
        assertEquals("the button ends at the gutter", (bar.right - gutter).value, pay.right.value, 1.5f)
    }

    @Test
    fun wideContentIsCappedAndCentredWhileGroundSpansTheWindow() {
        var gutter = 0.dp
        var maxContent = 0.dp
        var bg = Color.Unspecified
        compose.setWeaveContent(window = WeaveTestWidth.Tablet, reduceMotion = true) {
            gutter = Weave.space.screenGutter
            maxContent = Weave.size.contentMaxWidth
            bg = Weave.colors.background
            WeaveBottomActionBar(
                modifier = Modifier.testTag("bar"),
                leading = { WeaveText("Total ₹1,299", Modifier.testTag("leading"), style = Weave.type.bodyStrong) },
                actions = { WeaveButton("Pay", {}, Modifier.testTag("pay")) },
            )
        }
        compose.waitForIdle()
        val bar = bounds("bar")
        val leading = bounds("leading")
        val pay = bounds("pay")
        val window = bar.width.value
        assertTrue("the window is wide: $window", window > 1000f)
        val contentStart = (window - maxContent.value) / 2
        assertEquals("the leading starts at the centred content edge", contentStart + gutter.value, leading.left.value, 2f)
        assertEquals("the action ends at the centred content edge", window - contentStart - gutter.value, pay.right.value, 2f)
        val image = compose.onNodeWithTag("bar").captureToImage().toPixelMap()
        assertColor("the ground reaches the window edge", bg, image[4, image.height - 1])
    }

    @Test
    fun dividerTakesNoRoomWhenOffAndAnimatesWhenToggled() {
        var divider by mutableStateOf(true)
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = false) {
            WeaveBottomActionBar(
                modifier = Modifier.testTag("bar"),
                divider = divider,
                leading = { WeaveText("Total") },
                actions = { WeaveButton("Pay", {}) },
            )
        }
        repeat(2) { compose.mainClock.advanceTimeByFrame() }
        val onHeight = bounds("bar").height.value
        assertTrue("the bar is drawn", onHeight > 40f)
        divider = false
        Snapshot.sendApplyNotifications()
        val heights = mutableListOf<Float>()
        val lineColors = mutableSetOf<Color>()
        repeat(60) {
            compose.mainClock.advanceTimeByFrame()
            heights += bounds("bar").height.value
            val image = compose.onNodeWithTag("bar").captureToImage().toPixelMap()
            lineColors += image[image.width / 2, 0]
        }
        assertTrue("the divider fades with motion: ${lineColors.size} colours", lineColors.size > 4)
        val offHeight = heights.last()
        assertTrue("the divider took no room", onHeight - offHeight > 0.4f && onHeight - offHeight < 1.6f)
        compose.mainClock.advanceTimeBy(1_500)
        assertEquals(offHeight, bounds("bar").height.value, 0.5f)
        divider = true
        Snapshot.sendApplyNotifications()
        val comingColors = mutableSetOf<Color>()
        repeat(60) {
            compose.mainClock.advanceTimeByFrame()
            val image = compose.onNodeWithTag("bar").captureToImage().toPixelMap()
            comingColors += image[image.width / 2, 0]
        }
        assertTrue("the divider comes back with motion: ${comingColors.size} colours", comingColors.size > 4)
        assertEquals("and settles at its full height", onHeight, bounds("bar").height.value, 0.5f)
    }

    @Test
    fun withReduceMotionTheDividerLeavesTheLayoutAtOnce() {
        var divider by mutableStateOf(true)
        var onePixel = 0.dp
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = true) {
            onePixel = with(LocalDensity.current) { 1.toDp() }
            WeaveBottomActionBar(
                modifier = Modifier.testTag("bar"),
                divider = divider,
                leading = { WeaveText("Total") },
                actions = { WeaveButton("Pay", {}) },
            )
        }
        repeat(2) { compose.mainClock.advanceTimeByFrame() }
        val onHeight = bounds("bar").height.value
        divider = false
        Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeByFrame()
        val afterOneFrame = bounds("bar").height.value
        assertEquals("the end state is reached without animation frames", onHeight - onePixel.value, afterOneFrame, 0.5f)
        val heights = List(20) {
            compose.mainClock.advanceTimeByFrame()
            bounds("bar").height.value
        }
        assertEquals("no animated height frames: ${heights.distinct()}", 1, heights.distinct().size)
        compose.mainClock.advanceTimeBy(500)
        assertEquals("the line is gone", onHeight - onePixel.value, bounds("bar").height.value, 0.5f)
    }

    @Test
    fun tapsOnEmptyAreasDoNotReachTheListBehind() {
        var behind = 0
        var pay = 0
        compose.setWeaveContent(reduceMotion = true) {
            Box(Modifier.fillMaxSize()) {
                WeaveButton("Behind", { behind++ }, Modifier.matchParentSize())
                WeaveBottomActionBar(
                    modifier = Modifier.align(Alignment.BottomCenter).testTag("bar"),
                    leading = { WeaveText("Total") },
                    actions = { WeaveButton("Pay", { pay++ }, Modifier.testTag("pay")) },
                )
            }
        }
        compose.waitForIdle()
        compose.onNodeWithTag("bar").performTouchInput { click(Offset(width - 2f, centerY)) }
        compose.waitForIdle()
        compose.onNodeWithTag("bar").performTouchInput { click(Offset(width / 2f, centerY)) }
        compose.waitForIdle()
        assertEquals("taps on the bar's empty areas stay there", 0, behind)
        compose.onNodeWithTag("pay").performTouchInput { click(center) }
        compose.waitForIdle()
        assertEquals("the action still works", 1, pay)
        assertEquals(behind, 0)
        compose.assertWeaveA11y()
    }

    @Test
    fun rightToLeftMirrorsLeadingAndActions() {
        var rtl by mutableStateOf(false)
        var gutter = 0.dp
        compose.setWeaveContent(reduceMotion = true) {
            gutter = Weave.space.screenGutter
            CompositionLocalProvider(LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr) {
                WeaveBottomActionBar(
                    modifier = Modifier.testTag("bar"),
                    leading = { WeaveText("Total", Modifier.testTag("leading")) },
                    actions = { WeaveButton("Pay", {}, Modifier.testTag("pay")) },
                )
            }
        }
        compose.waitForIdle()
        val barLtr = bounds("bar")
        val leadingLtr = bounds("leading")
        val payLtr = bounds("pay")
        assertEquals((barLtr.left + gutter).value, leadingLtr.left.value, 1.5f)
        assertEquals((barLtr.right - gutter).value, payLtr.right.value, 1.5f)
        rtl = true
        compose.waitForIdle()
        val barRtl = bounds("bar")
        val leadingRtl = bounds("leading")
        val payRtl = bounds("pay")
        assertEquals("in RTL the leading mirrors to the end", (barRtl.right - gutter).value, leadingRtl.right.value, 1.5f)
        assertEquals("in RTL the action mirrors to the start", (barRtl.left + gutter).value, payRtl.left.value, 1.5f)
        assertEquals("the leading keeps its width", leadingLtr.width.value, leadingRtl.width.value, 1f)
        assertEquals("the action keeps its width", payLtr.width.value, payRtl.width.value, 1f)
    }

    @Test
    fun rightToLeftMirrorsTheStackedRows() {
        var scale by mutableStateOf(1f)
        var rtl by mutableStateOf(false)
        var gutter = 0.dp
        compose.setWeaveContent(reduceMotion = true) {
            gutter = Weave.space.screenGutter
            val density = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides Density(density.density, scale),
                LocalLayoutDirection provides if (rtl) LayoutDirection.Rtl else LayoutDirection.Ltr,
            ) {
                Box(Modifier.width(320.dp)) {
                    WeaveBottomActionBar(
                        modifier = Modifier.testTag("bar"),
                        leading = {
                            Column(Modifier.testTag("leading")) {
                                WeaveText("Total", style = Weave.type.caption)
                                WeaveAmountText(12_499_00, "INR")
                            }
                        },
                        actions = {
                            WeaveButton("Cancel", {}, Modifier.testTag("edit"), kind = WeaveButtonKind.Secondary)
                            WeaveButton("Pay", {}, Modifier.testTag("pay"))
                        },
                    )
                }
            }
        }
        compose.waitForIdle()
        val box = compose.onNodeWithTag("bar").getBoundsInRoot()
        scale = 2f
        rtl = true
        compose.waitForIdle()
        val bar = bounds("bar")
        val leading = bounds("leading")
        val edit = bounds("edit")
        val pay = bounds("pay")
        assertTrue("stacked in RTL: buttons below the leading", edit.top >= leading.bottom - 0.5.dp && pay.top >= leading.bottom - 0.5.dp)
        assertEquals("RTL stacked leading ends at the start gutter", (bar.right - gutter).value, leading.right.value, 1.5f)
        assertTrue("RTL buttons stay inside", edit.left >= bar.left - 0.5.dp && pay.right <= bar.right + 0.5.dp)
        assertTrue("RTL mirrors the button order", edit.left >= pay.right - 0.5.dp)
        assertEquals(box.width.value, bar.width.value, 1f)
    }

    @Test
    fun intrinsicHeightMatchesWhenAParentAsksForItsSize() {
        var scale by mutableStateOf(1f)
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                val density = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(density.density, scale)) {
                    Column(Modifier.width(320.dp)) {
                        WeaveBottomActionBar(
                            modifier = Modifier.testTag("plain"),
                            leading = {
                                Column {
                                    WeaveText("Total", style = Weave.type.caption)
                                    WeaveAmountText(12_499_00, "INR")
                                }
                            },
                            actions = {
                                WeaveButton("Cancel", {}, kind = WeaveButtonKind.Secondary)
                                WeaveButton("Pay", {})
                            },
                        )
                        Row(Modifier.height(IntrinsicSize.Min).testTag("intrinsic")) {
                            WeaveBottomActionBar(
                                leading = {
                                    Column {
                                        WeaveText("Total", style = Weave.type.caption)
                                        WeaveAmountText(12_499_00, "INR")
                                    }
                                },
                                actions = {
                                    WeaveButton("Cancel", {}, kind = WeaveButtonKind.Secondary)
                                    WeaveButton("Pay", {})
                                },
                            )
                        }
                    }
                }
            }
        }
        for (fontScale in listOf(1f, 2f)) {
            scale = fontScale
            compose.waitForIdle()
            val plain = compose.onNodeWithTag("plain").getBoundsInRoot().height
            val intrinsic = compose.onNodeWithTag("intrinsic").getBoundsInRoot().height
            assertTrue("scale $fontScale: the bar is drawn", plain > 40.dp)
            assertEquals("scale $fontScale: same height in an intrinsic parent", plain.value, intrinsic.value, 1f)
        }
    }

    @Test
    fun insetsSitAboveNavigationAndKeyboardWithoutAddingThem() {
        var screenBottom = 0.dp
        var density = 1f
        compose.setWeaveContent(reduceMotion = true) {
            density = LocalDensity.current.density
            Box(Modifier.fillMaxSize().testTag("screen")) {
                WeaveBottomActionBar(
                    modifier = Modifier.align(Alignment.BottomCenter).testTag("bar"),
                    leading = { WeaveText("Total") },
                    actions = { WeaveButton("Pay", {}, Modifier.testTag("pay")) },
                )
            }
        }
        compose.waitForIdle()
        screenBottom = bounds("screen").bottom
        val rest = bounds("pay").bottom
        assertEquals("the bar ground reaches the screen edge", screenBottom.value, bounds("bar").bottom.value, 1f)

        fun dpPx(value: Int) = (value * density).toInt()
        dispatchInsets(WindowInsetsCompat.Builder().setInsets(navigationBarsType, Insets.of(0, 0, 0, dpPx(24))).setVisible(navigationBarsType, true).build())
        val aboveNav = bounds("pay").bottom
        assertEquals("the content sits above the navigation bar", 24f, (rest - aboveNav).value, 1.5f)
        assertEquals("the ground still reaches the screen edge", screenBottom.value, bounds("bar").bottom.value, 1f)

        dispatchInsets(
            WindowInsetsCompat.Builder()
                .setInsets(navigationBarsType, Insets.of(0, 0, 0, dpPx(24))).setVisible(navigationBarsType, true)
                .setInsets(imeType, Insets.of(0, 0, 0, dpPx(300))).setVisible(imeType, true)
                .build(),
        )
        val aboveIme = bounds("pay").bottom
        assertEquals("the keyboard and navigation bar insets do not add up", 300f, (rest - aboveIme).value, 1.5f)
        assertEquals("the ground still reaches the screen edge", screenBottom.value, bounds("bar").bottom.value, 1f)

        dispatchInsets(WindowInsetsCompat.Builder().setInsets(navigationBarsType, Insets.of(0, 0, 0, dpPx(24))).setVisible(navigationBarsType, true).build())
        assertEquals("the keyboard closing returns the bar", aboveNav.value, bounds("pay").bottom.value, 1.5f)
    }

    @Test
    fun insideScaffoldBottomSlotNothingIsDoubled() {
        var gap = 0.dp
        var density = 1f
        compose.setWeaveContent(reduceMotion = true) {
            density = LocalDensity.current.density
            gap = Weave.space.space4
            WeaveScaffold(
                modifier = Modifier.testTag("screen"),
                bottomBar = {
                    WeaveBottomActionBar(
                        modifier = Modifier.testTag("bar"),
                        leading = { WeaveText("Total") },
                        actions = { WeaveButton("Pay", {}, Modifier.testTag("pay")) },
                    )
                },
                floatingAction = { WeaveFab(Weave.icons.add, "New", {}, Modifier.testTag("fab")) },
            ) { WeaveText("Content") }
        }
        compose.waitForIdle()
        val screen = bounds("screen")
        val restPay = bounds("pay").bottom
        val restGap = (bounds("bar").top - bounds("fab").bottom).value
        dispatchInsets(WindowInsetsCompat.Builder().setInsets(navigationBarsType, Insets.of(0, 0, 0, (24 * density).toInt())).setVisible(navigationBarsType, true).build())
        val pay = bounds("pay").bottom
        val fabGap = (bounds("bar").top - bounds("fab").bottom).value
        assertEquals("the bottom inset is counted once", 24f, (restPay - pay).value, 1.5f)
        assertEquals("the scaffold does not add the bar's inset to what floats over it", restGap, fabGap, 1.5f)
        assertEquals(gap.value, fabGap, 1.5f)
        assertEquals("the bar still reaches the screen edge", screen.bottom.value, bounds("bar").bottom.value, 1f)
    }

    @Test
    fun sideBarAndCutoutInsetTheContentButNotTheGround() {
        var gutter = 0.dp
        var bg = Color.Unspecified
        var screenRight = 0.dp
        var density = 1f
        compose.setWeaveContent(reduceMotion = true) {
            density = LocalDensity.current.density
            gutter = Weave.space.screenGutter
            bg = Weave.colors.background
            WeaveBottomActionBar(
                modifier = Modifier.testTag("bar"),
                leading = { WeaveText("Total", Modifier.testTag("leading")) },
                actions = { WeaveButton("Pay", {}, Modifier.testTag("pay")) },
            )
        }
        compose.waitForIdle()
        val screen = bounds("bar")
        screenRight = screen.right
        fun dpPx(value: Int) = (value * density).toInt()
        dispatchInsets(
            WindowInsetsCompat.Builder()
                .setInsets(systemBarsType, Insets.of(dpPx(32), 0, dpPx(24), dpPx(20))).setVisible(systemBarsType, true)
                .setInsets(cutoutType, Insets.of(dpPx(40), 0, 0, 0)).setVisible(cutoutType, true)
                .build(),
        )
        val bar = bounds("bar")
        val leading = bounds("leading")
        val pay = bounds("pay")
        assertEquals("the ground spans the full width", 0f, bar.left.value, 1f)
        assertEquals("and reaches the end edge", screenRight.value, bar.right.value, 1f)
        assertTrue("the cutout insets the leading: ${leading.left}", leading.left.value >= 40f + gutter.value - 1.5f)
        assertTrue("the side bar insets the action: ${pay.right}", pay.right.value <= screenRight.value - 24f - gutter.value + 1.5f)
        val image = compose.onNodeWithTag("bar").captureToImage().toPixelMap()
        assertColor("the ground reaches under the cutout", bg, image[3, image.height - 2])
    }

    @Test
    fun allStatesPassTheAccessibilityRules() {
        compose.setWeaveContent(reduceMotion = true) {
            Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                WeaveBottomActionBar(
                    leading = {
                        Column {
                            WeaveText("Total", style = Weave.type.caption, color = Weave.colors.textSecondary)
                            WeaveAmountText(1_299_00, "INR")
                        }
                    },
                    actions = {
                        WeaveButton("Edit", {}, kind = WeaveButtonKind.Secondary)
                        WeaveButton("Pay", {})
                    },
                )
                WeaveBottomActionBar(divider = false, actions = { WeaveButton("Save changes", {}) })
                WeaveButton("Disabled pay", {}, enabled = false)
            }
        }
        compose.assertWeaveA11y()
    }

    @Test
    fun nothingMovesWhenTheBarFirstAppears() {
        var dividerColor = Color.Unspecified
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = false) {
            dividerColor = Weave.colors.divider
            WeaveBottomActionBar(
                modifier = Modifier.testTag("bar"),
                leading = { WeaveText("Total", Modifier.testTag("leading")) },
                actions = { WeaveButton("Pay", {}, Modifier.testTag("pay")) },
            )
        }
        val heights = mutableListOf<Float>()
        val leadings = mutableListOf<Float>()
        val pays = mutableListOf<Float>()
        val images = mutableSetOf<Int>()
        repeat(12) {
            compose.mainClock.advanceTimeByFrame()
            heights += bounds("bar").height.value
            leadings += bounds("leading").left.value
            pays += bounds("pay").left.value
            val map = compose.onNodeWithTag("bar").captureToImage().toPixelMap()
            if (images.isEmpty()) assertColor("the divider is there on the first frame", dividerColor, map[map.width / 2, 0])
            var hash = 1
            for (y in 0 until map.height step 3) for (x in 0 until map.width step 3) hash = 31 * hash + map[x, y].toArgb()
            images += hash
        }
        assertEquals("the bar height never moved: $heights", 1, heights.distinct().size)
        assertTrue("the bar is drawn", heights.first() > 40f)
        assertEquals("the leading never moved: $leadings", 1, leadings.distinct().size)
        assertEquals("the action never moved: $pays", 1, pays.distinct().size)
        assertEquals("the divider did not fade in on appearance: ${images.size}", 1, images.size)
    }

    @Test
    fun theCallersModifierIsOnTheOutermostElement() {
        compose.setWeaveContent(reduceMotion = true) {
            WeaveBottomActionBar(
                modifier = Modifier.width(280.dp).testTag("bar"),
                leading = { WeaveText("Total", Modifier.testTag("leading")) },
                actions = { WeaveButton("Pay", {}, Modifier.testTag("pay")) },
            )
        }
        compose.waitForIdle()
        val bar = bounds("bar")
        assertEquals(280f, bar.width.value, 2f)
        assertTrue("the content follows the bar's width", bounds("pay").right <= bar.right + 0.5.dp)
    }

    @Test
    fun mediumWindowCapsTheContentToo() {
        var gutter = 0.dp
        var maxContent = 0.dp
        compose.setWeaveContent(window = WeaveTestWidth.Foldable, reduceMotion = true) {
            gutter = Weave.space.screenGutter
            maxContent = Weave.size.contentMaxWidth
            WeaveBottomActionBar(
                modifier = Modifier.testTag("bar"),
                leading = { WeaveText("Total ₹1,299", Modifier.testTag("leading"), style = Weave.type.bodyStrong) },
                actions = { WeaveButton("Pay", {}, Modifier.testTag("pay")) },
            )
        }
        compose.waitForIdle()
        val bar = bounds("bar")
        val width = bar.width.value
        val contentStart = (width - maxContent.value) / 2
        assertEquals("the leading starts at the centred content edge", contentStart + gutter.value, bounds("leading").left.value, 2f)
        assertEquals("the action ends at the centred content edge", width - contentStart - gutter.value, bounds("pay").right.value, 2f)
    }

    @Test
    fun dividerToggleInterruptedTwiceStillEndsAtTheRightState() {
        var divider by mutableStateOf(true)
        compose.mainClock.autoAdvance = false
        compose.setWeaveContent(reduceMotion = false) {
            WeaveBottomActionBar(
                modifier = Modifier.testTag("bar"),
                divider = divider,
                leading = { WeaveText("Total") },
                actions = { WeaveButton("Pay", {}) },
            )
        }
        repeat(2) { compose.mainClock.advanceTimeByFrame() }
        val onHeight = bounds("bar").height.value
        divider = false; Snapshot.sendApplyNotifications()
        repeat(2) { compose.mainClock.advanceTimeByFrame() }
        divider = true; Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeByFrame()
        divider = false; Snapshot.sendApplyNotifications()
        repeat(2) { compose.mainClock.advanceTimeByFrame() }
        divider = true; Snapshot.sendApplyNotifications()
        repeat(60) { compose.mainClock.advanceTimeByFrame() }
        assertEquals("interrupted toggles end shown", onHeight, bounds("bar").height.value, 0.5f)
        divider = false; Snapshot.sendApplyNotifications()
        repeat(60) { compose.mainClock.advanceTimeByFrame() }
        assertTrue("and still fade out afterwards", bounds("bar").height.value < onHeight)
    }

    @Test
    fun tamilAndHindiLeadingFitsWhole() {
        compose.setWeaveContent(reduceMotion = true) {
            Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                WeaveBottomActionBar(
                    leading = { WeaveText("மொத்தம்", Modifier.testTag("tamil"), style = Weave.type.bodyStrong) },
                    actions = { WeaveButton("Pay", {}) },
                )
                WeaveBottomActionBar(
                    leading = { WeaveText("कुल राशि", Modifier.testTag("hindi"), style = Weave.type.bodyStrong) },
                    actions = { WeaveButton("Pay", {}) },
                )
            }
        }
        compose.waitForIdle()
        for ((tag, word) in listOf("tamil" to "மொத்தம்", "hindi" to "कुल राशि")) {
            val layout = textLayout(word)
            assertEquals("$word is on one line", 1, layout.lineCount)
            assertTrue("$word is not cut", !layout.isLineEllipsized(0) && bounds(tag).width > 0.dp)
        }
        compose.assertWeaveA11y()
    }

    @Test
    fun payTakesKeyboardFocusInKeyboardMode() {
        var inputMode: InputModeManager? = null
        compose.setWeaveContent(reduceMotion = true) {
            inputMode = LocalInputModeManager.current
            WeaveBottomActionBar(
                leading = { WeaveText("Total") },
                actions = { WeaveButton("Pay", {}, Modifier.testTag("pay")) },
            )
        }
        compose.waitForIdle()
        compose.runOnIdle { inputMode!!.requestInputMode(InputMode.Keyboard) }
        compose.waitForIdle()
        compose.onNodeWithTag("pay").requestFocus()
        compose.waitForIdle()
        assertTrue(
            "the action takes keyboard focus",
            compose.onNodeWithTag("pay").fetchSemanticsNode().config.getOrNull(SemanticsProperties.Focused) == true,
        )
    }

    private fun dispatchInsets(insets: WindowInsetsCompat) {
        compose.runOnUiThread { ViewCompat.dispatchApplyWindowInsets(compose.activity.window.decorView, insets) }
        compose.waitForIdle()
    }

    private fun assertColor(message: String, expected: Color, actual: Color) {
        assertTrue(
            "$message: expected $expected, got $actual",
            kotlin.math.abs(expected.red - actual.red) < 0.03f &&
                kotlin.math.abs(expected.green - actual.green) < 0.03f &&
                kotlin.math.abs(expected.blue - actual.blue) < 0.03f,
        )
    }

    private companion object {
        val navigationBarsType = WindowInsetsCompat.Type.navigationBars()
        val systemBarsType = WindowInsetsCompat.Type.systemBars()
        val imeType = WindowInsetsCompat.Type.ime()
        val cutoutType = WindowInsetsCompat.Type.displayCutout()
    }

    @Test
    fun twoLongButtonsAt200PercentOn320dpWrapWholeInsteadOfSqueezingTheLast() {
        compose.setWeaveContent {
            CompositionLocalProvider(LocalDensity provides Density(1f, 2f)) {
                Box(Modifier.width(320.dp)) {
                    WeaveBottomActionBar {
                        WeaveButton("Cancel order", {}, kind = WeaveButtonKind.Secondary)
                        WeaveButton("Confirm order", {})
                    }
                }
            }
        }
        val (cancel, confirm) = listOf("Cancel order", "Confirm order").map {
            compose.onNodeWithText(it, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot
        }
        assertTrue("both words whole: $cancel, $confirm", confirm.width > cancel.width && cancel.width > 120f)
        assertTrue("on two lines", confirm.top >= cancel.bottom)
        assertEquals("both at the end", cancel.right, confirm.right, 1f)
    }
}
