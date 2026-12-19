package com.muthukumar.weave

import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection

/**
 * A panel whose top corners round in while it is moving and square off once it has landed. Pass [progress] 0 while
 * it is away and 1 when it has arrived: the corner radius is the shape's sheet radius times (1 - progress), read in
 * layout/draw, never composition. An optional [hairline] draws along the top edge and follows the same corners.
 * The same remembered [Shape] drives both the clip and the hairline, and the draw block allocates nothing per frame.
 *
 * @param progress how far the panel has arrived, 0..1, read in draw.
 * @param shape the landed shape; its top corner sizes are the rounded radius while moving.
 * @param hairline the top-edge hairline colour, or null for none.
 * @param hairlineWidth the hairline thickness, usually `Weave.stroke.hairline`.
 */
@Composable
public fun Modifier.weaveMovingTopCorners(
    progress: () -> Float,
    shape: CornerBasedShape,
    hairline: Color? = null,
    hairlineWidth: Dp = Weave.stroke.hairline,
): Modifier {
    val moving = remember(shape) { MovingTopShape(shape) { (1f - progress()).coerceIn(0f, 1f) } }
    val clipped = graphicsLayer {
        val f = (1f - progress()).coerceIn(0f, 1f)
        this.shape = moving
        clip = f > 0f
    }
    if (hairline == null) return this.then(clipped)
    return this.then(clipped).drawWithCache {
        val stroke = Stroke(hairlineWidth.toPx())
        val baseStart = shape.topStart.toPx(size, this)
        val baseEnd = shape.topEnd.toPx(size, this)
        onDrawWithContent {
            drawContent()
            val f = (1f - progress()).coerceIn(0f, 1f)
            val start = baseStart * f
            val end = baseEnd * f
            val rLeft = if (layoutDirection == LayoutDirection.Ltr) start else end
            val rRight = if (layoutDirection == LayoutDirection.Ltr) end else start
            val sw = stroke.width
            val w = size.width
            val y = sw / 2f
            val leftLine = if (rLeft > sw / 2f) rLeft else 0f
            val rightLine = if (rRight > sw / 2f) w - rRight else w
            if (leftLine < rightLine) drawLine(hairline, Offset(leftLine, y), Offset(rightLine, y), strokeWidth = sw)
            if (rLeft > sw / 2f) {
                val radius = rLeft - sw / 2f
                drawArc(hairline, 180f, 90f, false, topLeft = Offset(sw / 2f, sw / 2f), size = Size(radius * 2f, radius * 2f), style = stroke)
            }
            if (rRight > sw / 2f) {
                val radius = rRight - sw / 2f
                drawArc(hairline, 270f, 90f, false, topLeft = Offset(w - rRight + sw / 2f, sw / 2f), size = Size(radius * 2f, radius * 2f), style = stroke)
            }
        }
    }
}

private class MovingTopShape(
    private val base: CornerBasedShape,
    private val fraction: () -> Float,
) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val f = fraction().coerceIn(0f, 1f)
        if (f <= 0f) return RectangleShape.createOutline(size, layoutDirection, density)
        val start = base.topStart.toPx(size, density) * f
        val end = base.topEnd.toPx(size, density) * f
        val left = if (layoutDirection == LayoutDirection.Ltr) start else end
        val right = if (layoutDirection == LayoutDirection.Ltr) end else start
        return Outline.Rounded(
            RoundRect(
                left = 0f,
                top = 0f,
                right = size.width,
                bottom = size.height,
                topLeftCornerRadius = CornerRadius(left, left),
                topRightCornerRadius = CornerRadius(right, right),
                bottomRightCornerRadius = CornerRadius.Zero,
                bottomLeftCornerRadius = CornerRadius.Zero,
            ),
        )
    }
}
