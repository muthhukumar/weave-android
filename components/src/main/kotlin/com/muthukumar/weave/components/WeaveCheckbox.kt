package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveIndication
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface

/**
 * A checkbox, optionally with a label that is part of the touch target. The box fills and the check
 * fades in, with a toggle haptic; that is the feedback, so it does not ripple.
 *
 * @param checked whether it is ticked.
 * @param onCheckedChange called with the new state.
 * @param modifier applied to the row.
 * @param label optional text after the box.
 * @param enabled false mutes it and ignores taps.
 */
@WeaveComponent(WeaveCategory.Inputs, since = "0.1.0")
@Composable
public fun WeaveCheckbox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    enabled: Boolean = true,
) {
    val c = Weave.colors
    val haptics = Weave.haptics
    val on = if (enabled) c.accent else c.textDisabled
    // NoRipple: the box filling is the feedback. The row (box and label) is the touch target.
    WeaveSurface(
        WeaveAction.Toggle(checked, { haptics.toggle(it); onCheckedChange(it) }, Role.Checkbox),
        WeaveIndication.NoRipple,
        modifier.heightIn(min = Weave.size.touchMin),
        enabled = enabled,
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Weave.space.space3),
        ) {
            WeaveSurface(
                Modifier.size(Weave.size.iconMd),
                shape = Weave.shapes.indicator,
                ground = if (checked) on else Color.Transparent,
                border = if (checked) on else c.borderStrong,
                borderWidth = Weave.space.space05,
                contentAlignment = Alignment.Center,
            ) {
                WeaveIcon(Weave.icons.check, contentDescription = null, tint = if (checked) c.onAccent else Color.Transparent, size = Weave.size.iconSm)
            }
            WeaveVisible(label) { WeaveText(it, color = if (enabled) c.text else c.textDisabled) }
        }
    }
}

@Preview
@Composable
private fun WeaveCheckboxPreview() {
    WeavePreview { WeaveCheckbox(checked = true, onCheckedChange = {}, label = "Don't ask again") }
}
