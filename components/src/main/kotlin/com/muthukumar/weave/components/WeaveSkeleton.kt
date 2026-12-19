package com.muthukumar.weave.components

import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.roundToInt
import androidx.compose.foundation.focusGroup
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableFloatStateOf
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
                val band = SWEEP_WIDTH / SWEEP_PERIOD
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


/** The shared sweep phase for every skeleton shape inside a [WeaveSkeletonGroup]. */
private val LocalSkeletonSweepPhase = compositionLocalOf<State<Float>?> { null }

/** Width patterns: fixed, so every row's bars look natural without being random from run to run. */
private val SKELETON_TITLE_WIDTHS = floatArrayOf(0.78f, 0.62f, 0.90f, 0.70f, 0.84f, 0.58f, 0.74f, 0.66f)
private val SKELETON_LINE_WIDTHS = floatArrayOf(0.92f, 1.00f, 0.78f, 0.86f, 0.58f, 0.70f)

/**
 * One shared clock and highlight position for the skeleton shapes on a screen. Put the loading area in one group
 * so the highlight sweeps across the whole screen at the same x in every shape; under reduce motion the shapes stay
 * still. Shapes show at once: a loading flag carries no start time, so an app that knows loading began just now can
 * delay mounting the group about 200 ms and show it only if loading lasts.
 *
 * @param modifier applied to the group.
 * @param loadingLabel what a screen reader hears once for the whole group; null adds no announcement (for a parent
 *   that already sets one).
 * @param content the skeleton shapes: [WeaveSkeletonRow]s, [WeaveSkeletonText] blocks or a [WeaveSkeletonHeader].
 */
@WeaveComponent(WeaveCategory.Feedback, since = "0.5.0", keywords = ["skeleton", "loading", "shimmer", "placeholder", "group"])
@Composable
public fun WeaveSkeletonGroup(
    modifier: Modifier = Modifier,
    loadingLabel: String? = "Loading",
    content: @Composable () -> Unit,
) {
    val phase = rememberSkeletonPhase()
    val root = if (loadingLabel == null) modifier else modifier.semantics { contentDescription = loadingLabel }
    CompositionLocalProvider(LocalSkeletonSweepPhase provides phase) {
        Box(root) { content() }
    }
}

@Composable
private fun rememberSkeletonPhase(): State<Float> {
    val motion = Weave.motion
    return if (motion.reduced) {
        remember { mutableFloatStateOf(0f) }
    } else {
        rememberInfiniteTransition(label = "weave-skeleton-group")
            .animateFloat(0f, 1f, motion.shimmer(), label = "weave-skeleton-group-sweep")
    }
}

/**
 * The quiet skeleton fill: the theme's skeleton colour with one highlight that sweeps across the whole screen on
 * the group's shared clock, clipped to [shape]. The band is positioned in root coordinates so every shape shows it
 * at the same screen x; it holds still under reduce motion.
 */
@Composable
private fun Modifier.weaveSkeletonFill(shape: Shape): Modifier {
    val motion = Weave.motion
    val provided = LocalSkeletonSweepPhase.current
    val own = if (provided == null) rememberSkeletonPhase() else provided
    val color = Weave.colors.skeleton
    val highlight = lerp(
        color,
        Weave.colors.text,
        if (Weave.mode.isDark) Weave.opacity.skeletonHighlightDark else Weave.opacity.skeletonHighlightLight,
    )
    val windowWidth = LocalWindowInfo.current.containerSize.width
    val origin = remember { IntArray(1) }
    return this
        .onGloballyPositioned { origin[0] = it.positionInRoot().x.roundToInt() }
        .drawWithCache {
            val outline = shape.createOutline(size, layoutDirection, this)
            val path = Path().apply { addOutline(outline) }
            val screenWidth = windowWidth.takeIf { it > 0 }?.toFloat() ?: size.width
            val band = (screenWidth * SKELETON_BAND_SHARE).coerceAtLeast(1f)
            val brush = Brush.horizontalGradient(
                0f to Color.Transparent,
                0.28f to highlight,
                0.72f to highlight,
                1f to Color.Transparent,
                startX = 0f,
                endX = band,
            )
            val reduced = motion.reduced
            onDrawBehind {
                drawPath(path, color)
                if (!reduced) {
                    val sweep = -band + own.value.coerceIn(0f, 1f) * (screenWidth + band)
                    clipPath(path) {
                        translate(left = sweep - origin[0]) { drawRect(brush, size = Size(band, size.height)) }
                    }
                }
            }
        }
}

/** The highlight band's share of the screen width. */
private const val SKELETON_BAND_SHARE = 0.42f

/**
 * One loading row shaped like a list row: a leading rounded block, a title bar and a shorter subtitle bar of
 * different fixed widths, at the real row height and inset. Put it inside a [WeaveGroup] for the group's card,
 * outline and hairlines; the card stays the card and only the shapes inside are grey.
 *
 * @param modifier applied to the row.
 * @param index which fixed width pattern this row uses ([index] mod 8), so neighbouring rows differ consistently.
 * @param leading true shows the 40dp leading block.
 * @param twoLine true uses the two-line row height and draws the shorter second bar.
 */
@WeaveComponent(WeaveCategory.Feedback, since = "0.5.0", keywords = ["skeleton", "loading", "row", "placeholder", "list"])
@Composable
public fun WeaveSkeletonRow(
    modifier: Modifier = Modifier,
    index: Int = 0,
    leading: Boolean = true,
    twoLine: Boolean = true,
) {
    val space = Weave.space
    val minHeight = if (twoLine && Weave.size.rowTwoLine > Weave.size.rowHeight) Weave.size.rowTwoLine else Weave.size.rowHeight
    val slot = ((index % SKELETON_TITLE_WIDTHS.size) + SKELETON_TITLE_WIDTHS.size) % SKELETON_TITLE_WIDTHS.size
    Row(
        modifier.fillMaxWidth().heightIn(min = minHeight).padding(horizontal = space.space4, vertical = space.space2),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(space.space3),
    ) {
        if (leading) {
            Box(Modifier.size(space.space10).weaveSkeletonFill(Weave.shapes.control))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(space.space2)) {
            Box(
                Modifier.fillMaxWidth(SKELETON_TITLE_WIDTHS[slot]).height(space.space3)
                    .weaveSkeletonFill(Weave.shapes.pill),
            )
            if (twoLine) {
                Box(
                    Modifier.fillMaxWidth(SKELETON_LINE_WIDTHS[slot % SKELETON_LINE_WIDTHS.size]).height(space.space2)
                        .weaveSkeletonFill(Weave.shapes.pill),
                )
            }
        }
    }
}

/**
 * A block of text-shaped bars: [lines] rounded bars of the body-text height, each with a fixed natural width; the
 * last line is shorter like a paragraph's. Put it in the loading area's [WeaveSkeletonGroup].
 *
 * @param modifier applied to the block.
 * @param lines how many text lines to suggest; at least one.
 */
@WeaveComponent(WeaveCategory.Feedback, since = "0.5.0", keywords = ["skeleton", "loading", "text", "paragraph", "placeholder"])
@Composable
public fun WeaveSkeletonText(modifier: Modifier = Modifier, lines: Int = 3) {
    val space = Weave.space
    val count = lines.coerceAtLeast(1)
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(space.space2)) {
        repeat(count) { line ->
            val fraction = if (line == count - 1 && count > 1) 0.62f else SKELETON_LINE_WIDTHS[(line + 1) % SKELETON_LINE_WIDTHS.size]
            Box(
                Modifier.fillMaxWidth(fraction).height(space.space3).weaveSkeletonFill(Weave.shapes.pill),
            )
        }
    }
}

/**
 * The loading shape of a hero or profile header: an optional cover band, a leading avatar block with title and
 * subtitle bars, an optional row of stats and an optional row of action buttons. Sizes follow the real hero header
 * roles (the cover's [-mediaRatio][com.muthukumar.weave.WeaveMetrics.mediaRatio], a 56dp leading avatar, the
 * 44dp button height), so the screen that follows settles into the same frame.
 *
 * @param modifier applied to the header.
 * @param cover true draws the cover band across the full width at the media ratio.
 * @param leading true draws the 56dp avatar block beside the title bars.
 * @param stats how many stat blocks to suggest; zero leaves the row out.
 * @param actions how many action button blocks to suggest; zero leaves the row out.
 */
@WeaveComponent(WeaveCategory.Feedback, since = "0.5.0", keywords = ["skeleton", "loading", "header", "hero", "profile", "placeholder"])
@Composable
public fun WeaveSkeletonHeader(
    modifier: Modifier = Modifier,
    cover: Boolean = true,
    leading: Boolean = true,
    stats: Int = 2,
    actions: Int = 2,
) {
    val space = Weave.space
    Column(modifier.fillMaxWidth()) {
        if (cover) {
            Box(Modifier.fillMaxWidth().aspectRatio(Weave.metrics.mediaRatio).weaveSkeletonFill(RectangleShape))
        }
        Column(
            Modifier.fillMaxWidth().padding(horizontal = space.screenGutter, vertical = space.space4),
            verticalArrangement = Arrangement.spacedBy(space.space4),
        ) {
            if (leading) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(space.space3),
                ) {
                    Box(Modifier.size(space.space14).weaveSkeletonFill(Weave.shapes.pill))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(space.space2)) {
                        Box(Modifier.fillMaxWidth(0.62f).height(space.space4).weaveSkeletonFill(Weave.shapes.pill))
                        Box(Modifier.fillMaxWidth(0.42f).height(space.space3).weaveSkeletonFill(Weave.shapes.pill))
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(space.space2)) {
                    Box(Modifier.fillMaxWidth(0.72f).height(space.space4).weaveSkeletonFill(Weave.shapes.pill))
                    Box(Modifier.fillMaxWidth(0.46f).height(space.space3).weaveSkeletonFill(Weave.shapes.pill))
                }
            }
            if (stats > 0) {
                Row(horizontalArrangement = Arrangement.spacedBy(space.space6)) {
                    repeat(stats) {
                        Column(verticalArrangement = Arrangement.spacedBy(space.space1)) {
                            Box(Modifier.width(space.space14).height(space.space4).weaveSkeletonFill(Weave.shapes.pill))
                            Box(Modifier.width(space.space10).height(space.space2).weaveSkeletonFill(Weave.shapes.pill))
                        }
                    }
                }
            }
            if (actions > 0) {
                Row(horizontalArrangement = Arrangement.spacedBy(space.space2)) {
                    repeat(actions) {
                        Box(
                            Modifier.width(space.space18 + space.space8).height(Weave.size.controlMd)
                                .weaveSkeletonFill(Weave.shapes.button),
                        )
                    }
                }
            }
        }
    }
}

@Preview
@Composable
private fun WeaveSkeletonPreview() {
    WeavePreview { WeaveSkeleton(loading = true) { WeaveText("Loading title") } }
}

@Preview
@Composable
private fun WeaveSkeletonShapesPreview() {
    WeavePreview {
        WeaveSkeletonGroup {
            WeaveSkeletonHeader()
            WeaveGroup {
                item { WeaveSkeletonRow(index = 0) }
                item { WeaveSkeletonRow(index = 1) }
            }
            WeaveSkeletonText(lines = 3)
        }
    }
}
