package com.muthukumar.weave.components

import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.weaveItemShape

/** How far the shimmer's highlight moves from the skeleton fill toward the text colour; a dark fill needs more to show it. */
private const val SKELETON_HIGHLIGHT = 0.09f
private const val SKELETON_HIGHLIGHT_DARK = 0.16f

/** The sweep's width in placeholders, and the part of it at full highlight (the rest is soft edges). */
private const val SWEEP_WIDTH = 1.2f
private const val SWEEP_EDGE = 0.35f

/** From one highlight to the next, in placeholders: the next one enters as the last one leaves, with no empty pause. */
private const val SWEEP_PERIOD = 1.6f

/**
 * A loading placeholder that keeps the final layout: [content] is laid out underneath and covered by a
 * shimmering block while [loading]; when loading ends the block fades away to reveal it. Inside a [WeaveGroup] the
 * block is square and the group rounds its corners, so it fills the row to its edges.
 *
 * @param loading true covers the content with the shimmer.
 * @param modifier applied to the box.
 * @param shape the placeholder's corners, from `Weave.shapes`.
 * @param content the real content (render it with placeholder data while loading).
 */
@WeaveComponent(WeaveCategory.Feedback, since = "0.1.0")
@Composable
public fun WeaveSkeleton(
    loading: Boolean,
    modifier: Modifier = Modifier,
    shape: Shape = weaveItemShape(),
    content: @Composable () -> Unit,
) {
    val cover = animateFloatAsState(if (loading) 1f else 0f, Weave.motion.enter(), label = "weave-skeleton-cover")
    val covered by remember { derivedStateOf { cover.value > 0f } }
    Box(modifier) {
        // Not drawn at all under a full cover: nothing of it can show at the cover's smoothed corners.
        Box(Modifier.drawWithContent { if (cover.value < 1f) drawContent() }, propagateMinConstraints = true) { content() }
        // The shimmer only exists, and only costs frames, while there is something to cover.
        if (covered) SkeletonCover(shape, Modifier.matchParentSize().graphicsLayer { alpha = cover.value })
    }
}

/**
 * The theme's skeleton fill (validated against background and surface) with broad highlights sweeping across, one after
 * the other; a plain fill under reduced motion.
 */
@Composable
private fun SkeletonCover(shape: Shape, modifier: Modifier) {
    val base = Weave.colors.skeleton
    if (Weave.motion.reduced) {
        WeaveSurface(modifier, shape = shape, ground = base) {}
        return
    }
    val highlight = lerp(base, Weave.colors.text, if (Weave.mode.isDark) SKELETON_HIGHLIGHT_DARK else SKELETON_HIGHLIGHT)
    val sweep = rememberInfiniteTransition(label = "weave-skeleton")
        .animateFloat(0f, 1f, Weave.motion.shimmer(), label = "weave-skeleton-sweep")
    WeaveSurface(modifier, shape = shape, ground = base, propagateMinConstraints = true) {
        Spacer(
            Modifier.drawWithCache {
                val period = size.width * SWEEP_PERIOD
                val band = SWEEP_WIDTH / SWEEP_PERIOD // the highlight's part of one period
                val brush = Brush.horizontalGradient(
                    0f to base, SWEEP_EDGE * band to highlight, (1f - SWEEP_EDGE) * band to highlight, band to base, 1f to base,
                    startX = 0f, endX = period, tileMode = TileMode.Repeated,
                )
                val area = size.copy(width = size.width + period)
                // One period to the right per turn, so the end of a turn looks exactly like its start.
                onDrawBehind { translate(left = -period * (1f - sweep.value)) { drawRect(brush, size = area) } }
            },
        )
    }
}

@Preview
@Composable
private fun WeaveSkeletonPreview() {
    WeavePreview { WeaveSkeleton(loading = true) { WeaveText("Loading title") } }
}
