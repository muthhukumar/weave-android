package com.muthukumar.weave.components

import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.down
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.test.up
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveKeyboardFocusSnapshot
import com.muthukumar.weave.testing.weaveProbe
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The keypad: a 3×4 grid of round keys, its slot, fast taps, held backspace, reading order and reduce motion. */
@RunWith(RobolectricTestRunner::class)
class WeaveKeypadTest {
    @get:Rule val compose = createComposeRule()

    private val haptics = RecordingHaptics()
    private var view: View? = null
    private var density = 1f

    private fun show(
        reduceMotion: Boolean = true,
        keyboardMode: Boolean = false,
        content: @Composable () -> Unit,
    ) {
        compose.setContent {
            CompositionLocalProvider(LocalHapticFeedback provides haptics) {
                WeaveTheme(TestThemes.default, mode = TestThemes.default.defaultLight, reduceMotion = reduceMotion) {
                    Box(Modifier.fillMaxSize().background(Weave.colors.background)) {
                        view = LocalView.current
                        density = LocalDensity.current.density
                        if (keyboardMode) {
                            val input = LocalInputModeManager.current
                            LaunchedEffect(input) { input.requestInputMode(InputMode.Keyboard) }
                        }
                        content()
                    }
                }
            }
        }
    }

    private fun bounds(tag: String) = compose.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot

    private fun size(tag: String) = compose.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode().size

    private fun info(tag: String): AccessibilityNodeInfo {
        val node = compose.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode()
        val provider = requireNotNull(view?.accessibilityNodeProvider) { "the view has no accessibility provider" }
        return requireNotNull(provider.createAccessibilityNodeInfo(node.id)) { "the node $tag is not in the tree" }
    }

    private fun labels(info: AccessibilityNodeInfo): String {
        val words = mutableListOf<String>()
        fun walk(node: AccessibilityNodeInfo?) {
            if (node == null) return
            node.text?.let { words += it.toString() }
            node.contentDescription?.let { words += it.toString() }
            for (i in 0 until node.childCount) walk(node.getChild(i))
        }
        walk(info)
        return words.joinToString(" ").trim()
    }

    private fun semanticsWords(tag: String): String {
        val node = compose.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode()
        val words = mutableListOf<String>()
        fun walk(n: androidx.compose.ui.semantics.SemanticsNode) {
            n.config.getOrNull(SemanticsProperties.Text)?.forEach { words += it.text }
            n.config.getOrNull(SemanticsProperties.ContentDescription)?.let { words += it }
            n.config.getOrNull(SemanticsProperties.EditableText)?.let { words += it.text }
            n.children.forEach(::walk)
        }
        walk(node)
        return words.joinToString(" ").trim()
    }

    private fun androidLabels(tag: String): String {
        val provider = requireNotNull(view?.accessibilityNodeProvider) { "the view has no accessibility provider" }
        val node = compose.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode()
        val words = mutableListOf<String>()
        fun walk(n: androidx.compose.ui.semantics.SemanticsNode) {
            val info = provider.createAccessibilityNodeInfo(n.id)
            info?.text?.let { words += it.toString() }
            info?.contentDescription?.let { words += it.toString() }
            n.children.forEach(::walk)
        }
        walk(node)
        return words.joinToString(" ").trim()
    }

    private val keyTags = ('1'..'9').map { keypadDigitTag(it) } + listOf(keypadDigitTag('0'), KEYPAD_DELETE_TAG)

    @Test
    fun keypad() = compose.weaveSnapshot("WeaveKeypad", weaveVariants(TestThemes.all)) {
        WeaveKeypad({}, {})
    }

    @Test
    fun keypadWithLeftKey() = compose.weaveSnapshot("WeaveKeypad_left", weaveVariants(TestThemes.all)) {
        WeaveKeypad(
            {}, {},
            leftKey = {
                WeaveIconButton(Weave.icons.fingerprint, "Use fingerprint", {}, ground = false)
            },
        )
    }

    @Test
    fun keypadDisabled() = compose.weaveSnapshot("WeaveKeypad_disabled", weaveVariants(TestThemes.all)) {
        WeaveKeypad({}, {}, enabled = false)
    }

    @Test
    fun keypadFocus() = compose.weaveKeyboardFocusSnapshot("WeaveKeypad_focus", keypadDigitTag('5'), TestThemes.all) {
        WeaveKeypad({}, {})
    }

    @Test
    fun keypadNarrow() = compose.weaveSnapshot("WeaveKeypad_narrow", weaveVariants(TestThemes.all)) {
        Box(Modifier.width(320.dp)) {
            WeaveKeypad({}, {})
        }
    }

    @Test
    fun keysAreNamedButtonsDeleteIsDescribedAndAnEmptyLeftSlotIsSilent() {
        show { WeaveKeypad({}, {}, modifier = Modifier.testTag("keypad")) }
        compose.waitForIdle()
        for (digit in '1'..'9') {
            val tag = keypadDigitTag(digit)
            val node = compose.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode()
            assertEquals("key $digit is a button", Role.Button, node.config.getOrNull(SemanticsProperties.Role))
            assertTrue("key $digit takes a tap", node.config.contains(SemanticsActions.OnClick))
        }
        assertEquals(Role.Button, compose.onNodeWithTag(KEYPAD_DELETE_TAG, useUnmergedTree = true).fetchSemanticsNode().config.getOrNull(SemanticsProperties.Role))
        val five = info(keypadDigitTag('5'))
        assertTrue("the 5 key is named 5: ${semanticsWords(keypadDigitTag('5'))}", semanticsWords(keypadDigitTag('5')).contains("5"))
        assertTrue("the 5 key talks to Android as 5: ${androidLabels(keypadDigitTag('5'))}", androidLabels(keypadDigitTag('5')).contains("5"))
        assertTrue("the 5 key is a button", five.isClickable)
        val delete = info(KEYPAD_DELETE_TAG)
        assertTrue("the delete key is named Delete: ${semanticsWords(KEYPAD_DELETE_TAG)}", semanticsWords(KEYPAD_DELETE_TAG).contains("Delete"))
        assertTrue("the delete key talks to Android as Delete: ${androidLabels(KEYPAD_DELETE_TAG)}", androidLabels(KEYPAD_DELETE_TAG).contains("Delete"))
        assertTrue("the delete key is a button", delete.isClickable)
        val probe = compose.weaveProbe()
        val keypad = bounds("keypad")
        val cell = bounds(keypadDigitTag('1'))
        val leftSlot = androidx.compose.ui.geometry.Rect(
            keypad.left,
            keypad.top + 3 * (cell.height + 8f * density),
            keypad.left + cell.width,
            keypad.bottom,
        )
        assertFalse("no accessible node sits in the empty left slot:\n$probe", probe.lines().any { line ->
            val x = Regex("x (\\d+)\\.\\.(\\d+) y (\\d+)\\.\\.(\\d+)").find(line)?.groupValues?.drop(1)?.map { it.toFloat() } ?: return@any false
            val cx = (x[0] + x[1]) / 2f
            val cy = (x[2] + x[3]) / 2f
            cx > leftSlot.left && cx < leftSlot.right && cy > leftSlot.top && cy < leftSlot.bottom
        })
        compose.assertWeaveA11y()
    }

    @Test
    fun leftKeySitsCentredInTheSlotAndAnswersTheTap() {
        var clicks = 0
        show {
            WeaveKeypad(
                {}, {},
                modifier = Modifier.testTag("keypad"),
                leftKey = {
                    WeaveIconButton(
                        Weave.icons.fingerprint,
                        "Use fingerprint",
                        { clicks++ },
                        modifier = Modifier.testTag("left"),
                    )
                },
            )
        }
        compose.waitForIdle()
        val keypad = bounds("keypad")
        val cell = bounds(keypadDigitTag('1'))
        val x = bounds(keypadDigitTag('0'))
        val gap = 8f * density
        assertEquals("row four leaves the left slot of the same cell size", cell.left, x.left - cell.width - gap, 1f)
        val left = bounds("left")
        val slotCenterX = keypad.left + cell.width / 2f
        val slotTop = keypad.top + 3f * (cell.height + gap)
        val slotCenterY = slotTop + cell.height / 2f
        assertEquals("the slot content is centred horizontally", slotCenterX, (left.left + left.right) / 2f, 1f)
        assertEquals("the slot content is centred vertically", slotCenterY, (left.top + left.bottom) / 2f, 1f)
        assertTrue("the slot content is no bigger than its cell", left.width <= cell.width + 1f && left.height <= cell.height + 1f)
        compose.onNodeWithTag("left", useUnmergedTree = true).performClick()
        compose.waitForIdle()
        assertEquals(1, clicks)
        compose.assertWeaveA11y()
    }

    @Test
    fun rtlKeepsKeysLeftToRight() {
        show {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                WeaveKeypad(
                    {}, {},
                    modifier = Modifier.testTag("keypad"),
                    leftKey = {
                        WeaveIconButton(Weave.icons.fingerprint, "Use fingerprint", {}, modifier = Modifier.testTag("left"))
                    },
                )
            }
        }
        compose.waitForIdle()
        for (row in listOf("123", "456", "789")) {
            val cells = row.map { bounds(keypadDigitTag(it)) }
            assertTrue("row $row reads left to right: ${cells.map { it.left }}", cells[0].left < cells[1].left && cells[1].left < cells[2].left)
            assertTrue("row $row shares a top", cells.all { kotlin.math.abs(it.top - cells[0].top) < 1f })
        }
        val left = bounds("left")
        val zero = bounds(keypadDigitTag('0'))
        val delete = bounds(KEYPAD_DELETE_TAG)
        assertTrue("the bottom row is left, 0, Delete: ${listOf(left.left, zero.left, delete.left)}", left.right <= zero.left && zero.right <= delete.left)
        assertTrue("the bottom row is below row three", left.top > bounds(keypadDigitTag('7')).top)
        compose.assertWeaveA11y()
    }

    @Test
    fun keysShrinkTogetherOnANarrowWindow() {
        show {
            Box(Modifier.width(180.dp).testTag("box")) {
                WeaveKeypad({}, {}, modifier = Modifier.testTag("keypad"))
            }
        }
        compose.waitForIdle()
        val cells = keyTags.map { bounds(it) }
        val width = cells[0].width / density
        assertTrue("the key shrinks below 64dp on 180dp: $width", width in 48f..63f)
        assertTrue("all twelve keys share one size", cells.all { kotlin.math.abs(it.width - cells[0].width) < 1f && kotlin.math.abs(it.height - cells[0].height) < 1f })
        assertEquals("the keys are square", cells[0].width, cells[0].height, 1f)
        assertTrue("the grid fits the 180dp window: ${bounds("keypad").width / density}", bounds("keypad").width / density <= 180.5f)
        assertEquals("row one starts at the start", bounds("keypad").left, bounds(keypadDigitTag('1')).left, 1f)
        assertTrue("rows stack down", bounds(keypadDigitTag('4')).top > bounds(keypadDigitTag('1')).top)
    }

    @Test
    fun keysShrinkTogetherOnALowWindow() {
        show {
            Box(Modifier.width(300.dp).height(230.dp)) {
                WeaveKeypad({}, {}, modifier = Modifier.testTag("keypad"))
            }
        }
        compose.waitForIdle()
        val one = bounds(keypadDigitTag('1'))
        val zero = bounds(keypadDigitTag('0'))
        val width = one.width / density
        assertTrue("the key shrinks to fit 230dp of height: $width", width in 48f..63f)
        assertEquals("the key is square", one.width, one.height, 1f)
        assertTrue("the grid is no taller than 230dp: ${bounds("keypad").height / density}", bounds("keypad").height / density <= 230.5f)
        assertEquals("the last row fits to the bottom", bounds("keypad").bottom, zero.bottom, 1f)
    }

    @Test
    fun keysNeverShrinkUnder48dp() {
        show {
            Box(Modifier.width(140.dp).height(160.dp)) {
                WeaveKeypad({}, {}, modifier = Modifier.testTag("keypad"))
            }
        }
        compose.waitForIdle()
        val cell = bounds(keypadDigitTag('1'))
        assertEquals("a tiny window still gives full 48dp targets", 48f * density, cell.width, 1f)
        assertEquals(48f * density, cell.height, 1f)
    }

    @Test
    fun tenFastTapsInASecondAndTwoOverlappingFingersEachAnswer() {
        val digits = mutableListOf<Char>()
        show {
            WeaveKeypad(
                onDigit = { digits += it },
                onBackspace = {},
                modifier = Modifier.testTag("keypad"),
            )
        }
        compose.waitForIdle()
        val five = compose.onNodeWithTag(keypadDigitTag('5'), useUnmergedTree = true)
        compose.mainClock.autoAdvance = false
        repeat(10) {
            five.performTouchInput { click(center) }
            compose.mainClock.advanceTimeBy(50)
        }
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        assertEquals("ten fast taps give ten 5s: $digits", List(10) { '5' }, digits.toList())
        assertEquals("one tick per key", List(10) { HapticFeedbackType.SegmentTick }, haptics.played.toList())

        // Two fingers overlap on two keys, then lift.
        digits.clear()
        haptics.clear()
        val keypad = bounds("keypad")
        fun at(tag: String): Offset {
            val b = bounds(tag)
            return Offset((b.left + b.right) / 2f - keypad.left, (b.top + b.bottom) / 2f - keypad.top)
        }
        val one = at(keypadDigitTag('1'))
        val two = at(keypadDigitTag('2'))
        compose.onNodeWithTag("keypad").performTouchInput {
            down(0, one)
            down(1, two)
            up(0)
            up(1)
        }
        compose.waitForIdle()
        assertEquals("both fingers answer once", listOf('1', '2').sorted(), digits.sorted())
        assertEquals("two ticks", List(2) { HapticFeedbackType.SegmentTick }, haptics.played.toList())
    }

    @Test
    fun backspaceTapDeletesOnceAndHoldRepeatsWithTickEachUntilTheFingerLeaves() {
        var deletes = 0
        show {
            WeaveKeypad(
                onDigit = {},
                onBackspace = { deletes++ },
                modifier = Modifier.testTag("keypad"),
            )
        }
        compose.waitForIdle()
        val delete = compose.onNodeWithTag(KEYPAD_DELETE_TAG, useUnmergedTree = true)
        delete.performTouchInput { click(center) }
        compose.waitForIdle()
        assertEquals("a tap deletes once", 1, deletes)
        assertEquals("and ticks once", listOf(HapticFeedbackType.SegmentTick), haptics.played.toList())

        haptics.clear()
        deletes = 0
        compose.mainClock.autoAdvance = false
        delete.performTouchInput { down(center) }
        compose.mainClock.advanceTimeBy(650)
        compose.mainClock.advanceTimeByFrame()
        val afterHold = deletes
        assertTrue("holding starts repeating after the long press: $afterHold", afterHold >= 1)
        compose.mainClock.advanceTimeBy(300)
        compose.mainClock.advanceTimeByFrame()
        assertTrue("it keeps deleting while held: $deletes > $afterHold", deletes > afterHold)
        assertEquals("one tick per deleted digit", List(deletes) { HapticFeedbackType.SegmentTick }, haptics.played.toList())
        delete.performTouchInput { moveTo(Offset(centerX, -20f)) }
        compose.mainClock.advanceTimeByFrame()
        val stopped = deletes
        compose.mainClock.advanceTimeBy(500)
        compose.mainClock.advanceTimeByFrame()
        assertEquals("leaving the key stops the repeat", stopped, deletes)
        delete.performTouchInput { up() }
        compose.mainClock.advanceTimeBy(100)
        compose.mainClock.advanceTimeByFrame()
        assertEquals("lifting after leaving does not also click", stopped, deletes)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()

        haptics.clear()
        delete.performTouchInput { click(center) }
        compose.waitForIdle()
        assertEquals("a later tap deletes once more", stopped + 1, deletes)
        assertEquals(listOf(HapticFeedbackType.SegmentTick), haptics.played.toList())
    }

    @Test
    fun disabledWhileHeldStopsTheRepeatAndTakesNoMoreTaps() {
        var enabled by mutableStateOf(true)
        var deletes = 0
        show {
            WeaveKeypad(
                onDigit = {},
                onBackspace = { deletes++ },
                modifier = Modifier.testTag("keypad"),
                enabled = enabled,
            )
        }
        compose.waitForIdle()
        val delete = compose.onNodeWithTag(KEYPAD_DELETE_TAG, useUnmergedTree = true)
        compose.mainClock.autoAdvance = false
        delete.performTouchInput { down(center) }
        compose.mainClock.advanceTimeBy(650)
        compose.mainClock.advanceTimeByFrame()
        assertTrue("it was repeating: $deletes", deletes >= 1)
        compose.runOnIdle { enabled = false }
        androidx.compose.runtime.snapshots.Snapshot.sendApplyNotifications()
        compose.mainClock.advanceTimeByFrame()
        val stopped = deletes
        compose.mainClock.advanceTimeBy(500)
        compose.mainClock.advanceTimeByFrame()
        assertEquals("turning disabled stops it", stopped, deletes)
        delete.performTouchInput { up() }
        compose.mainClock.advanceTimeByFrame()
        assertEquals("lifting into disabled does not delete", stopped, deletes)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
        val key = compose.onNodeWithTag(keypadDigitTag('5'), useUnmergedTree = true)
        key.performClick()
        compose.waitForIdle()
        delete.performClick()
        compose.waitForIdle()
        assertEquals("disabled keys take nothing", stopped, deletes)
        assertTrue("disabled keys are announced disabled", key.fetchSemanticsNode().config.contains(SemanticsProperties.Disabled))
        compose.runOnIdle { enabled = true }
        compose.waitForIdle()
        delete.performClick()
        compose.waitForIdle()
        assertEquals("re-enabled backspace works once", stopped + 1, deletes)
    }

    @Test
    fun tabReachesKeysInReadingOrderAndDisabledKeypadSkipsThem() {
        show(keyboardMode = true) {
            WeaveKeypad(
                {}, {},
                modifier = Modifier.testTag("keypad"),
                leftKey = {
                    WeaveIconButton(
                        Weave.icons.fingerprint,
                        "Use fingerprint",
                        {},
                        modifier = Modifier.testTag("left"),
                    )
                },
            )
        }
        compose.waitForIdle()
        compose.onNodeWithTag(keypadDigitTag('1'), useUnmergedTree = true).requestFocus()
        compose.waitForIdle()
        assertEquals(true, compose.onNodeWithTag(keypadDigitTag('1'), useUnmergedTree = true).fetchSemanticsNode().config.getOrNull(SemanticsProperties.Focused))
        val expected = ('1'..'9').map { keypadDigitTag(it) } + listOf("left", keypadDigitTag('0'), KEYPAD_DELETE_TAG)
        val seen = mutableListOf(keypadDigitTag('1'))
        fun focusedTag(): String {
            val node = compose.onAllNodes(
                SemanticsMatcher("focused") { it.config.getOrNull(SemanticsProperties.Focused) == true },
                useUnmergedTree = true,
            ).fetchSemanticsNodes().single()
            return node.config.getOrNull(SemanticsProperties.TestTag) ?: "?"
        }
        for (i in 0 until expected.size - 1) {
            val current = focusedTag()
            compose.onNodeWithTag(current, useUnmergedTree = true).performKeyInput { pressKey(Key.Tab) }
            compose.waitForIdle()
            seen += focusedTag()
        }
        assertEquals("Tab walks the keys in reading order", expected, seen)
    }

    @Test
    fun disabledKeypadBlocksTabFocusAndTakesNoClicks() {
        var digits = 0
        show(keyboardMode = true) {
            Column {
                WeaveButton("Before", {}, modifier = Modifier.testTag("before"))
                WeaveKeypad({ digits++ }, { digits++ }, modifier = Modifier.testTag("keypad"), enabled = false)
            }
        }
        compose.waitForIdle()
        compose.onNodeWithTag("before").requestFocus()
        compose.waitForIdle()
        compose.onNodeWithTag("before").performKeyInput { pressKey(Key.Tab) }
        compose.waitForIdle()
        val focused = compose.onAllNodes(
            SemanticsMatcher("focused") { it.config.getOrNull(SemanticsProperties.Focused) == true },
            useUnmergedTree = true,
        ).fetchSemanticsNodes()
        assertTrue("no key is focused: ${focused.map { it.config.getOrNull(SemanticsProperties.TestTag) }}", focused.none { (it.config.getOrNull(SemanticsProperties.TestTag) ?: "").startsWith(KEYPAD_KEY_TAG) })
        compose.onNodeWithTag(keypadDigitTag('1'), useUnmergedTree = true).performClick()
        compose.waitForIdle()
        assertEquals("disabled keys take no click", 0, digits)
        assertTrue(info(keypadDigitTag('1')).let { !it.isEnabled })
        compose.assertWeaveA11y()
    }

    @Test
    fun reduceMotionTapAnswersAtOnceWithNoLayoutTravel() {
        var digits = 0
        show(reduceMotion = true) {
            WeaveKeypad({ digits++ }, {}, modifier = Modifier.testTag("keypad"))
        }
        compose.waitForIdle()
        val key = compose.onNodeWithTag(keypadDigitTag('5'), useUnmergedTree = true)
        val restSize = key.fetchSemanticsNode().size
        compose.mainClock.autoAdvance = false
        key.performTouchInput { down(center) }
        compose.mainClock.advanceTimeByFrame()
        assertEquals("the key does not change size while pressed", restSize, key.fetchSemanticsNode().size)
        key.performTouchInput { up() }
        compose.mainClock.advanceTimeByFrame()
        assertEquals("the tap answers in one frame under reduce motion", 1, digits)
        assertEquals(listOf(HapticFeedbackType.SegmentTick), haptics.played.toList())
        assertEquals(restSize, key.fetchSemanticsNode().size)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }

    @Test
    fun aDigitThatDisablesThePadWhilePressedDoesNotSwallowTheNextActivation() {
        val digits = mutableListOf<Char>()
        var enabled by mutableStateOf(true)
        show {
            WeaveKeypad(
                onDigit = { digits += it; enabled = false },
                onBackspace = {},
                modifier = Modifier.testTag("keypad"),
                enabled = enabled,
            )
        }
        compose.waitForIdle()
        val five = compose.onNodeWithTag(keypadDigitTag('5'), useUnmergedTree = true)
        five.performTouchInput { down(center) }
        assertEquals("the last digit answers at finger down", listOf('5'), digits.toList())
        compose.waitForIdle()
        assertFalse("the pad disabled while the finger is still down", enabled)
        five.performTouchInput { up() }
        compose.waitForIdle()
        enabled = true
        compose.waitForIdle()
        compose.onNodeWithTag(keypadDigitTag('5'), useUnmergedTree = true).performSemanticsAction(SemanticsActions.OnClick)
        compose.waitForIdle()
        assertEquals("the next screen-reader click is delivered", listOf('5', '5'), digits.toList())
    }

    @Test
    fun disabledDigitsStayReadableInBothModes() {
        fun luminance(c: Color): Float {
            fun channel(v: Float) = if (v <= 0.03928f) v / 12.92f else Math.pow(((v + 0.055f) / 1.055f).toDouble(), 2.4).toFloat()
            return 0.2126f * channel(c.red) + 0.7152f * channel(c.green) + 0.0722f * channel(c.blue)
        }
        fun contrast(a: Color, b: Color): Float {
            val (hi, lo) = listOf(luminance(a), luminance(b)).sortedDescending()
            return (hi + 0.05f) / (lo + 0.05f)
        }
        val modes = TestThemes.default.modes
        var mode by mutableStateOf(modes.first())
        var ink = Color.Unspecified
        var ground = Color.Unspecified
        var background = Color.Unspecified
        var dimmed = 0f
        compose.setContent {
            WeaveTheme(TestThemes.default, mode = mode, reduceMotion = true) {
                ink = Weave.colors.textTertiary
                ground = Weave.colors.controlGround
                background = Weave.colors.background
                dimmed = Weave.opacity.dimmed
                Box(Modifier.fillMaxSize().background(Weave.colors.background)) {
                    WeaveKeypad({}, {}, modifier = Modifier.testTag("keypad"), enabled = false)
                }
            }
        }
        for (m in modes) {
            mode = m
            compose.waitForIdle()
            val weakened = ground.copy(alpha = ground.alpha * dimmed).compositeOver(background)
            assertTrue(m.key + ": disabled ink is readable against its key (" + contrast(ink, weakened) + ":1)", contrast(ink, weakened) >= 3f)
            val map = compose.onNodeWithTag(keypadDigitTag('5'), useUnmergedTree = true).captureToImage().toPixelMap()
            val surface = map[map.width / 2, map.height / 8]
            assertTrue(m.key + ": the key ground is weakened with the dimmed opacity (" + surface + " vs " + weakened + ")", kotlin.math.abs(surface.red - weakened.red) + kotlin.math.abs(surface.green - weakened.green) + kotlin.math.abs(surface.blue - weakened.blue) < 0.06f)
            assertTrue(m.key + ": the key is clearly darker or lighter than full strength", kotlin.math.abs(surface.red - ground.red) + kotlin.math.abs(surface.green - ground.green) + kotlin.math.abs(surface.blue - ground.blue) > 0.03f)
            var matches = 0
            for (y in 0 until map.height) for (x in 0 until map.width) {
                val c = map[x, y]
                if (kotlin.math.abs(c.red - ink.red) + kotlin.math.abs(c.green - ink.green) + kotlin.math.abs(c.blue - ink.blue) < 0.15f) matches++
            }
            assertTrue(m.key + ": the disabled digit 5 is drawn in textTertiary (" + matches + " px)", matches > 4)
        }
    }

    @Test
    fun aDigitAnswersAtFingerDownBeforeLifting() {
        val digits = mutableListOf<Char>()
        show {
            WeaveKeypad(onDigit = { digits += it }, onBackspace = {}, modifier = Modifier.testTag("keypad"))
        }
        compose.waitForIdle()
        val five = compose.onNodeWithTag(keypadDigitTag('5'), useUnmergedTree = true)
        compose.mainClock.autoAdvance = false
        five.performTouchInput { down(center) }
        assertEquals("the digit is already delivered while the finger is still down", listOf('5'), digits.toList())
        compose.mainClock.advanceTimeByFrame()
        five.performTouchInput { up() }
        compose.mainClock.advanceTimeByFrame()
        assertEquals("lifting does not deliver it a second time", listOf('5'), digits.toList())
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }

    @Test
    fun deleteAlsoAnswersAtFingerDownAndLiftingDoesNotDeleteAgain() {
        var deletes = 0
        show {
            WeaveKeypad(onDigit = {}, onBackspace = { deletes++ }, modifier = Modifier.testTag("keypad"))
        }
        compose.waitForIdle()
        val delete = compose.onNodeWithTag(KEYPAD_DELETE_TAG, useUnmergedTree = true)
        compose.mainClock.autoAdvance = false
        delete.performTouchInput { down(center) }
        assertEquals("the delete key answers while the finger is still down", 1, deletes)
        compose.mainClock.advanceTimeByFrame()
        delete.performTouchInput { up() }
        compose.mainClock.advanceTimeBy(20)
        compose.mainClock.advanceTimeByFrame()
        assertEquals("lifting does not delete it a second time", 1, deletes)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }

    @Test
    fun deleteHasNoGroundAtRestAndWashesOnPress() {
        var background = Color.Unspecified
        var ground = Color.Unspecified
        show(reduceMotion = false) {
            background = Weave.colors.background
            ground = Weave.colors.controlGround
            WeaveKeypad({}, {}, modifier = Modifier.testTag("keypad"))
        }
        compose.waitForIdle()
        fun close(a: Color, b: Color) = kotlin.math.abs(a.red - b.red) + kotlin.math.abs(a.green - b.green) + kotlin.math.abs(a.blue - b.blue) < 0.08f
        fun differing(a: androidx.compose.ui.graphics.PixelMap, b: androidx.compose.ui.graphics.PixelMap): Int {
            var n = 0
            for (y in 0 until minOf(a.height, b.height)) for (x in 0 until minOf(a.width, b.width)) {
                if (!close(a[x, y], b[x, y])) n++
            }
            return n
        }
        val delete = compose.onNodeWithTag(KEYPAD_DELETE_TAG, useUnmergedTree = true)
        val digit = compose.onNodeWithTag(keypadDigitTag('5'), useUnmergedTree = true)
        val deleteRest = delete.captureToImage().toPixelMap()
        val digitRest = digit.captureToImage().toPixelMap()
        val sx = (deleteRest.width * 0.22f).toInt()
        val sy = (deleteRest.height * 0.22f).toInt()
        assertTrue("the digit key has its control ground: " + digitRest[sx, sy], close(digitRest[sx, sy], ground))
        assertTrue("the delete key has no ground at rest, just the page: " + deleteRest[sx, sy], close(deleteRest[sx, sy], background))
        compose.mainClock.autoAdvance = false
        delete.performTouchInput { down(center) }
        compose.mainClock.advanceTimeBy(150)
        compose.mainClock.advanceTimeByFrame()
        val pressed = delete.captureToImage().toPixelMap()
        assertTrue("pressing washes the delete key: " + differing(deleteRest, pressed) + " pixels", differing(deleteRest, pressed) > 100)
        assertTrue("the wash paints its whole round ground, not only a scaled icon (" + pressed[sx, sy] + " vs " + background + ")", !close(pressed[sx, sy], background))
        delete.performTouchInput { up() }
        compose.mainClock.advanceTimeBy(1_000)
        compose.mainClock.advanceTimeByFrame()
        val after = delete.captureToImage().toPixelMap()
        assertTrue("the wash fades away after release", differing(deleteRest, after) < 5)
        compose.mainClock.autoAdvance = true
        compose.waitForIdle()
    }

    @Test
    fun intrinsicHeightMatchesPlainKeypadAndWidthIsItsDesiredGrid() {
        show {
            Column(Modifier.width(300.dp)) {
                WeaveKeypad({}, {}, modifier = Modifier.testTag("plain"))
                Row(Modifier.height(IntrinsicSize.Min).testTag("row")) {
                    WeaveKeypad({}, {})
                }
            }
        }
        compose.waitForIdle()
        val plain = bounds("plain")
        val row = bounds("row")
        assertTrue("plain keypad is taller than zero", plain.height > 0f)
        assertEquals("the keypad is the same height in an intrinsic row", plain.height, row.height, 0f)
        assertEquals("the width is its intrinsic width", plain.width, row.width, 0f)
    }
}
