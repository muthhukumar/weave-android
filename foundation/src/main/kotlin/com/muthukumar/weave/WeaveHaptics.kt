package com.muthukumar.weave

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView

/** Haptics setting: Full, Subtle (only key moments), Off. Set on the theme. */
public enum class WeaveHapticsLevel { Full, Subtle, Off }

/**
 * Named haptic moments. Each maps to the closest platform constant with fallbacks for older APIs.
 * Use `Weave.haptics.confirm()` etc.; never call `performHapticFeedback` directly.
 */
@Stable
public class WeaveHaptics internal constructor(private val view: View, private val level: WeaveHapticsLevel) {
    private fun perform(constant: Int, key: Boolean) {
        if (level == WeaveHapticsLevel.Off || (level == WeaveHapticsLevel.Subtle && !key)) return
        view.performHapticFeedback(constant)
    }

    // Each constant is chosen behind an explicit SDK_INT check (newer constants fall back on older devices).

    /** Something completed or was confirmed. */
    public fun confirm(): Unit = perform(
        if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.VIRTUAL_KEY, key = true,
    )

    /** Something was refused (validation error). */
    public fun reject(): Unit = perform(
        if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.REJECT else HapticFeedbackConstants.LONG_PRESS, key = true,
    )

    /** A swipe or drag crossed its action threshold. */
    public fun threshold(): Unit = perform(
        if (Build.VERSION.SDK_INT >= 34) HapticFeedbackConstants.GESTURE_THRESHOLD_ACTIVATE else HapticFeedbackConstants.CLOCK_TICK,
        key = true,
    )

    /** A drag picked something up. */
    public fun pickUp(): Unit = perform(HapticFeedbackConstants.LONG_PRESS, key = true)

    /** A drag or swipe ended. */
    public fun gestureEnd(): Unit = perform(
        if (Build.VERSION.SDK_INT >= 30) HapticFeedbackConstants.GESTURE_END else HapticFeedbackConstants.CLOCK_TICK, key = false,
    )

    /** Moved across a slot, date or step. */
    public fun tick(): Unit = perform(
        if (Build.VERSION.SDK_INT >= 34) HapticFeedbackConstants.SEGMENT_TICK else HapticFeedbackConstants.CLOCK_TICK, key = false,
    )

    /** Fine-grained scrubbing (wheels, sliders). */
    public fun frequentTick(): Unit = perform(
        if (Build.VERSION.SDK_INT >= 34) HapticFeedbackConstants.SEGMENT_FREQUENT_TICK else HapticFeedbackConstants.CLOCK_TICK,
        key = false,
    )

    /** A switch or checkbox changed. */
    public fun toggle(on: Boolean): Unit = perform(
        when {
            Build.VERSION.SDK_INT < 34 -> HapticFeedbackConstants.CLOCK_TICK
            on -> HapticFeedbackConstants.TOGGLE_ON
            else -> HapticFeedbackConstants.TOGGLE_OFF
        },
        key = false,
    )

    /** Something was saved. */
    public fun saved(): Unit = perform(HapticFeedbackConstants.CONTEXT_CLICK, key = true)
}

@Composable
internal fun rememberWeaveHaptics(level: WeaveHapticsLevel): WeaveHaptics {
    val view = LocalView.current
    return remember(view, level) { WeaveHaptics(view, level) }
}
