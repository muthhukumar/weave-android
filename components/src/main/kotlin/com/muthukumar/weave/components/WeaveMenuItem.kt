package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveIndication
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.components.internal.LocalMenuSelection

/**
 * One row of a [WeaveMenu]: an optional icon, the label and subtitle, and a check when selected.
 * Selected rows get a soft accent tint; danger rows are red.
 *
 * @param text the label.
 * @param onClick called on tap.
 * @param modifier applied to the row.
 * @param icon an optional leading icon.
 * @param subtitle an optional second line.
 * @param selected marks the current choice.
 * @param danger a destructive item ("Delete").
 */
@WeaveComponent(WeaveCategory.Overlays, since = "0.1.0")
@Composable
public fun WeaveMenuItem(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    subtitle: String? = null,
    selected: Boolean = false,
    danger: Boolean = false,
) {
    val c = Weave.colors
    // Outside a menu an item owns its selection alone.
    val group = LocalMenuSelection.current ?: rememberSelectionGroup()
    val key = group.member(selected)
    // Inset, rounded rows: the selected tint and the ripple sit inside the menu's padding, never on its edge.
    WeaveSurface(
        WeaveAction.Click(onClick),
        WeaveIndication.TonalRipple,
        ground = { group.color(key, c.accentSubtle, Color.Transparent) },
        modifier = modifier.fillMaxWidth().heightIn(min = Weave.size.touchMin),
        shape = Weave.shapes.control,
        contentColor = if (danger) c.danger else c.text,
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = Weave.space.space3),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Weave.space.space3),
        ) {
            WeaveVisible(icon) { WeaveIcon(it, contentDescription = null, size = Weave.size.iconSm) }
            Column(Modifier.weight(1f)) {
                WeaveText(text, maxLines = 1)
                WeaveVisible(subtitle) { WeaveText(it, style = Weave.type.caption, color = c.textSecondary, maxLines = 1) }
            }
            WeaveIcon(Weave.icons.check, contentDescription = null, tint = { group.color(key, c.accent, Color.Transparent) }, size = Weave.size.iconSm)
        }
    }
}

@Preview
@Composable
private fun WeaveMenuItemPreview() {
    WeavePreview { WeaveMenuItem("Sort by date", onClick = {}, icon = Weave.icons.sort, selected = true) }
}
