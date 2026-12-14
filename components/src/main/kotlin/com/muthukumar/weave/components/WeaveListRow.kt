package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveIndication
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.weaveItemShape

/**
 * One row of a list or settings screen: optional leading icon or avatar, a title and subtitle, and a
 * trailing value, chevron or control. A tap ripples across the row (no scale) in its own shape: square inside
 * a [WeaveGroup], whose outer corners clip it; rounded on its own. Inside a group rows sit on the group's
 * surface.
 *
 * @param title the main text.
 * @param modifier applied to the row.
 * @param subtitle a second line in the secondary colour.
 * @param value a trailing value ("On", "3 items") in the secondary colour.
 * @param chevron true shows a trailing chevron: the row opens another screen.
 * @param leading an optional leading slot (a [WeaveIcon], [WeaveIconTile] or [WeaveAvatar]).
 * @param trailing an optional trailing slot (a [WeaveSwitch], [WeaveBadge], [WeaveProgressRing]).
 * @param control an optional control for this setting on a line of its own, as wide as the row's content (a slider).
 *   The row spaces it: do not pad it.
 * @param onClick makes the row tappable.
 * @param enabled false greys the text and ignores taps.
 * @param quiet true writes the title in the secondary colour: a value that isn't set yet ("Add deadline").
 * @param selected makes the row one choice of several: true shows a check at the end, false is a choice not taken,
 *   null (the default) is an ordinary row.
 */
@WeaveComponent(WeaveCategory.Layout, since = "0.1.0")
@Composable
public fun WeaveListRow(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    value: String? = null,
    chevron: Boolean = false,
    leading: (@Composable () -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    control: (@Composable () -> Unit)? = null,
    quiet: Boolean = false,
    selected: Boolean? = null,
) {
    val titleColor = when {
        !enabled -> Weave.colors.textDisabled
        quiet -> Weave.colors.textSecondary
        else -> Weave.colors.text
    }
    val shape = weaveItemShape()
    val rowModifier = modifier.fillMaxWidth().heightIn(min = Weave.size.rowHeight)
    val row: @Composable BoxScope.() -> Unit = {
        val inset = Weave.space.space2
        Column(Modifier.fillMaxWidth().padding(horizontal = Weave.space.space4)) {
            Row(
                // With a control below, the title keeps the place it has in every other row; the control's own touch
                // area brings the space between them.
                Modifier.fillMaxWidth().heightIn(min = if (control == null) Dp(0f) else Weave.size.rowHeight - inset),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(Weave.space.space3),
            ) {
                val text = Modifier.padding(top = inset, bottom = if (control == null) inset else Dp(0f))
                WeaveVisible(leading, text) { it() }
                Column(text.weight(1f)) {
                    WeaveText(title, color = titleColor, maxLines = 2)
                    WeaveVisible(subtitle) { WeaveText(it, style = Weave.type.caption, color = Weave.colors.textSecondary, maxLines = 2) }
                }
                WeaveVisible(value) { WeaveText(it, style = Weave.type.callout, color = Weave.colors.textSecondary, maxLines = 1) }
                // A switch is already as tall as a finger: the text's inset on top of it would make its row taller than
                // the rows around it.
                WeaveVisible(trailing, Modifier.padding(vertical = Weave.space.space1)) { it() }
                WeaveVisible(Weave.icons.chevron.takeIf { chevron }) { WeaveIcon(it, contentDescription = null, tint = Weave.colors.textTertiary, size = Weave.size.iconSm) }
                WeaveVisible(Weave.icons.check.takeIf { selected == true }) { WeaveIcon(it, contentDescription = null, tint = Weave.colors.accentText) }
            }
            // As much room under the control as the title has above it, so it never touches the next row.
            WeaveVisible(control, Modifier.padding(bottom = Weave.space.space3)) { it() }
        }
    }
    if (onClick != null) {
        WeaveSurface(
            if (selected == null) WeaveAction.Click(onClick) else WeaveAction.Select(selected, onClick, Role.RadioButton),
            WeaveIndication.TonalRipple, rowModifier,
            enabled = enabled, shape = shape, contentColor = Weave.colors.text, contentAlignment = Alignment.CenterStart, content = row,
        )
    } else {
        WeaveSurface(rowModifier, shape = shape, contentColor = Weave.colors.text, contentAlignment = Alignment.CenterStart, content = row)
    }
}

@Preview
@Composable
private fun WeaveListRowPreview() {
    WeavePreview { WeaveListRow("Notifications", subtitle = "Daily summary at 9:00", chevron = true, onClick = {}) }
}
