package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface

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
    val c = Weave.colors
    val haptics = Weave.haptics
    WeaveSurface(
        modifier.heightIn(min = Weave.size.touchMin),
        shape = Weave.shapes.pill,
        ground = c.controlGround,
        border = c.border,
        contentAlignment = Alignment.Center,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            WeaveIconButton(Weave.icons.minus, "Decrease", onClick = {
                haptics.tick()
                onValueChange((value - step).coerceIn(range))
            }, enabled = value > range.first, ground = false)
            Box(Modifier.widthIn(min = Weave.space.space8), contentAlignment = Alignment.Center) {
                WeaveRollingNumber("$value", style = Weave.type.titleSmall)
            }
            WeaveIconButton(Weave.icons.add, "Increase", onClick = {
                haptics.tick()
                onValueChange((value + step).coerceIn(range))
            }, enabled = value < range.last, ground = false)
        }
    }
}

@Preview
@Composable
private fun WeaveStepperPreview() {
    WeavePreview { WeaveStepper(3, {}) }
}
