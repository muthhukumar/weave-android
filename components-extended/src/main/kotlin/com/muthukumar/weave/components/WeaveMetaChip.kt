package com.muthukumar.weave.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveChanged
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview

/**
 * A small piece of meta text with an optional icon — a date, an author, a place — for the footer of a card or a row.
 * It has no ground and no padding of its own, so it reads as the fine print it is and lines up with the text above it.
 *
 * Use it for facts about the thing beside it. Don't use it for something tappable (a filter or a tag to pick is
 * [WeaveChip]), and don't use it for a label that should stand out: a pill with a ground is [WeaveBadge].
 *
 * @param text the label.
 * @param modifier applied to the chip.
 * @param icon an optional icon from `Weave.icons`, decorative (the text says it); it opens and closes with the
 *   theme's motion, width and all.
 * @param color the colour of the label and the icon, for a tag or a status ("Overdue" in `danger`); the ground is
 *   whatever the chip sits on.
 */
@WeaveComponent(WeaveCategory.Display, since = "0.1.0", keywords = ["meta", "caption", "date", "author", "location", "footer"])
@WeaveChanged("0.2.0", "Loses the ground and the horizontal padding: the icon and the caption are fine print now.")
@Composable
public fun WeaveMetaChip(
    text: String,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    color: Color = Weave.colors.textSecondary,
) {
    // The last icon stays drawn while the space round it closes.
    val shown = remember { LastIcon() }
    if (icon != null) shown.value = icon
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        // The icon opens and closes across as well as down: a row has to give up the width it took.
        AnimatedVisibility(
            visible = icon != null,
            enter = fadeIn(Weave.motion.enter()) + expandHorizontally(Weave.motion.snappy()),
            exit = fadeOut(Weave.motion.enter()) + shrinkHorizontally(Weave.motion.snappy()),
        ) {
            // Its gap goes with it, or the word would jump the last 4dp.
            shown.value?.let { WeaveIcon(it, contentDescription = null, modifier = Modifier.padding(end = Weave.space.space1), tint = color, size = Weave.size.iconSm) }
        }
        WeaveText(text, style = Weave.type.caption, color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

/** The icon last drawn, so it is still there while its place collapses. */
private class LastIcon {
    var value: ImageVector? = null
}

@Preview
@Composable
private fun WeaveMetaChipPreview() {
    WeavePreview { WeaveMetaChip("Dec 11", icon = Weave.icons.calendar) }
}

@Preview
@Composable
private fun WeaveMetaChipColorsPreview() {
    WeavePreview {
        Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
            WeaveMetaChip("Ada Lovelace")
            WeaveMetaChip("Overdue", icon = Weave.icons.warning, color = Weave.colors.dangerText)
        }
    }
}