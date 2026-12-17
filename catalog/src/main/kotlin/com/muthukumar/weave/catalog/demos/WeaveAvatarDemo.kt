package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.painter.Painter
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveLift
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.WeaveAvatar
import com.muthukumar.weave.components.WeaveAvatarSize
import com.muthukumar.weave.components.WeavePresence
import com.muthukumar.weave.components.WeaveText

/** The catalog demo of [WeaveAvatar]: every size, the initials it takes, colours, presence, pictures and the button. */
@Composable
internal fun WeaveAvatarDemo() {
    var edits by remember { mutableIntStateOf(0) }
    val colors = Weave.colors
    val picture = remember(colors) { SunsetPainter(sea = colors.accent, sky = colors.warning, sun = colors.background) }
    DemoColumn {
        DemoSection("Sizes") {
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space3), verticalAlignment = Alignment.CenterVertically) {
                for (size in WeaveAvatarSize.entries) WeaveAvatar("Ada Lovelace", size = size)
            }
        }
        DemoSection("Initials and pictures") {
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space3), verticalAlignment = Alignment.CenterVertically) {
                // Two words: the first letter of each. One word: one letter. A picture covers the initials.
                WeaveAvatar("Ada Lovelace", size = WeaveAvatarSize.Lg)
                WeaveAvatar("Grace", size = WeaveAvatarSize.Lg)
                WeaveAvatar("Product team", size = WeaveAvatarSize.Lg, picture = picture)
            }
        }
        DemoSection("Colours") {
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space3), verticalAlignment = Alignment.CenterVertically) {
                for (index in 0 until 4) {
                    WeaveAvatar(
                        "Project ${index + 1}",
                        size = WeaveAvatarSize.Md,
                        color = Weave.colors.paletteColor(index),
                    )
                }
            }
        }
        DemoSection("Presence") {
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space3), verticalAlignment = Alignment.CenterVertically) {
                for (state in WeavePresence.entries) WeaveAvatar("Ada Lovelace", presence = state)
            }
            // The same dots on a card: the gap round a dot is cut out of the avatar, so the card shows through it.
            WeaveSurface(ground = Weave.colors.surfaceRaised, shape = Weave.shapes.container, lift = WeaveLift.Raised) {
                Row(
                    Modifier.padding(Weave.space.cardInset),
                    horizontalArrangement = Arrangement.spacedBy(Weave.space.space3),
                ) {
                    for (state in listOf(WeavePresence.Online, WeavePresence.Away, WeavePresence.Busy)) {
                        WeaveAvatar("Ada Lovelace", presence = state)
                    }
                }
            }
        }
        DemoSection("Edit") {
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space4), verticalAlignment = Alignment.CenterVertically) {
                for (size in listOf(WeaveAvatarSize.Md, WeaveAvatarSize.Lg, WeaveAvatarSize.Xl)) {
                    WeaveAvatar("Ada Lovelace", size = size, onEdit = { edits++ })
                }
            }
            if (edits > 0) WeaveText("Photo updated", style = Weave.type.caption, color = Weave.colors.textSecondary)
        }
    }
}

/** A 2:1 picture, so the centre crop is visible: a sun setting over a sea. */
private class SunsetPainter(private val sea: Color, private val sky: Color, private val sun: Color) : Painter() {
    override val intrinsicSize: Size = Size(200f, 100f)

    override fun DrawScope.onDraw() {
        drawRect(sky)
        drawRect(sea, topLeft = Offset(0f, size.height * 0.55f), size = Size(size.width, size.height * 0.45f))
        drawCircle(sun, radius = size.height * 0.16f, center = Offset(size.width / 2f, size.height * 0.55f))
    }
}