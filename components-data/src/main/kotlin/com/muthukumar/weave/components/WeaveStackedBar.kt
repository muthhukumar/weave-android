package com.muthukumar.weave.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveForEach
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.components.internal.drawIn
import com.muthukumar.weave.components.internal.paletteColor
import com.muthukumar.weave.weaveTrackColor

/** One part of a [WeaveStackedBar]. A null colour takes the next theme palette colour. */
@Immutable
public data class WeaveSegment(val label: String, val value: Float, val color: Color? = null)
/**
 * One horizontal bar split into parts (where the time or money went), with a legend row per part
 * showing its value. Parts grow in from the start.
 *
 * @param segments the parts.
 * @param modifier applied to the column.
 * @param format turns a value into its legend text.
 */
@WeaveComponent(WeaveCategory.Display, since = "0.1.0")
@Composable
public fun WeaveStackedBar(segments: List<WeaveSegment>, modifier: Modifier = Modifier, format: (Float) -> String = { "%.0f".format(it) }) {
    val colors = segments.mapIndexed { i, s -> paletteColor(i, s.color) }
    val reveal = drawIn(segments)
    val track = weaveTrackColor()
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
        Canvas(Modifier.fillMaxWidth().height(Weave.space.space3).clip(Weave.shapes.pill)) {
            drawRect(track)
            val total = segments.sumOf { it.value.toDouble() }.toFloat().takeIf { it > 0f } ?: 1f
            var x = 0f
            segments.forEachIndexed { i, s ->
                val w = size.width * (s.value / total) * reveal.value
                drawRect(colors[i], Offset(x, 0f), Size(w, size.height))
                x += w
            }
        }
        WeaveForEach(segments.zip(colors), key = { it.first.label }) { (s, color) ->
            Row(Modifier.fillMaxWidth().heightIn(min = Weave.space.space6), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                WeaveSurface(Modifier.size(Weave.space.space2), shape = Weave.shapes.pill, ground = color) {}
                WeaveText(s.label, Modifier.weight(1f), style = Weave.type.callout)
                WeaveText(format(s.value), style = Weave.type.callout, color = Weave.colors.textSecondary)
            }
        }
    }
}

@Preview
@Composable
private fun WeaveStackedBarPreview() {
    WeavePreview { WeaveStackedBar(listOf(WeaveSegment("Rent", 1200f), WeaveSegment("Food", 400f), WeaveSegment("Other", 250f))) }
}
