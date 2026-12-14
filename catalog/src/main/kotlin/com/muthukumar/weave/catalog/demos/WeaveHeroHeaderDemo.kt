package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveFormat
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.WeaveAvatar
import com.muthukumar.weave.components.WeaveAvatarSize
import com.muthukumar.weave.components.WeaveAvatarStack
import com.muthukumar.weave.components.WeaveButton
import com.muthukumar.weave.components.WeaveButtonKind
import com.muthukumar.weave.components.WeaveHeroAlignment
import com.muthukumar.weave.components.WeaveHeroHeader
import com.muthukumar.weave.components.WeaveHeroStat
import com.muthukumar.weave.components.WeaveIconTile
import com.muthukumar.weave.components.WeaveStatusDot
import com.muthukumar.weave.components.WeaveText
import com.muthukumar.weave.components.WeaveToggleButton
import java.util.Locale

/** The catalog demo of [WeaveHeroHeader]: a person, a project, a centred header and a stack in the meta line. */
@Composable
internal fun WeaveHeroHeaderDemo() {
    var following by remember { mutableStateOf(false) }
    var centredFollowing by remember { mutableStateOf(false) }
    val colors = Weave.colors
    val cover = remember(colors) {
        HeroCoverPainter(sky = colors.warning, sea = colors.accent, sun = colors.background, boat = colors.danger)
    }
    val followers = WeaveFormat.number(124500.0, locale = Locale.forLanguageTag("en-IN"))
    DemoColumn {
        DemoSection("Profile") {
            WeaveHeroHeader(
                title = "Priya Raman",
                subtitle = "Illustrator in Chennai",
                meta = {
                    Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2), verticalAlignment = Alignment.CenterVertically) {
                        WeaveStatusDot(Weave.colors.success)
                        WeaveText("Open for work", style = Weave.type.caption, color = Weave.colors.textSecondary)
                    }
                },
                leading = { WeaveAvatar("Priya Raman", size = WeaveAvatarSize.Xl) },
                media = {
                    Image(painter = cover, contentDescription = null, modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
                },
                stats = listOf(
                    WeaveHeroStat("Followers", followers, onClick = {}),
                    WeaveHeroStat("Following", WeaveFormat.number(312.0, locale = Locale.forLanguageTag("en-IN"))),
                    WeaveHeroStat("Sets", "48"),
                ),
                actions = {
                    WeaveToggleButton("Follow", following, { following = it }, checkedText = "Following")
                    WeaveButton("Message", {}, kind = WeaveButtonKind.Secondary)
                },
            )
        }
        DemoSection("Project") {
            WeaveHeroHeader(
                title = "November sketches",
                subtitle = "A weekend set from the studio in Madurai",
                meta = {
                    Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2), verticalAlignment = Alignment.CenterVertically) {
                        WeaveStatusDot(Weave.colors.success)
                        WeaveText("Shared with குழு", style = Weave.type.caption, color = Weave.colors.textSecondary)
                    }
                },
                leading = { WeaveIconTile(Weave.icons.palette) },
                stats = listOf(
                    WeaveHeroStat("Works", "24"),
                    WeaveHeroStat("Views", WeaveFormat.number(1204.0, locale = Locale.forLanguageTag("en-IN"))),
                ),
                actions = { WeaveButton("Open set", {}) },
            )
        }
        DemoSection("Centred") {
            WeaveHeroHeader(
                title = "முத்து குமார்",
                subtitle = "Photographer, Kochi",
                leading = { WeaveAvatar("முத்து குமார்", size = WeaveAvatarSize.Lg) },
                stats = listOf(
                    WeaveHeroStat("Followers", followers, onClick = {}),
                    WeaveHeroStat("Following", "312"),
                ),
                actions = {
                    WeaveToggleButton("Follow", centredFollowing, { centredFollowing = it }, checkedText = "Following")
                    WeaveButton("Message", {}, kind = WeaveButtonKind.Secondary)
                },
                alignment = WeaveHeroAlignment.Center,
            )
        }
        DemoSection("With a stack") {
            WeaveHeroHeader(
                title = "Weekend to the harbour",
                subtitle = "Chennai, Saturday morning",
                meta = {
                    Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2), verticalAlignment = Alignment.CenterVertically) {
                        WeaveAvatarStack(listOf("Priya Raman", "अनिल शर्मा", "Meera Nair"))
                        WeaveText("3 going", style = Weave.type.caption, color = Weave.colors.textSecondary)
                    }
                },
                stats = listOf(
                    WeaveHeroStat("Going", "3"),
                    WeaveHeroStat("Maybe", "2"),
                ),
            )
        }
    }
}

/** A 2:1 harbour cover: sky over a sea band with a low sun. */
private class HeroCoverPainter(
    private val sky: Color,
    private val sea: Color,
    private val sun: Color,
    private val boat: Color,
) : Painter() {
    override val intrinsicSize: Size = Size(320f, 160f)

    override fun DrawScope.onDraw() {
        drawRect(sky)
        drawRect(sea, topLeft = Offset(0f, size.height * 0.55f), size = Size(size.width, size.height * 0.45f))
        drawCircle(sun, radius = size.height * 0.14f, center = Offset(size.width * 0.72f, size.height * 0.55f))
        drawRect(boat, topLeft = Offset(size.width * 0.12f, size.height * 0.62f), size = Size(size.width * 0.16f, size.height * 0.1f))
    }
}
