package com.muthukumar.weave.components

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.contentOn

/**
 * A small pill label: "Pro", "Beta", "Recommended", a count. Tinted by [tone].
 *
 * @param text the label, one or two words.
 * @param modifier applied to the badge.
 * @param tone Neutral (grey), Accent, Warning…; colour changes cross-fade.
 * @param solid true fills with the tone's strong colour (for counts and "New").
 */
@WeaveComponent(WeaveCategory.Display, since = "0.1.0")
@Composable
public fun WeaveBadge(
    text: String,
    modifier: Modifier = Modifier,
    tone: WeaveTone = WeaveTone.Neutral,
    solid: Boolean = false,
) {
    val (tint, content) = tone.colors()
    val c = Weave.colors
    val ground = if (solid) tone.fill() else tint
    WeaveSurface(
        modifier,
        shape = Weave.shapes.pill,
        ground = ground,
        contentColor = if (solid) c.contentOn(ground) else content,
    ) {
        WeaveText(text, Modifier.padding(horizontal = Weave.space.space2, vertical = Weave.space.space05), style = Weave.type.caption, maxLines = 1)
    }
}

@Preview
@Composable
private fun WeaveBadgePreview() {
    WeavePreview { WeaveBadge("Beta", tone = WeaveTone.Accent) }
}
