package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface

/**
 * A small meta label with an optional icon (date, author, location) for card and row footers. Not tappable: for a
 * filter or a tag to pick, use `WeaveChip`.
 *
 * @param text the label.
 * @param modifier applied to the chip.
 * @param icon an optional icon from `Weave.icons`.
 * @param color the colour of the label and icon, for a tag or a status ("Overdue" in `danger`); the ground stays neutral.
 */
@WeaveComponent(WeaveCategory.Display, since = "0.1.0")
@Composable
public fun WeaveMetaChip(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    color: Color = Weave.colors.textSecondary,
) {
    WeaveSurface(modifier, shape = Weave.shapes.pill, ground = Weave.colors.surfaceRaised, contentColor = color) {
        Row(
            Modifier.padding(horizontal = Weave.space.space2, vertical = Weave.space.space05),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Weave.space.space1),
        ) {
            WeaveVisible(icon) { WeaveIcon(it, contentDescription = null, size = Weave.size.iconSm) }
            WeaveText(text, style = Weave.type.caption, maxLines = 1)
        }
    }
}

@Preview
@Composable
private fun WeaveMetaChipPreview() {
    WeavePreview { WeaveMetaChip("Dec 11", icon = Weave.icons.calendar) }
}
