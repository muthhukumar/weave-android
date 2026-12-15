package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.muthukumar.weave.LocalWeaveHapticsEnabled
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveHaptics
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The haptic grammar: which control plays which [HapticFeedbackType], what stays silent, and the opt-outs. */
@RunWith(RobolectricTestRunner::class)
class WeaveHapticsTest {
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

    /** Runs [act] and checks it played exactly [expected], or nothing. */
    private fun plays(expected: HapticFeedbackType? = null, times: Int = 1, act: () -> Unit) {
        played.clear()
        act()
        compose.waitForIdle()
        assertEquals(if (expected == null) emptyList() else List(times) { expected }, played.toList())
    }

    private fun tap(text: String) = compose.onNodeWithText(text).performClick()

    @Test
    fun togglesPlayOnAndOff() {
        var on by mutableStateOf(false)
        var ticked by mutableStateOf(false)
        show {
            WeaveSwitch(on, { on = it }, Modifier.testTag("switch"))
            WeaveCheckbox(ticked, { ticked = it }, label = "Agree")
        }
        plays(HapticFeedbackType.ToggleOn) { compose.onNodeWithTag("switch").performClick() }
        plays(HapticFeedbackType.ToggleOff) { compose.onNodeWithTag("switch").performClick() }
        plays(HapticFeedbackType.ToggleOn) { tap("Agree") }
        plays(HapticFeedbackType.ToggleOff) { tap("Agree") }
    }

    /** Moving a choice ticks; tapping the option that is already chosen changes nothing, so it is silent. */
    @Test
    fun choicesTickWhenTheyMove() {
        var radio by mutableStateOf("Light")
        var segment by mutableStateOf("Day")
        var tab by mutableStateOf("Open")
        var nav by mutableStateOf("today")
        var chip by mutableStateOf(false)
        show {
            WeaveRadioList(listOf("Light", "Dark"), radio, { radio = it }, { it })
            WeaveSegmented(listOf("Day", "Week"), segment, { segment = it }, label = { it })
            WeaveTabs(listOf("Open", "Done"), tab, { tab = it }, tab = { WeaveTab(it) })
            WeaveChip("Urgent", chip, { chip = !chip })
            WeaveNavBar(listOf(WeaveNavItem("today", "Today", Weave.icons.check), WeaveNavItem("search", "Search", Weave.icons.search)), nav, { nav = it })
        }
        for (option in listOf("Dark", "Week", "Done")) {
            plays(HapticFeedbackType.SegmentTick) { tap(option) }
            plays { tap(option) }
        }
        plays(HapticFeedbackType.SegmentTick) { compose.onNodeWithContentDescription("Search").performClick() }
        plays { compose.onNodeWithContentDescription("Search").performClick() }
        plays(HapticFeedbackType.SegmentTick) { tap("Urgent") }
        plays(HapticFeedbackType.SegmentTick) { tap("Urgent") }
    }

    @Test
    fun onlyADestructiveConfirmationPlaysReject() {
        var danger by mutableStateOf(true)
        show { WeaveDialog(true, {}, "Delete project?", confirmText = "Go", danger = danger) }
        plays { tap("Cancel") }
        plays(HapticFeedbackType.Reject) { tap("Go") }
        danger = false
        plays { tap("Go") }
    }

    @Test
    fun plainActionsAreSilent() {
        show {
            WeaveTopBar("Page", onBack = {})
            WeaveListRow("Row", onClick = {})
            WeaveButton("Save", {})
            WeaveButton("Cancel", {}, kind = WeaveButtonKind.Secondary)
        }
        plays { compose.onNodeWithContentDescription("Back").performClick() }
        for (text in listOf("Row", "Save", "Cancel")) plays { tap(text) }
    }

    /** What apps call themselves maps one to one. */
    @Test
    fun vocabularyMapsToComposeTypes() {
        lateinit var haptics: WeaveHaptics
        show { haptics = Weave.haptics }
        compose.waitForIdle()
        plays(HapticFeedbackType.Confirm) { haptics.confirm() }
        plays(HapticFeedbackType.Reject) { haptics.reject() }
        plays(HapticFeedbackType.GestureThresholdActivate) { haptics.threshold() }
        plays(HapticFeedbackType.LongPress) { haptics.longPress() }
        plays(HapticFeedbackType.GestureEnd) { haptics.gestureEnd() }
        plays(HapticFeedbackType.SegmentTick) { haptics.tick() }
        plays(HapticFeedbackType.SegmentFrequentTick) { haptics.frequentTick() }
    }

    /** Off for the app, and off for one part of it; turning it back on works without a restart. */
    @Test
    fun turnedOffMeansSilent() {
        enabled = false
        var on by mutableStateOf(false)
        var segment by mutableStateOf("Day")
        var quiet by mutableStateOf(false)
        show {
            WeaveSwitch(on, { on = it }, Modifier.testTag("switch"))
            WeaveSegmented(listOf("Day", "Week"), segment, { segment = it }, label = { it })
            WeaveButton("Finish", Weave.haptics::confirm)
            CompositionLocalProvider(LocalWeaveHapticsEnabled provides false) { WeaveCheckbox(quiet, { quiet = it }, label = "Quiet") }
        }
        plays {
            compose.onNodeWithTag("switch").performClick()
            tap("Week")
            tap("Finish")
            tap("Quiet")
        }
        enabled = true
        plays(HapticFeedbackType.ToggleOff) { compose.onNodeWithTag("switch").performClick() }
        plays { tap("Quiet") }
    }
}
