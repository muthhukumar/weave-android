package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.components.internal.areaPath
import com.muthukumar.weave.components.internal.drawIn
import com.muthukumar.weave.components.internal.endY
import com.muthukumar.weave.components.internal.linePath

/**
 * A tiny trend line with no axes, for rows and stat tiles. Draws in from the left with a smooth curve and soft wash.
 *
 * @param values the points.
 * @param modifier applied to the line; give it a size (defaults to a small inline size).
 * @param color the line colour.
 */
@WeaveComponent(WeaveCategory.Display, since = "0.1.0")
@Composable
public fun WeaveSparkline(values: List<Float>, modifier: Modifier = Modifier, color: Color = Weave.colors.accent) {
    val reveal = drawIn(values)
    val washAlpha = Weave.opacity.tileGround
    Spacer(
        modifier.defaultMinSize(Weave.space.space18, Weave.space.space6).drawWithCache {
            val stroke = (size.height / 14f).coerceAtLeast(1.5f)
            val min = values.minOrNull() ?: 0f
            val max = values.maxOrNull() ?: 0f
            val dotR = stroke * 1.4f
            val path = linePath(values, min, max, dotR, endInset = dotR)
            val area = areaPath(path, endInset = dotR)
            val wash = Brush.verticalGradient(listOf(color.copy(alpha = color.alpha * washAlpha), color.copy(alpha = 0f)))
            val line = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
            val dotY = endY(values, min, max, dotR)
            val dotX = (size.width - dotR).coerceAtLeast(0f)
            onDrawBehind {
                clipRect(right = size.width * reveal.value) {
                    drawPath(area, brush = wash)
                    drawPath(path, color, style = line)
                }
                if (reveal.value >= 0.99f && values.isNotEmpty()) {
                    drawCircle(color, dotR, Offset(dotX, dotY))
                }
            }
        },
    )
}

@Preview
@Composable
private fun WeaveSparklinePreview() {
    WeavePreview { WeaveSparkline(listOf(1f, 3f, 2f, 5f, 4f, 6f)) }
}
