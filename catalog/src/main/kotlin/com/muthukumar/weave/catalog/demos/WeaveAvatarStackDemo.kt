package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.painter.Painter
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.WeaveAvatarSize
import com.muthukumar.weave.components.WeaveAvatarStack
import com.muthukumar.weave.components.WeaveText

/** The catalog demo of [WeaveAvatarStack]: sizes, the overflow tile, grounds, pictures and a tap. */
@Composable
internal fun WeaveAvatarStackDemo() {
    var opened by remember { mutableIntStateOf(0) }
    val colors = Weave.colors
    val picture = remember(colors) { StackSunsetPainter(sea = colors.accent, sky = colors.warning, sun = colors.background) }
    val trio = listOf("Priya Raman", "முத்து குமார்", "अनिल शर्मा")
    DemoColumn {
        DemoSection("Sizes") {
            Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
                WeaveAvatarStack(trio)
                WeaveAvatarStack(trio, size = WeaveAvatarSize.Md)
                WeaveAvatarStack(trio, size = WeaveAvatarSize.Lg)
            }
        }
        DemoSection("Overflow") {
            Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
                WeaveAvatarStack(trio + "Meera Nair", max = 4, total = 9)
                WeaveAvatarStack(trio.take(2), size = WeaveAvatarSize.Md, total = 1000)
                WeaveAvatarStack(listOf("Priya Raman"))
            }
        }
        DemoSection("Grounds") {
            Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
                WeaveAvatarStack(trio, size = WeaveAvatarSize.Md)
                WeaveSurface(shape = Weave.shapes.container, ground = Weave.colors.surface) {
                    Box(Modifier.padding(Weave.space.cardInset)) {
                        WeaveAvatarStack(trio, size = WeaveAvatarSize.Md)
                    }
                }
                WeaveSurface(shape = Weave.shapes.container, ground = Weave.colors.accent, contentColor = Weave.colors.onAccent) {
                    Box(Modifier.padding(Weave.space.cardInset)) {
                        WeaveAvatarStack(trio, size = WeaveAvatarSize.Md)
                    }
                }
            }
        }
        DemoSection("Pictures") {
            WeaveAvatarStack(trio, size = WeaveAvatarSize.Lg, pictures = listOf(picture, null, picture))
        }
        DemoSection("States") {
            WeaveAvatarStack(trio, size = WeaveAvatarSize.Md, onClick = { opened++ })
            if (opened > 0) {
                WeaveText("Stack opened", style = Weave.type.caption, color = Weave.colors.textSecondary)
            }
        }
    }
}

/** A 2:1 picture, so a cropped face is easy to recognise. */
private class StackSunsetPainter(private val sea: Color, private val sky: Color, private val sun: Color) : Painter() {
    override val intrinsicSize: Size = Size(200f, 100f)

    override fun DrawScope.onDraw() {
        drawRect(sky)
        drawRect(sea, topLeft = Offset(0f, size.height * 0.55f), size = Size(size.width, size.height * 0.45f))
        drawCircle(sun, radius = size.height * 0.16f, center = Offset(size.width / 2f, size.height * 0.55f))
    }
}
