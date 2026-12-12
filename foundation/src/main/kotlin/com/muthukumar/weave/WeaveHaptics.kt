package com.muthukumar.weave

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback

/**
 * Whether Weave gives haptic feedback here. `WeaveTheme(hapticsEnabled = …)` sets it for the app; provide false
 * around one part of the UI to silence only that part. The system's own touch-feedback setting always wins.
 */
public val LocalWeaveHapticsEnabled: ProvidableCompositionLocal<Boolean> = staticCompositionLocalOf { true }

/**
 * The haptic grammar: one name per meaning, each a Compose [HapticFeedbackType]. Core components already play
 * theirs (switches, chips, tabs, sliders, copy, …), so never add a second one to a component. An app calls these
 * for moments only it knows: `Weave.haptics.confirm()` when a task was created, `Weave.haptics.reject()` when a form
 * is refused. Plain row taps, scrolling, Back and cancel buttons stay silent.
 */
@Stable
public class WeaveHaptics internal constructor(private val feedback: HapticFeedback?) {
    private fun perform(type: HapticFeedbackType) {
        feedback?.performHapticFeedback(type)
    }

    /** Something completed: created, sent, copied. */
    public fun confirm(): Unit = perform(HapticFeedbackType.Confirm)

    /** Something was refused (a form with errors) or destroyed (a confirmed delete). */
    public fun reject(): Unit = perform(HapticFeedbackType.Reject)

    /** A pull or swipe crossed the point where letting go acts. */
    public fun threshold(): Unit = perform(HapticFeedbackType.GestureThresholdActivate)

    /** A long press took hold: a tooltip opened, a row was picked up. */
    public fun longPress(): Unit = perform(HapticFeedbackType.LongPress)

    /** A drag ended: a row was dropped, a sheet was thrown away. */
    public fun gestureEnd(): Unit = perform(HapticFeedbackType.GestureEnd)

    /** A choice moved to another option: a tab, a chip, a step. */
    public fun tick(): Unit = perform(HapticFeedbackType.SegmentTick)

    /** One of many quick steps while scrubbing: a slider's detents. */
    public fun frequentTick(): Unit = perform(HapticFeedbackType.SegmentFrequentTick)

    /** A switch or checkbox changed. */
    public fun toggle(on: Boolean): Unit = perform(if (on) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)

    internal companion object {
        /** What `Weave.haptics` is while haptics are off. */
        val Silent = WeaveHaptics(null)
    }
}

@Composable
internal fun rememberWeaveHaptics(): WeaveHaptics {
    val feedback = LocalHapticFeedback.current
    return remember(feedback) { WeaveHaptics(feedback) }
}
