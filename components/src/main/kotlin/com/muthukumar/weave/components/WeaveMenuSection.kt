package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.weaveHeading

/**
 * A titled group of menu rows: the title in the theme's section style (capitals in the overline style when the theme
 * capitalises headers, as written in the label style otherwise) and the rows under it.
 *
 * A section with no visible rows shows nothing at all, not a lone title: put rows in it conditionally and the title
 * follows them.
 *
 * @param title the group's name; null draws no title.
 * @param modifier applied to the group.
 * @param content the rows, usually [WeaveMenuItem]s and [WeaveSubmenuItem]s.
 */
@WeaveComponent(WeaveCategory.Overlays, since = "0.2.0", keywords = ["menu section", "group", "title", "heading", "menu"])
@Composable
public fun WeaveMenuSection(
    title: String?,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    // The rows decide the title: measured, so an empty section draws nothing (its title is not composed at all).
    var rowsShown by remember { mutableStateOf(false) }
    Column(modifier) {
        if (title != null && rowsShown) {
            val upper = Weave.style.uppercaseHeaders
            WeaveText(
                if (upper) title.uppercase() else title,
                Modifier
                    .padding(start = Weave.space.space3, end = Weave.space.space3, top = Weave.space.space2, bottom = Weave.space.space1)
                    .weaveHeading(),
                style = if (upper) Weave.type.overline else Weave.type.label,
                color = Weave.colors.textSecondary,
            )
        }
        Column(Modifier.onSizeChanged { rowsShown = it.height > 0 }, content = content)
    }
}

@Preview
@Composable
private fun WeaveMenuSectionPreview() {
    WeavePreview {
        WeaveMenuSection("Sort") {
            WeaveMenuItem("Newest first", {})
            WeaveMenuItem("Oldest first", {})
        }
    }
}
