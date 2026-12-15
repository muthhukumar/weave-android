package com.muthukumar.weave

import android.content.res.Configuration
import android.view.InputDevice
import android.view.MotionEvent
import android.view.View
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performMouseInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.muthukumar.weave.preview.TemplateTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** F-WINDOW: the window `WeaveTheme` provides, the pointer it watches and `Modifier.weaveContentWidth`. */
@RunWith(RobolectricTestRunner::class)
class WeaveWindowTest {
    @get:Rule val compose = createComposeRule()

    private val theme = TemplateTheme.definition

    @Composable
    private fun Themed(content: @Composable () -> Unit) =
        WeaveTheme(theme, mode = theme.defaultLight, reduceMotion = true, content = content)

    private fun size(tag: String) = compose.onNodeWithTag(tag).fetchSemanticsNode().size

    private fun bounds(tag: String): DpRect = compose.onNodeWithTag(tag).getUnclippedBoundsInRoot()

    private fun exists(tag: String) = compose.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty()

    private fun windowIn(content: @Composable () -> Unit): WeaveWindow {
        var seen: WeaveWindow? = null
        compose.setContent {
            Themed {
                content()
                val window = Weave.window
                SideEffect { seen = window }
            }
        }
        compose.waitForIdle()
        return seen ?: error("the content never read Weave.window")
    }

    @Test
    fun theWidthClassChangesAt600DpAnd840Dp() {
        assertEquals(WeaveWidthClass.Compact, weaveWidthClass(599.dp))
        assertEquals(WeaveWidthClass.Medium, weaveWidthClass(600.dp))
        assertEquals(WeaveWidthClass.Medium, weaveWidthClass(839.dp))
        assertEquals(WeaveWidthClass.Expanded, weaveWidthClass(840.dp))
    }

    @Test
    fun theHeightClassChangesAt480DpAnd900Dp() {
        assertEquals(WeaveHeightClass.Compact, weaveHeightClass(479.dp))
        assertEquals(WeaveHeightClass.Medium, weaveHeightClass(480.dp))
        assertEquals(WeaveHeightClass.Medium, weaveHeightClass(899.dp))
        assertEquals(WeaveHeightClass.Expanded, weaveHeightClass(900.dp))
    }

    @Test
    fun aWidthUnder600DpStaysCompactAtAFractionalPixelDensity() {
        val density = Density(density = 2.75f)
        // 599.6dp is 1648.9px; the window reports 1648px, which is 599.27dp: still Compact. A width rounded up to
        // 600dp would wrongly be Medium.
        val justUnder = weaveWindow(IntSize(width = 1648, height = 1650), density, pointer = false, keyboard = false)
        assertEquals(599.27f, justUnder.widthDp.value, 0.01f)
        assertEquals(WeaveWidthClass.Compact, justUnder.width)
        assertEquals(WeaveHeightClass.Medium, justUnder.height)
        // 1650px is exactly 600dp at 2.75: Medium, so the boundary belongs to the larger class.
        assertEquals(WeaveWidthClass.Medium, weaveWindow(IntSize(1650, 1650), density, pointer = false, keyboard = false).width)
    }

    @Test
    fun theWindowIsTheSizeOfTheContainerItIsLaidOutIn() {
        // The test window is 360 × 640 dp at mdpi: a narrow, ordinary-height phone.
        val window = windowIn { Box(Modifier.fillMaxSize()) }
        assertEquals(360f, window.widthDp.value, 0.01f)
        assertEquals(640f, window.heightDp.value, 0.01f)
        assertEquals(WeaveWidthClass.Compact, window.width)
        assertEquals(WeaveHeightClass.Medium, window.height)
        assertFalse(window.pointer)
        assertFalse(window.keyboard)
    }

    @Test
    fun aMouseTurnsThePointerOnAndAFingerTurnsItOff() {
        var seen: WeaveWindow? = null
        compose.setContent {
            Themed {
                val window = Weave.window
                SideEffect { seen = window }
                Box(Modifier.fillMaxSize().testTag("screen"))
            }
        }
        compose.waitForIdle()
        assertFalse("a touch device starts without a pointer", seen?.pointer == true)

        compose.onNodeWithTag("screen").performMouseInput { moveTo(center) }
        compose.waitForIdle()
        assertTrue("a mouse hover turns the pointer on", seen?.pointer == true)

        compose.onNodeWithTag("screen").performTouchInput { click(center) }
        compose.waitForIdle()
        assertFalse("the next finger turns it off again", seen?.pointer == true)
    }

    @Test
    fun aStylusSaysPointerOnlyWhileItHovers() {
        // Hovering (not pressed) is a pointer; pressing the screen with it says nothing about the pointer.
        assertEquals(true, pointerPresence(PointerType.Stylus, pressed = false))
        assertEquals(null, pointerPresence(PointerType.Stylus, pressed = true))
        // A mouse still counts while its button is down, and an eraser is ignored.
        assertEquals(true, pointerPresence(PointerType.Mouse, pressed = true))
        assertEquals(null, pointerPresence(PointerType.Eraser, pressed = true))
        assertEquals(false, pointerPresence(PointerType.Touch, pressed = true))
        assertEquals(false, pointerPresence(PointerType.Touch, pressed = false))
    }

    @Test
    fun aRecompositionKeepsTheWindowAndANewInputReplacesIt() {
        val seen = mutableListOf<WeaveWindow>()
        var compact by mutableStateOf(false)
        compose.setContent {
            WeaveTheme(theme, mode = theme.defaultLight, reduceMotion = true, compact = compact) {
                val window = Weave.window
                SideEffect { if (seen.lastOrNull() !== window) seen.add(window) }
                Box(Modifier.fillMaxSize().testTag("screen"))
            }
        }
        compose.waitForIdle()
        assertEquals(1, seen.size)

        // A recomposition that changes no window value — here the theme's own parameters — reports the same window...
        compose.runOnIdle { compact = true }
        compose.waitForIdle()
        assertEquals(1, seen.size)

        // ...and a value that does change makes a new one.
        compose.onNodeWithTag("screen").performMouseInput { moveTo(center) }
        compose.waitForIdle()
        assertEquals(2, seen.size)
        assertTrue(seen.last().pointer)
    }

    @Test
    fun aForcedWindowFromThePreviewIsTheOneTheContentSees() {
        val tablet = WeaveWindow(
            width = WeaveWidthClass.Expanded, height = WeaveHeightClass.Medium,
            widthDp = 1280.dp, heightDp = 800.dp, pointer = true, keyboard = true,
        )
        var seen: WeaveWindow? = null
        compose.setContent {
            WeavePreview(window = tablet) {
                val window = Weave.window
                SideEffect { seen = window }
            }
        }
        compose.waitForIdle()
        assertSame(tablet, seen)
    }

    @Test
    fun aNestedThemeKeepsTheOuterWindow() {
        var outer: WeaveWindow? = null
        var inner: WeaveWindow? = null
        compose.setContent {
            Themed {
                val outside = Weave.window
                SideEffect { outer = outside }
                Themed {
                    val inside = Weave.window
                    SideEffect { inner = inside }
                }
            }
        }
        compose.waitForIdle()
        assertSame(outer, inner)
    }

    @Test
    fun aKeyboardIsReportedOnlyWhenOneIsAttached() {
        val attached = Configuration().apply {
            keyboard = Configuration.KEYBOARD_QWERTY
            hardKeyboardHidden = Configuration.HARDKEYBOARDHIDDEN_NO
        }
        val hidden = Configuration().apply {
            keyboard = Configuration.KEYBOARD_QWERTY
            hardKeyboardHidden = Configuration.HARDKEYBOARDHIDDEN_YES
        }
        val softOnly = Configuration().apply {
            keyboard = Configuration.KEYBOARD_NOKEYS
            hardKeyboardHidden = Configuration.HARDKEYBOARDHIDDEN_NO
        }
        assertTrue(weaveKeyboardAttached(attached))
        assertFalse(weaveKeyboardAttached(hidden))
        assertFalse(weaveKeyboardAttached(softOnly))

        var seen: WeaveWindow? = null
        compose.setContent {
            CompositionLocalProvider(LocalConfiguration provides attached) {
                Themed {
                    val window = Weave.window
                    SideEffect { seen = window }
                }
            }
        }
        compose.waitForIdle()
        assertTrue("a hardware keyboard is reported", seen!!.keyboard)
    }

    @Test
    fun theThemeMeasuresAndPlacesContentExactlyLikeTheComposeRoot() {
        var wrapped by mutableStateOf(true)
        var children by mutableStateOf(0)
        compose.setContent {
            Box(Modifier.wrapContentSize().testTag("outer")) {
                val content: @Composable () -> Unit = {
                    when (children) {
                        0 -> Box(Modifier.size(100.dp, 40.dp).testTag("first"))
                        1 -> {
                            Box(Modifier.size(100.dp, 40.dp).testTag("first"))
                            Box(Modifier.size(60.dp, 80.dp).testTag("second"))
                        }
                        2 -> Box(Modifier.fillMaxSize().testTag("first"))
                        else -> Unit
                    }
                }
                if (wrapped) Themed(content) else content()
            }
        }
        repeat(4) { case ->
            val measured = ArrayList<String>()
            for (withTheme in listOf(true, false)) {
                compose.runOnIdle {
                    children = case
                    wrapped = withTheme
                }
                compose.waitForIdle()
                val outer = size("outer")
                val first = if (exists("first")) bounds("first") else null
                val second = if (exists("second")) bounds("second") else null
                measured += "${outer.width}x${outer.height} first=$first second=$second"
            }
            assertEquals("case $case: the theme must not change the layout", measured[0], measured[1])
        }
        // Those comparisons are only worth something if they measured something: case 1 is 100 × 80.
        compose.runOnIdle {
            children = 1
            wrapped = true
        }
        compose.waitForIdle()
        assertEquals(100, size("outer").width)
        assertEquals(80, size("outer").height)
    }

    @Test
    fun weaveContentWidthCentresA640DpColumnAt1280Dp() {
        compose.setContent {
            Themed {
                Box(Modifier.requiredSize(1280.dp, 800.dp).testTag("page")) {
                    Box(Modifier.testTag("column").weaveContentWidth()) {
                        Box(Modifier.fillMaxWidth().height(Weave.space.space2).testTag("inner"))
                    }
                }
            }
        }
        compose.waitForIdle()
        val page = bounds("page")
        assertEquals(1280f, bounds("column").width.value, 0.01f)
        assertEquals(640f, bounds("inner").width.value, 0.01f)
        assertEquals(320f, bounds("inner").left.value - page.left.value, 0.01f)
    }

    @Test
    fun weaveContentWidthFillsAPhoneWidth() {
        compose.setContent {
            Themed {
                Box(Modifier.requiredSize(411.dp, 891.dp).testTag("page")) {
                    Box(Modifier.testTag("column").weaveContentWidth()) {
                        Box(Modifier.fillMaxWidth().height(Weave.space.space2).testTag("inner"))
                    }
                }
            }
        }
        compose.waitForIdle()
        val page = bounds("page")
        assertEquals(411f, bounds("column").width.value, 0.01f)
        assertEquals(411f, bounds("inner").width.value, 0.01f)
        assertEquals(0f, bounds("inner").left.value - page.left.value, 0.01f)
    }

    @Test
    fun weaveContentWidthTakesItsOwnMax() {
        compose.setContent {
            Themed {
                Box(Modifier.requiredSize(1280.dp, 800.dp).testTag("page")) {
                    Box(Modifier.testTag("column").weaveContentWidth(max = 200.dp)) {
                        Box(Modifier.fillMaxWidth().height(Weave.space.space2).testTag("inner"))
                    }
                }
            }
        }
        compose.waitForIdle()
        val page = bounds("page")
        assertEquals(200f, bounds("inner").width.value, 0.01f)
        assertEquals(540f, bounds("inner").left.value - page.left.value, 0.01f)
    }

    /** A stylus that touches and lifts, with no hover, leaves the pointer off: its lift is not a hover. */
    @Test
    fun aStylusTapDoesNotTurnThePointerOn() {
        var seen: WeaveWindow? = null
        lateinit var view: View
        compose.setContent {
            Themed {
                val window = Weave.window
                view = LocalView.current
                SideEffect { seen = window }
                Box(Modifier.fillMaxSize())
            }
        }
        compose.runOnIdle {
            view.dispatchTouchEvent(stylusEvent(MotionEvent.ACTION_DOWN, time = 0))
            view.dispatchTouchEvent(stylusEvent(MotionEvent.ACTION_UP, time = 50))
        }
        compose.waitForIdle()
        assertFalse("lifting the stylus turned the pointer on", seen?.pointer == true)

        compose.runOnIdle { view.dispatchGenericMotionEvent(stylusEvent(MotionEvent.ACTION_HOVER_ENTER, time = 100)) }
        compose.waitForIdle()
        assertTrue("a hovering stylus is a pointer", seen?.pointer == true)
    }

    private fun stylusEvent(action: Int, time: Long): MotionEvent {
        val properties = MotionEvent.PointerProperties().apply { id = 0; toolType = MotionEvent.TOOL_TYPE_STYLUS }
        val coords = MotionEvent.PointerCoords().apply { x = 50f; y = 50f; pressure = 1f; size = 1f }
        return MotionEvent.obtain(
            0L, time, action, 1, arrayOf(properties), arrayOf(coords), 0, 0, 1f, 1f, 0, 0, InputDevice.SOURCE_STYLUS, 0,
        )
    }

    /** Short content still gets the full column: a list of short lines must not shrink and drift to the middle. */
    @Test
    fun weaveContentWidthFillsTheColumnEvenWhenItsContentIsNarrow() {
        compose.setContent {
            Themed {
                Column {
                    for ((tag, width) in listOf("phone" to 411.dp, "tablet" to 1280.dp)) {
                        Box(Modifier.requiredWidth(width).testTag(tag)) {
                            Column(Modifier.weaveContentWidth()) { Box(Modifier.size(40.dp).testTag("$tag-short")) }
                        }
                    }
                }
            }
        }
        compose.waitForIdle()
        assertEquals(0f, bounds("phone-short").left.value - bounds("phone").left.value, 0.01f)
        assertEquals(320f, bounds("tablet-short").left.value - bounds("tablet").left.value, 0.01f)
    }
}
