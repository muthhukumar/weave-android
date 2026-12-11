package com.muthukumar.weave.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAnimated
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview
import kotlin.math.abs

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
    @WeaveAnimated tone: WeaveTone = WeaveTone.Neutral,
    solid: Boolean = false,
) {
    val (soft, strong) = toneColors(tone)
    val c = Weave.colors
    val groundTarget = if (solid) (if (tone == WeaveTone.Neutral) c.text else strong) else soft
    val inkTarget = if (solid) c.background else strong
    val ground by snappyColor(groundTarget, "weave-badge-ground")
    val ink by snappyColor(inkTarget, "weave-badge-ink")
    Box(modifier.clip(Weave.shapes.pill).background(ground).padding(horizontal = Weave.space.space2, vertical = Weave.space.space05)) {
        WeaveText(text, style = Weave.type.caption, color = ink, maxLines = 1)
    }
}

@Preview
@Composable
private fun WeaveBadgePreview() {
    WeavePreview { WeaveBadge("Beta", tone = WeaveTone.Accent) }
}

/**
 * A round avatar: the picture when given, otherwise the person's initials on a solid colour picked from
 * the theme palette by their name (the same name always gets the same colour).
 *
 * @param name the person's or workspace's name; used for the initials and colour.
 * @param modifier applied to the avatar.
 * @param size the diameter.
 * @param picture an optional loaded picture; it fades in over the initials.
 */
@WeaveComponent(WeaveCategory.Display, since = "0.1.0")
@Composable
public fun WeaveAvatar(
    name: String,
    modifier: Modifier = Modifier,
    size: Dp = Weave.size.touchMin - Weave.space.space1,
    picture: Painter? = null,
) {
    val c = Weave.colors
    val fill = c.palette.getOrElse(abs(name.hashCode()) % c.palette.size.coerceAtLeast(1)) { c.accent }
    // Whichever of the theme's text and background colours reads better on the fill.
    val ink = if (contrast(c.background, fill) >= contrast(c.text, fill)) c.background else c.text
    val initials = name.split(' ').filter { it.isNotBlank() }.take(2).joinToString("") { it.first().uppercase() }
    Box(modifier.size(size).clip(Weave.shapes.pill).background(fill), contentAlignment = Alignment.Center) {
        WeaveText(initials, style = Weave.type.titleSmall, color = ink)
        WeaveVisible(picture) { WeaveImage(it, contentDescription = name, Modifier.fillMaxSize(), shape = Weave.shapes.pill) }
    }
}

/** WCAG contrast ratio of two opaque colours. */
private fun contrast(a: Color, b: Color): Float {
    val la = a.luminance()
    val lb = b.luminance()
    return (maxOf(la, lb) + 0.05f) / (minOf(la, lb) + 0.05f)
}

@Preview
@Composable
private fun WeaveAvatarPreview() {
    WeavePreview { WeaveAvatar("Ada Lovelace") }
}
