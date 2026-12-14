package com.muthukumar.weave.components

import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PixelMap
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.width
import com.muthukumar.weave.Weave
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

/** WeaveToggleButton: its two states, its changing label, its haptic, and what a screen reader hears. */
@RunWith(RobolectricTestRunner::class)
class WeaveToggleButtonTest {
    @get:Rule val compose = createComposeRule()

    private val played = mutableListOf<HapticFeedbackType>()
    private val recorder = object : HapticFeedback {
        override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
            played += hapticFeedbackType
        }
    }

    /** Shows [content] with a recorder for the haptics. */
    private fun show(reduceMotion: Boolean = false, content: @Composable () -> Unit) = compose.setContent {
        CompositionLocalProvider(LocalHapticFeedback provides recorder) {
            NorthstarTheme(reduceMotion = reduceMotion) { content() }
        }
    }

    /** Runs [act] and checks it played exactly [expected] (or nothing). */
    private fun plays(expected: HapticFeedbackType?, act: () -> Unit) {
        played.clear()
        act()
        compose.waitForIdle()
        assertEquals(if (expected == null) emptyList() else listOf(expected), played.toList())
    }

    @Test
    fun toggleButtons() = compose.weaveSnapshot("WeaveToggleButton", weaveVariants(TestThemes.all)) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                WeaveToggleButton("Follow", checked = false, onCheckedChange = {})
                WeaveToggleButton("Follow", checked = true, onCheckedChange = {}, checkedText = "Following")
            }
            WeaveToggleButton("Subscribe", checked = true, onCheckedChange = {}, checkedText = "Subscribed")
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                WeaveToggleButton("Save", checked = false, onCheckedChange = {}, icon = Weave.icons.bookmark)
                WeaveToggleButton("Save", checked = true, onCheckedChange = {}, checkedText = "Saved", icon = Weave.icons.bookmark, checkedIcon = Weave.icons.check)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                WeaveToggleButton("Follow", checked = false, onCheckedChange = {}, size = WeaveButtonSize.Small)
                WeaveToggleButton("Follow", checked = true, onCheckedChange = {}, checkedText = "Following", size = WeaveButtonSize.Small)
            }
            WeaveToggleButton("Join group", checked = true, onCheckedChange = {}, checkedText = "Joined", size = WeaveButtonSize.Large)
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                WeaveToggleButton("Follow", checked = false, onCheckedChange = {}, enabled = false)
                WeaveToggleButton("Follow", checked = true, onCheckedChange = {}, checkedText = "Following", enabled = false)
            }
        }
    }
    @Test
    fun toggleButtonFocus() = compose.weaveKeyboardFocusSnapshot("WeaveToggleButton_focus", "follow") {
        WeaveToggleButton("Follow", checked = false, onCheckedChange = {}, modifier = Modifier.testTag("follow"), checkedText = "Following")
    }

    /** The label is what it says, the toggle is a button that is on or off, and each change ticks once. */
    @Test
    fun itTurnsOnAndOffWithItsLabelAndHaptic() {
        var checked by mutableStateOf(false)
        var view: View? = null
        compose.setContent {
            CompositionLocalProvider(LocalHapticFeedback provides recorder) {
                NorthstarTheme(reduceMotion = false) {
                    view = LocalView.current
                    WeaveToggleButton("Follow", checked, { checked = it }, Modifier.testTag("follow"), checkedText = "Following")
                }
            }
        }
        val off = compose.onNodeWithTag("follow")
        off.assert(SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Button))
        off.assert(SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, ToggleableState.Off))
        assertEquals("Follow", textOf("follow"))
        assertNull("no state is described in words of our own", semantics("follow").getOrNull(SemanticsProperties.StateDescription))
        val offNode = nodeInfo(view, "follow")
        assertTrue("a screen reader gets a checkable control", offNode.isCheckable)
        assertFalse("and it is off", offNode.isChecked)

        plays(HapticFeedbackType.ToggleOn) { compose.onNodeWithTag("follow").performClick() }
        assertEquals("Following", textOf("follow"))
        compose.onNodeWithTag("follow").assert(SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, ToggleableState.On))
        assertTrue("and it is on", nodeInfo(view, "follow").isChecked)

        plays(HapticFeedbackType.ToggleOff) { compose.onNodeWithTag("follow").performClick() }
        assertEquals("Follow", textOf("follow"))
        assertFalse("off again", nodeInfo(view, "follow").isChecked)
    }

    /** Two taps in the middle of the label's cross-fade still leave it off: the state is the caller's, not the animation's. */
    @Test
    fun twoQuickTapsEndInTheRightState() {
        var checked by mutableStateOf(false)
        val seen = mutableListOf<Boolean>()
        show {
            WeaveToggleButton("Follow", checked, { seen += it; checked = it }, Modifier.testTag("follow"), checkedText = "Following")
        }
        compose.mainClock.autoAdvance = false
        repeat(2) { compose.mainClock.advanceTimeByFrame() }
        compose.onNodeWithTag("follow").performClick()
        compose.mainClock.advanceTimeByFrame()
        compose.onNodeWithTag("follow").performClick()
        repeat(4) { compose.mainClock.advanceTimeByFrame() }
        assertEquals(listOf(true, false), seen)
        compose.mainClock.advanceTimeBy(2_000)
        assertEquals("Follow", textOf("follow"))
        compose.onNodeWithTag("follow").assert(SemanticsMatcher.expectValue(SemanticsProperties.ToggleableState, ToggleableState.Off))
    }

    /** "Follow" becoming "Following" makes the button wider, and the wider word fits in it once it has arrived. */
    @Test
    fun aLongerCheckedLabelWidensTheButtonWithoutCuttingIt() {
        var checked by mutableStateOf(false)
        show {
            WeaveToggleButton("Follow", checked, { checked = it }, Modifier.testTag("follow"), checkedText = "Following")
        }
        val off = compose.onNodeWithTag("follow").getBoundsInRoot().width
        assertFalse("the off label is whole", textLayout("follow").isLineEllipsized(0))
        compose.onNodeWithTag("follow").performClick()
        compose.waitForIdle()
        val on = compose.onNodeWithTag("follow").getBoundsInRoot().width
        assertTrue("it grew, $off → $on", on > off)
        assertFalse("the on label is whole", textLayout("follow").isLineEllipsized(0))
        assertEquals("and the wider word has the width it asks for", "Following", textOf("follow"))
    }

    /** Going from the outlined look to the tonal one, the border leaves and the fill arrives on the same frames. */
    @Test
    fun theBorderAndTheFillCrossFadeTogether() {
        var checked by mutableStateOf(false)
        var border = Color.Unspecified
        var fill = Color.Unspecified
        var page = Color.Unspecified
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(mode = NorthstarMode.GeistLight, reduceMotion = false) {
                page = Weave.colors.background
                border = Weave.colors.border
                fill = Weave.colors.accentSubtle
                Box(Modifier.testTag("page").background(Weave.colors.background).padding(Weave.space.space4)) {
                    WeaveToggleButton("Follow", checked, { checked = it }, Modifier.testTag("follow"), checkedText = "Following")
                }
            }
        }
        repeat(3) { compose.mainClock.advanceTimeByFrame() }
        val off = pixels("page")
        compose.onNodeWithTag("follow").performClick()
        var together = false
        var seen = ""
        repeat(12) {
            compose.mainClock.advanceTimeByFrame()
            val now = pixels("page")
            val borderMid = now.borderPixel() != off.borderPixel() && !now.borderPixel().near(border) && !now.borderPixel().near(page)
            val fillMid = now.fillPixel() != off.fillPixel() && !now.fillPixel().near(fill) && !now.fillPixel().near(page)
            seen += "[${it}: border ${now.borderPixel()} fill ${now.fillPixel()}]"
            if (borderMid && fillMid) together = true
        }
        compose.mainClock.advanceTimeBy(2_000)
        val on = pixels("page")
        assertTrue("the fill is in", on.fillPixel().near(fill))
        assertFalse("and the border line is gone at the edge too", on.borderPixel().near(border))
        assertTrue("border and fill move on the same frames: $seen", together)
    }

    @Test
    fun aDisabledToggleIsAnnouncedAsDisabledAndIgnoresTaps() {
        var taps = 0
        var view: View? = null
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                view = LocalView.current
                WeaveToggleButton("Follow", checked = false, onCheckedChange = { taps++ }, Modifier.testTag("follow"), enabled = false)
            }
        }
        compose.onNodeWithTag("follow").performClick()
        assertEquals(0, taps)
        assertFalse("the platform node is disabled", nodeInfo(view, "follow").isEnabled)
        assertTrue("and it still says what it is", compose.onNodeWithTag("follow").fetchSemanticsNode().config.contains(SemanticsProperties.Disabled))
    }

    /** Reduce motion: the width is the new one at once, not a slide over the following frames. */
    @Test
    fun withReduceMotionTheWidthIsFinalAtOnce() {
        var checked by mutableStateOf(false)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            NorthstarTheme(reduceMotion = true) {
                WeaveToggleButton("Follow", checked, { checked = it }, Modifier.testTag("follow"), checkedText = "Following")
            }
        }
        repeat(2) { compose.mainClock.advanceTimeByFrame() }
        compose.onNodeWithTag("follow").performClick()
        repeat(2) { compose.mainClock.advanceTimeByFrame() }
        val early = compose.onNodeWithTag("follow").getBoundsInRoot().width
        compose.mainClock.advanceTimeBy(2_000)
        assertEquals("settled at once", compose.onNodeWithTag("follow").getBoundsInRoot().width, early)
    }

    @Test
    fun everyStatePassesTheAccessibilityAudit() {
        compose.setWeaveContent {
            Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space4)) {
                WeaveToggleButton("Follow", checked = false, onCheckedChange = {})
                WeaveToggleButton("Following", checked = true, onCheckedChange = {})
                WeaveToggleButton("Save", checked = true, onCheckedChange = {}, checkedText = "Saved", icon = Weave.icons.bookmark, checkedIcon = Weave.icons.check)
                WeaveToggleButton("Join", checked = false, onCheckedChange = {}, size = WeaveButtonSize.Small)
                WeaveToggleButton("Following", checked = true, onCheckedChange = {}, enabled = false)
            }
        }
        compose.assertWeaveA11y()
    }

    /** The label's words on the button's one node: no duplicated announcement while nothing is moving. */
    private fun textOf(tag: String): String =
        semantics(tag).getOrNull(SemanticsProperties.Text).orEmpty().joinToString(" ") { it.text }.trim()

    private fun semantics(tag: String) = compose.onNodeWithTag(tag).fetchSemanticsNode().config

    private fun textLayout(tag: String): TextLayoutResult {
        val root = compose.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode()
        fun find(node: androidx.compose.ui.semantics.SemanticsNode): TextLayoutResult? {
            val action = node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action
            if (action != null) {
                val layouts = mutableListOf<TextLayoutResult>()
                action(layouts)
                return layouts.lastOrNull()
            }
            for (child in node.children) find(child)?.let { return it }
            return null
        }
        return requireNotNull(find(root)) { "no text in $tag" }
    }

    private fun nodeInfo(view: View?, tag: String): AccessibilityNodeInfo {
        val node = compose.onNodeWithTag(tag).fetchSemanticsNode()
        val provider = requireNotNull(view?.accessibilityNodeProvider) { "the window has no accessibility provider" }
        return requireNotNull(provider.createAccessibilityNodeInfo(node.id)) { "the button node is not in the tree" }
    }

    private fun pixels(tag: String): PixelMap = compose.onNodeWithTag(tag).captureToImage().toPixelMap()

    /** The button's own left border line, halfway down: the one pixel the shape is outlined on. */
    private fun PixelMap.borderPixel(): Color = this[BUTTON_INSET, height / 2]

    /** A point inside the button's fill, in its inset and away from the label. */
    private fun PixelMap.fillPixel(): Color = this[BUTTON_INSET + FILL_INSET, height / 2]

    private fun Color.near(other: Color): Boolean =
        kotlin.math.abs(red - other.red) < 0.02f && kotlin.math.abs(green - other.green) < 0.02f && kotlin.math.abs(blue - other.blue) < 0.02f

    private companion object {
        /** The page's inset around the button, in dp at mdpi: the button starts there. */
        const val BUTTON_INSET = 16

        /** Far enough past the left edge to be in the ground, not on the border. */
        const val FILL_INSET = 8
    }
}