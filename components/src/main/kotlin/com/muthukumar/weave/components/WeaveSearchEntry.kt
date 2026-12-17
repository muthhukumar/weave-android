package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveChanged
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveIndication
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface

/**
 * A tappable search entry: the open pill of [WeaveSearchField] as one button. It has the same pill shape, raised
 * ground, hairline border, search icon and placeholder, and a tap calls [onClick] to open a search screen. Use it at
 * the top of a browse screen, or whenever a field would only navigate; never draw one by hand.
 *
 * The entry is at least the touch target tall and fills its width. Its ripple is a tonal ripple in the pill's
 * shape; the placeholder stays on one line and ends in an ellipsis when the pill is narrow.
 *
 * @param placeholder the hint shown beside the search icon ("Search tasks and projects").
 * @param onClick called on tap: open the search screen.
 * @param modifier applied to the entry.
 * @param label the entry's screen-reader action label; by default it is [placeholder].
 */
@WeaveComponent(
    WeaveCategory.Inputs,
    since = "0.3.0",
    keywords = ["search", "search entry", "open search", "search screen", "find"],
)
@WeaveChanged("0.3.0", "New: a tappable search entry matching the open search pill.")
@Composable
public fun WeaveSearchEntry(
    placeholder: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String = placeholder,
) {
    val c = Weave.colors
    WeaveSurface(
        WeaveAction.Click(onClick, label = label),
        WeaveIndication.TonalRipple,
        modifier.fillMaxWidth().heightIn(min = Weave.size.touchMin),
        shape = Weave.shapes.pill,
        ground = c.surfaceRaised,
        border = c.border,
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            Modifier.fillMaxWidth().padding(start = Weave.space.space3, end = Weave.space.space4),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Weave.space.space2),
        ) {
            WeaveIcon(
                Weave.icons.search,
                contentDescription = null,
                tint = c.textSecondary,
                size = Weave.size.iconSm,
            )
            WeaveText(
                placeholder,
                Modifier.weight(1f),
                style = Weave.type.body,
                color = c.textTertiary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Preview
@Composable
private fun WeaveSearchEntryPreview() {
    WeavePreview { WeaveSearchEntry(placeholder = "Search tasks and projects", onClick = {}) }
}
