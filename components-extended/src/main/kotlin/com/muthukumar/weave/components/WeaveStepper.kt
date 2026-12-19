package com.muthukumar.weave.components

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveIndication
import com.muthukumar.weave.WeaveInteraction
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.weaveInteractive
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * A number with minus and plus buttons; as it changes each digit rolls on its own like [WeaveRollingNumber]
 * (up when it grows, down when it shrinks), without clipping. The buttons keep one 48 dp touch target and one
 * 44 dp visible shape at every value, where at the ends of [range] they are muted; holding a button repeats
 * slowly at first and then more quickly, ticking once per step; a scroll or a finger that leaves the button stops
 * it. Inside a row, keep `space3` between the label and the stepper.
 *
 * @param value the current number.
 * @param onValueChange called with the new number.
 * @param modifier applied to the row.
 * @param range the allowed numbers.
 * @param step how much one step changes it.
 */
@WeaveComponent(WeaveCategory.Inputs, since = "0.1.0", keywords = ["stepper", "number", "counter", "plus", "minus"])
@Composable
public fun WeaveStepper(
    value: Int,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    range: IntRange = 0..99,
    step: Int = 1,
) {
    val c = Weave.colors
    val haptics = Weave.haptics
    val currentValue by rememberUpdatedState(value)
    val currentOnChange by rememberUpdatedState(onValueChange)
    val currentRange by rememberUpdatedState(range)
    fun stepTo(next: Int): Boolean {
        val target = next.coerceIn(currentRange)
        if (target == currentValue) return false
        haptics.tick()
        currentOnChange(target)
        return true
    }
    val decrease = value > range.first
    val increase = value < range.last
    WeaveSurface(
        modifier.heightIn(min = Weave.size.touchMin),
        shape = Weave.shapes.pill,
        ground = c.controlGround,
        border = c.border,
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
        ) {
            StepperButton(
                icon = Weave.icons.minus,
                description = "Decrease",
                enabled = decrease,
                onStep = { stepTo(currentValue - step) },
            )
            Box(Modifier.widthIn(min = Weave.space.space8), contentAlignment = Alignment.Center) {
                WeaveRollingNumber("$value", style = Weave.type.titleSmall)
            }
            StepperButton(
                icon = Weave.icons.add,
                description = "Increase",
                enabled = increase,
                onStep = { stepTo(currentValue + step) },
            )
        }
    }
}

@Composable
private fun StepperButton(
    icon: ImageVector,
    description: String,
    enabled: Boolean,
    onStep: () -> Unit,
) {
    val c = Weave.colors
    val latestStep by rememberUpdatedState(onStep)
    val hold = remember { StepperHold() }
    val source = remember { MutableInteractionSource() }
    val view = LocalViewConfiguration.current
    val holdDelay = view.longPressTimeoutMillis
    val slow = (holdDelay / 2L).coerceAtLeast(1L)
    val quick = (holdDelay / 4L).coerceAtLeast(1L)
    Box(
        Modifier
            .size(Weave.size.touchMin)
            .pointerInput(enabled, holdDelay, slow, quick) {
                hold.suppressClick = false
                if (!enabled) return@pointerInput
                coroutineScope {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        val id = down.id
                        val start = down.position
                        var downNow = true
                        var repeats = 0
                        val repeatJob = launch {
                            delay(holdDelay)
                            if (!downNow) return@launch
                            hold.suppressClick = true
                            while (true) {
                                latestStep()
                                repeats++
                                delay(if (repeats < 3) slow else quick)
                            }
                        }
                        try {
                            var firstPass = true
                            while (downNow) {
                                val event = awaitPointerEvent(PointerEventPass.Final)
                                val change = event.changes.firstOrNull { it.id == id } ?: break
                                if (firstPass) {
                                    // The down event's own Final pass also reaches here; the press is not a scroll yet.
                                    firstPass = false
                                    if (!change.pressed) break
                                    continue
                                }
                                if (!change.pressed || change.isConsumed) break
                                if ((change.position - start).getDistance() > viewConfiguration.touchSlop) break
                                val p = change.position
                                if (p.x < 0f || p.y < 0f || p.x > size.width || p.y > size.height) break
                            }
                        } finally {
                            downNow = false
                            repeatJob.cancel()
                        }
                        launch {
                            withFrameNanos { }
                            hold.suppressClick = false
                        }
                    }
                }
            }
            .weaveInteractive(
                WeaveAction.Click({
                    if (hold.suppressClick) hold.suppressClick = false else latestStep()
                }, label = description),
                source,
                enabled,
            ),
        contentAlignment = Alignment.Center,
    ) {
        WeaveSurface(
            Modifier.size(Weave.size.controlMd),
            shape = Weave.shapes.pill,
            ground = Color.Transparent,
            contentColor = if (enabled) c.text else c.textTertiary,
            contentAlignment = Alignment.Center,
            interaction = remember(source) { WeaveInteraction(source, WeaveIndication.PressScale, pressScale = 0.88f) },
        ) {
            WeaveIcon(icon, contentDescription = description, size = Weave.size.iconMd)
        }
    }
}

private class StepperHold {
    var suppressClick = false
}

@Preview
@Composable
private fun WeaveStepperPreview() {
    WeavePreview { WeaveStepper(3, {}) }
}
