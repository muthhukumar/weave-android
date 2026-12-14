package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePopup
import com.muthukumar.weave.WeavePopupPanel
import com.muthukumar.weave.WeavePopupPosition
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.components.internal.LocalMenuSelection

/**
 * A popover menu anchored to the element it sits next to: put it in the same `Box` as its trigger. It
 * grows out of the corner next to its trigger and shrinks back into it when it closes. Fill it with [WeaveMenuItem]s and [WeaveDivider]s.
 *
 * @param expanded whether it shows.
 * @param onDismiss called on outside tap or back.
 * @param modifier applied to the menu card.
 * @param matchAnchorWidth true makes the card exactly as wide as its anchor: for the choices of a field
 *   (`WeaveDropdownField`), which should read as one control. False: as wide as its widest item.
 * @param content the items.
 */
@WeaveComponent(WeaveCategory.Overlays, since = "0.1.0")
@Composable
public fun WeaveMenu(
    expanded: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    matchAnchorWidth: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    WeavePopup(
        expanded = expanded,
        onDismissRequest = onDismiss,
        position = WeavePopupPosition.Auto,
        alignment = Alignment.Start,
        matchAnchorWidth = matchAnchorWidth,
    ) { transition ->
        // Items register their selection as the menu opens (it appears at once); a change then hands over single-owner.
        val group = rememberSelectionGroup()
        WeavePopupPanel(
            transition,
            modifier = modifier,
            // As wide as its anchor, or as its widest item (never the whole window) and at least the minimum menu width.
            minWidth = if (matchAnchorWidth) Dp.Unspecified else Weave.space.space18 * 2 + Weave.space.space14,
            // Exactly as wide as its anchor: the space for the card's shadow stays off its sides.
            margin = if (matchAnchorWidth) PaddingValues(vertical = Weave.space.space1) else PaddingValues(Weave.space.space1),
        ) {
            CompositionLocalProvider(LocalMenuSelection provides group) {
                Column { content() }
            }
        }
    }
}

@Preview
@Composable
private fun WeaveMenuPreview() {
    WeavePreview { WeaveMenu(expanded = true, onDismiss = {}) { WeaveMenuItem("Rename", onClick = {}, icon = Weave.icons.edit) } }
}
