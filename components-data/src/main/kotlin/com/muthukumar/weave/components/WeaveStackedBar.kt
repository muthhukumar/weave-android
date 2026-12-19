package com.muthukumar.weave.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveChanged
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveForEach
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.components.internal.paletteColor
import com.muthukumar.weave.components.internal.rememberChartReveal
import com.muthukumar.weave.components.internal.stackedBarSummary
import com.muthukumar.weave.components.internal.stackedWidthsInto
import com.muthukumar.weave.weaveTrackColor
import kotlinx.coroutines.launch

/** One part of a [WeaveStackedBar]. A null colour takes the next theme palette colour. */
@Immutable
public data class WeaveSegment(val label: String, val value: Float, val color: Color? = null)

/**
 * One horizontal bar split into parts (where the time or money went), with a legend row per part showing its value.
 * A small gap of the ground separates neighbouring parts and any positive part stays visible even when tiny. Parts
 * draw in once from the start and morph to new values when the labels and count stay the same; otherwise a new
 * shape fades through without a draw-in. Legend values use tabular figures, end-aligned.
 *
 * @param segments the parts.
 * @param modifier applied to the column.
 * @param format turns a value into its legend text.
 * @param contentDescription what a screen reader says instead of the generated summary; null uses the summary.
 */
@WeaveComponent(WeaveCategory.Display, since = "0.1.0")
@WeaveChanged(
    "0.5.0",
    "Adds a ground gap and minimum width per part, morphs parts on same labels, tabular end-aligned values, " +
        "saveable one-time draw-in, and contentDescription",
)
@Composable
public fun WeaveStackedBar(
    segments: List<WeaveSegment>,
    modifier: Modifier = Modifier,
    format: (Float) -> String = { "%.0f".format(it) },
    contentDescription: String? = null,
) {
    val motion = Weave.motion
    val summary = contentDescription ?: remember(segments, format) { stackedBarSummary(segments, format) }
    val reveal = rememberChartReveal()
    val track = weaveTrackColor()
    val gap = Weave.space.space05
    val minPart = Weave.space.space1
    val barHeight = Weave.space.space3
    val valueStyle = Weave.type.caption.copy(fontFeatureSettings = "tnum")
    Column(
        modifier
            .fillMaxWidth()
            .clearAndSetSemantics { this.contentDescription = summary },
        verticalArrangement = Arrangement.spacedBy(Weave.space.space3),
    ) {
        AnimatedContent(
            targetState = segments,
            modifier = Modifier.fillMaxWidth(),
            transitionSpec = { motion.fadeThrough() },
            contentKey = { list -> list.map { it.label } },
            label = "weave-stackedbar",
        ) { shown ->
            val shape = remember(shown) { shown.map { it.label } }
            val anims = remember(shape) {
                shown.map { s -> Animatable(if (s.value.isFinite()) s.value else 0f) }
            }
            LaunchedEffect(shown) {
                shown.forEachIndexed { i, s ->
                    val anim = anims.getOrNull(i) ?: return@forEachIndexed
                    launch { anim.animateTo(if (s.value.isFinite()) s.value else 0f, motion.gentle()) }
                }
            }
            val colors = shown.mapIndexed { i, s -> paletteColor(i, s.color) }
            val valuesScratch = remember(anims.size) { FloatArray(anims.size) }
            val widthsScratch = remember(anims.size) { FloatArray(anims.size) }
            Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
                Canvas(Modifier.fillMaxWidth().height(barHeight).clip(Weave.shapes.pill)) {
                    val r = reveal.value.coerceIn(0f, 1f)
                    anims.forEachIndexed { i, anim -> valuesScratch[i] = anim.value }
                    stackedWidthsInto(valuesScratch, size.width, gap.toPx(), minPart.toPx(), widthsScratch)
                    var anyPositive = false
                    for (w in widthsScratch) {
                        if (w > 0f) {
                            anyPositive = true
                            break
                        }
                    }
                    if (!anyPositive) {
                        drawRect(track)
                    } else {
                        val gapPx = gap.toPx()
                        clipRect(right = size.width * r) {
                            var x = 0f
                            var drawn = 0
                            for (i in anims.indices) {
                                val w = widthsScratch[i]
                                if (w <= 0f) continue
                                if (drawn > 0) x += gapPx
                                colors.getOrNull(i)?.let { c -> drawRect(c, Offset(x, 0f), Size(w, size.height)) }
                                x += w
                                drawn++
                            }
                        }
                    }
                }
                WeaveForEach(shown.withIndex().toList(), key = { it.index }) { (i, s) ->
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = Weave.space.space6),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Weave.space.space2),
                    ) {
                        WeaveSurface(
                            Modifier.size(Weave.space.space2),
                            shape = Weave.shapes.pill,
                            ground = colors.getOrElse(i) { Color.Transparent },
                        ) {}
                        WeaveText(s.label, Modifier.weight(1f), style = Weave.type.caption)
                        WeaveText(
                            format(s.value),
                            style = valueStyle,
                            color = Weave.colors.textSecondary,
                            textAlign = TextAlign.End,
                        )
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun WeaveStackedBarPreview() {
    WeavePreview { WeaveStackedBar(listOf(WeaveSegment("Rent", 1200f), WeaveSegment("Food", 400f), WeaveSegment("Other", 250f))) }
}
