package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.down
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.moveTo
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.up
import com.muthukumar.weave.Weave
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The haptics of the opt-in components: steps, detents, copy, long press. */
@RunWith(RobolectricTestRunner::class)
class WeaveExtendedHapticsTest {
    @get:Rule val compose = createComposeRule()

    private val played = mutableListOf<HapticFeedbackType>()
    private val recorder = object : HapticFeedback {
        override fun performHapticFeedback(hapticFeedbackType: HapticFeedbackType) {
            played += hapticFeedbackType
        }
    }
    private var enabled by mutableStateOf(true)

    private fun show(content: @Composable () -> Unit) = compose.setContent {
        CompositionLocalProvider(LocalHapticFeedback provides recorder) {
            NorthstarTheme(reduceMotion = true, hapticsEnabled = enabled) { Column { content() } }
        }
    }

    private fun plays(expected: HapticFeedbackType? = null, times: Int = 1, act: () -> Unit) {
        played.clear()
        act()
        compose.waitForIdle()
        assertEquals(if (expected == null) emptyList() else List(times) { expected }, played.toList())
    }

    /** Drags from the left edge to the right one in small moves. */
    private fun dragAcross(tag: String) = compose.onNodeWithTag(tag).performTouchInput {
        down(Offset(1f, centerY))
        for (i in 1..50) moveTo(Offset(width * i / 50f - 1f, centerY))
        up()
    }

    /** One tick per stop the finger crosses: none between stops, none on a continuous slider. */
    @Test
    fun sliderTicksOncePerStop() {
        var stepped by mutableStateOf(0f)
        var smooth by mutableStateOf(0f)
        show {
            WeaveSlider(stepped, { stepped = it }, Modifier.testTag("stepped"), steps = 3)
            WeaveSlider(smooth, { smooth = it }, Modifier.testTag("smooth"))
        }
        plays(HapticFeedbackType.SegmentFrequentTick, times = 4) { dragAcross("stepped") }
        assertEquals(1f, stepped, 0f)
        plays { dragAcross("smooth") }
        enabled = false
        stepped = 0f
        plays { dragAcross("stepped") }
    }

    @Test
    fun stepperCopyAndOptionSheet() {
        var count by mutableStateOf(1)
        var option by mutableStateOf("English")
        var sheet by mutableStateOf(false)
        show {
            WeaveStepper(count, { count = it })
            WeaveCopyButton("text")
            WeaveOptionSheet(sheet, { sheet = false }, "Language", listOf("English", "Tamil"), option, { option = it }, { it })
        }
        plays(HapticFeedbackType.SegmentTick) { compose.onNodeWithContentDescription("Increase").performClick() }
        plays(HapticFeedbackType.Confirm) { compose.onNodeWithText("Copy").performClick() }
        sheet = true
        compose.waitForIdle()
        plays(HapticFeedbackType.SegmentTick) { compose.onNodeWithText("Tamil").performClick() }
        plays { compose.onNodeWithText("Tamil").performClick() }
    }

    @Test
    fun tooltipPlaysLongPress() {
        show { WeaveTooltip("Pin to top", Modifier.testTag("anchor")) { WeaveIconButton(Weave.icons.pin, "Pin", {}) } }
        plays(HapticFeedbackType.LongPress) { compose.onNodeWithTag("anchor").performTouchInput { longClick() } }
    }
}
