package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview

/**
 * A number with minus and plus buttons; as it changes each digit rolls on its own (up when it grows,
 * down when it shrinks), clipped to the number's line. The buttons disable
 * at the ends of [range].
 *
 * @param value the current number.
 * @param onValueChange called with the new number.
 * @param modifier applied to the row.
 * @param range the allowed numbers.
 * @param step how much one tap changes it.
 */
@WeaveComponent(WeaveCategory.Inputs, since = "0.1.0")
@Composable
public fun WeaveStepper(
    value: Int,
    onValueChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    range: IntRange = 0..99,
    step: Int = 1,
) {
    val motion = Weave.motion
    val haptics = Weave.haptics
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        WeaveIconButton(Weave.icons.minus, "Decrease", onClick = {
            haptics.tick()
            onValueChange((value - step).coerceIn(range))
        }, enabled = value > range.first)
        Box(Modifier.width(Weave.space.space14), contentAlignment = Alignment.Center) {
            WeaveRollingNumber("$value")
        }
        WeaveIconButton(Weave.icons.add, "Increase", onClick = {
            haptics.tick()
            onValueChange((value + step).coerceIn(range))
        }, enabled = value < range.last)
    }
}

@Preview
@Composable
private fun WeaveStepperPreview() {
    WeavePreview { WeaveStepper(3, {}) }
}
