package com.muthukumar.weave.components

import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.foundation.focusGroup
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveChanged
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.weaveHidden
import com.muthukumar.weave.weaveItemShape

/** The sweep's width in placeholders, and the part of it at full highlight (the rest is soft edges). */
private const val SWEEP_WIDTH = 1.2f
private const val SWEEP_EDGE = 0.35f

/** From one highlight to the next, in placeholders: the next one enters as the last one leaves, with no empty pause. */
private const val SWEEP_PERIOD = 1.6f

/** True inside the content of a skeleton that is loading: an inner skeleton stays silent there. */
private val LocalSkeletonLoading = compositionLocalOf { false }

/**
 * A loading placeholder that keeps the final layout: [content] is laid out underneath and covered by a
 * shimmering block while [loading]; when loading ends the block fades away to reveal it. Inside a [WeaveGroup] the
 * block is square and the group rounds its corners, so it fills the row to its edges.
 *
 * While the cover is opaque the covered content is taken out of the accessibility tree — a screen reader
 * or keyboard cannot reach it — it cannot be tapped, and it comes back in the frame the cover starts to
 * fade. The skeleton itself then says [loadingLabel] once: a skeleton nested inside a loading one is
 * silent, because the outermost already said it.
 *
 * A list looks best under one skeleton: wrap the whole loading region in a single `WeaveSkeleton` and
 * put the rows (each in its own, silent, skeleton or plain) inside it, so "Loading" is said once for
 * the list. Ten sibling skeletons side by side are ten outermost skeletons and say it ten times.
 *
 * @param loading true covers the content with the shimmer.
 * @param modifier applied to the box.
 * @param shape the placeholder's corners, from `Weave.shapes`.
 * @param loadingLabel what a screen reader hears while this skeleton covers its content, said by the
 *   outermost loading skeleton only.
 * @param content the real content (render it with placeholder data while loading).
 */
@WeaveComponent(WeaveCategory.Feedback, since = "0.1.0", keywords = ["skeleton", "loading", "placeholder", "shimmer", "loading state"])
@WeaveChanged("0.2.0", "Covered content is hidden from accessibility and taps while covered, and the outermost skeleton announces loadingLabel once")
@Composable
public fun WeaveSkeleton(
    loading: Boolean,
    modifier: Modifier = Modifier,
    shape: Shape = weaveItemShape(),
    loadingLabel: String = "Loading",
    content: @Composable () -> Unit,
) {
    val cover = animateFloatAsState(if (loading) 1f else 0f, Weave.motion.enter(), label = "weave-skeleton-cover")
    val covered by remember { derivedStateOf { cover.value > 0f } }
    // Fully covered is the one frame boundary both ways: hidden until the cover is opaque, back the
    // moment it starts to fade (and still covered, drawing nothing of the content, until it is gone).
    val fullyCovered by remember { derivedStateOf { cover.value >= 1f } }
    val insideLoading = LocalSkeletonLoading.current
    val announce = loading && !insideLoading
    // Focus that was inside leaves as the cover closes: a key press must not act on what nobody sees.
    val focus = LocalFocusManager.current
    var focusInside by remember { mutableStateOf(false) }
    LaunchedEffect(fullyCovered) { if (fullyCovered && focusInside) focus.clearFocus(force = true) }
    Box(
        if (announce) {
            modifier.semantics { contentDescription = loadingLabel }
        } else {
            modifier
        },
    ) {
        // Not drawn at all under a full cover: nothing of it can show at the cover's smoothed corners.
        Box(
            Modifier
                .weaveHidden(fullyCovered)
                .onFocusChanged { focusInside = it.hasFocus }
                .focusProperties { onEnter = { if (fullyCovered) cancelFocusChange() } }
                .focusGroup()
                .drawWithContent { if (cover.value < 1f) drawContent() },
            propagateMinConstraints = true,
        ) {
            CompositionLocalProvider(LocalSkeletonLoading provides (loading || insideLoading)) { content() }
        }
        // The shimmer only exists, and only costs frames, while there is something to cover. Opaque, it
        // also takes the taps: nothing under a full cover can be pressed.
        if (covered) {
            SkeletonCover(
                shape,
                Modifier
                    .matchParentSize()
                    .graphicsLayer { alpha = cover.value }
                    .then(
                        if (fullyCovered) {
                            // Taps only: a drag that starts on the cover still scrolls the list around it.
                            Modifier.pointerInput(Unit) { detectTapGestures { } }
                        } else {
                            Modifier
                        },
                    ),
            )
        }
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
    val highlight = lerp(base, Weave.colors.text, if (Weave.mode.isDark) Weave.opacity.skeletonHighlightDark else Weave.opacity.skeletonHighlightLight)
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
                // Right to left the highlight travels the other way.
                val travel = if (layoutDirection == LayoutDirection.Rtl) period * (1f - sweep.value) else -period * (1f - sweep.value)
                onDrawBehind { translate(left = travel) { drawRect(brush, size = area) } }
            },
        )
    }
}

@Preview
@Composable
private fun WeaveSkeletonPreview() {
    WeavePreview { WeaveSkeleton(loading = true) { WeaveText("Loading title") } }
}
