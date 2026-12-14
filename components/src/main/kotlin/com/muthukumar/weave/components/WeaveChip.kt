package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorProducer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveIndication
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.components.internal.LocalChipSelection

/**
 * A selectable chip for filters and tags. Selected chips take the accent's soft fill; a tap gives a haptic tick.
 *
 * @param text the label.
 * @param selected whether it is on.
 * @param onClick called on tap (toggle it).
 * @param modifier applied to the chip.
 * @param icon an optional leading icon, in the label's colour.
 * @param leading an optional slot before the label for something with its own colour: a project's dot, a small avatar.
 *   For a plain icon use [icon], which follows the selection.
 */
@WeaveComponent(WeaveCategory.Inputs, since = "0.1.0")
@Composable
public fun WeaveChip(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    leading: (@Composable () -> Unit)? = null,
) {
    val c = Weave.colors
    val haptics = Weave.haptics
    val group = LocalChipSelection.current
    val key = group?.member(selected)
    val label: @Composable (ColorProducer?) -> Unit = { ink ->
        Row(
            Modifier.padding(horizontal = Weave.space.space3),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Weave.space.space1),
        ) {
            WeaveVisible(leading) { it() }
            WeaveVisible(icon) {
                if (ink == null) WeaveIcon(it, contentDescription = null, size = Weave.size.iconSm) else WeaveIcon(it, contentDescription = null, tint = ink, size = Weave.size.iconSm)
            }
            if (ink == null) WeaveText(text, style = Weave.type.label, maxLines = 1) else WeaveText(text, ink, style = Weave.type.label, maxLines = 1)
        }
    }
    val action = WeaveAction.Select(selected, { if (group == null || !selected) haptics.tick(); onClick() }, Role.Checkbox)
    val size = modifier.heightIn(min = Weave.space.space8)
    // NoRipple: the fill changing is the feedback (a ripple on top read as a second highlight).
    if (group != null && key != null) {
        WeaveSurface(
            action,
            WeaveIndication.NoRipple,
            ground = { group.color(key, c.accentSubtle, Color.Transparent) },
            modifier = size,
            shape = Weave.shapes.pill,
            border = { group.color(key, c.accentSubtle, c.border) },
            contentAlignment = Alignment.CenterStart,
        ) { label { group.color(key, c.accentText, c.textSecondary) } }
    } else {
        WeaveSurface(
            action,
            WeaveIndication.NoRipple,
            size,
            shape = Weave.shapes.pill,
            ground = if (selected) c.accentSubtle else Color.Transparent,
            border = if (selected) c.accentSubtle else c.border,
            contentColor = if (selected) c.accentText else c.textSecondary,
            contentAlignment = Alignment.CenterStart,
        ) { label(null) }
    }
}

@Preview
@Composable
private fun WeaveChipPreview() {
    WeavePreview { WeaveChip("Today", selected = true, onClick = {}) }
}
