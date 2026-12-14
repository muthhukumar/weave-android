package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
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
import com.muthukumar.weave.components.internal.drawIn
import com.muthukumar.weave.components.internal.linePath

/**
 * A tiny trend line with no axes, for rows and stat tiles. Draws in from the left.
 *
 * @param values the points.
 * @param modifier applied to the line; give it a size (defaults to a small inline size).
 * @param color the line colour.
 */
@WeaveComponent(WeaveCategory.Display, since = "0.1.0")
@Composable
public fun WeaveSparkline(values: List<Float>, modifier: Modifier = Modifier, color: Color = Weave.colors.accent) {
    val reveal = drawIn(values)
    Spacer(
        modifier.defaultMinSize(Weave.space.space18, Weave.space.space6).drawWithCache {
            val stroke = size.height / 14f
            val path = linePath(values, values.minOrNull() ?: 0f, values.maxOrNull() ?: 0f, stroke)
            val line = Stroke(stroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
            onDrawBehind { clipRect(right = size.width * reveal.value) { drawPath(path, color, style = line) } }
        },
    )
}

@Preview
@Composable
private fun WeaveSparklinePreview() {
    WeavePreview { WeaveSparkline(listOf(1f, 3f, 2f, 5f, 4f, 6f)) }
}
