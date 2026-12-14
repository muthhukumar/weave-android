package com.muthukumar.weave.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.weaveTrackColor
import kotlin.math.roundToInt

/**
 * A progress ring with the percentage, or a [center] of your own, inside. The ring fills from empty when it first appears; the number
 * rolls when it changes.
 *
 * @param progress 0 to 1.
 * @param modifier applied to the ring.
 * @param size the ring's diameter.
 * @param color the fill colour.
 * @param showNumber false hides the percentage (small rings in rows).
 * @param center shown inside the ring instead of the percentage: an icon, a short count ("3/5"). Keep it well inside
 *   [size]; the ring's line takes a tenth of it.
 */
@WeaveComponent(WeaveCategory.Feedback, since = "0.1.0")
@Composable
public fun WeaveProgressRing(
    progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = Weave.space.space14,
    color: Color = Weave.colors.accent,
    showNumber: Boolean = true,
    center: (@Composable () -> Unit)? = null,
) {
    val p = progress.coerceIn(0f, 1f)
    val shown = remember { Animatable(0f) }
    val motion = Weave.motion
    LaunchedEffect(p) { shown.animateTo(p, motion.gentle()) }
    val track = weaveTrackColor()
    val percent = (p * 100).roundToInt()
    Box(
        modifier.size(size).semantics { progressBarRangeInfo = ProgressBarRangeInfo(p, 0f..1f) },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(size)) {
            val stroke = this.size.minDimension / 10f
            val inset = stroke / 2
            val arcSize = this.size.copy(width = this.size.width - stroke, height = this.size.height - stroke)
            drawArc(track, 0f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(stroke))
            drawArc(color, -90f, 360f * shown.value, false, Offset(inset, inset), arcSize, style = Stroke(stroke, cap = StrokeCap.Round))
        }
        WeaveVisible(center) { it() }
        WeaveVisible(percent.takeIf { showNumber && center == null }) { value ->
            WeaveRollingNumber("$value%", style = Weave.type.caption, color = Weave.colors.text)
        }
    }
}

@Preview
@Composable
private fun WeaveProgressRingPreview() {
    WeavePreview { WeaveProgressRing(0.42f) }
}
