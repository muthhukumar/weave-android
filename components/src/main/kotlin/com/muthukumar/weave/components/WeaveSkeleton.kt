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
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Placeable
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.roundToInt
import androidx.compose.foundation.focusGroup
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableFloatStateOf
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveChanged
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.WeaveWidthClass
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


/** The test tags of the header skeleton's avatar, title, stat and action shapes. */
internal const val WEAVE_SKELETON_HEADER_AVATAR_TAG = "weave-skeleton-header-avatar"
internal const val WEAVE_SKELETON_HEADER_TITLE_TAG = "weave-skeleton-header-title"
internal const val WEAVE_SKELETON_HEADER_STAT_TAG = "weave-skeleton-header-stat"
internal const val WEAVE_SKELETON_HEADER_ACTION_TAG = "weave-skeleton-header-action"

/** The shared sweep phase for every skeleton shape inside a [WeaveSkeletonGroup]. */
private val LocalSkeletonSweepPhase = compositionLocalOf<State<Float>?> { null }

/**
 * Fixed width patterns, so bars look natural without being random from run to run. Each row's subtitle is a
 * separate pair, always clearly shorter than its title (about two thirds), and paragraph lines descend to a short last line.
 */
private val SKELETON_TITLE_WIDTHS = floatArrayOf(0.78f, 0.62f, 0.90f, 0.70f, 0.84f, 0.58f, 0.74f, 0.66f)
private val SKELETON_SUBTITLE_WIDTHS = floatArrayOf(0.52f, 0.42f, 0.60f, 0.46f, 0.56f, 0.38f, 0.48f, 0.44f)
private val SKELETON_PARAGRAPH_WIDTHS = floatArrayOf(0.96f, 0.88f, 0.80f, 0.72f)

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
 * One loading row shaped like a list row: a leading rounded block, a title bar and a clearly shorter subtitle bar
 * from a fixed per-row pair of widths, at the real row height and inset. The bars sit in frames as tall as the
 * loaded row's text lines, so the row grows with double text exactly as [WeaveListRow] does. Put it inside a
 * [WeaveGroup] for the group's card, outline and hairlines; the card stays the card and only the shapes inside are
 * grey.
 *
 * @param modifier applied to the row.
 * @param index which fixed width pattern this row uses ([index] mod 8), so neighbouring rows differ consistently.
 * @param leading true shows the 40dp leading block.
 * @param twoLine true uses the two-line row height and draws the shorter second bar.
 * @param detail true draws a stacked detail-group row (a caption label line over a body value line at the detail
 *   row's inset and heights) instead of a list row; [leading] and [twoLine] do not apply.
 */
@WeaveComponent(WeaveCategory.Feedback, since = "0.5.0", keywords = ["skeleton", "loading", "row", "placeholder", "list"])
@Composable
public fun WeaveSkeletonRow(
    modifier: Modifier = Modifier,
    index: Int = 0,
    leading: Boolean = true,
    twoLine: Boolean = true,
    detail: Boolean = false,
) {
    val space = Weave.space
    val density = LocalDensity.current
    val direction = LocalLayoutDirection.current
    val measurer = rememberTextMeasurer()
    fun measuredLineHeight(style: TextStyle): Dp {
        val px = measurer.measure(
            AnnotatedString("Ag"),
            style = style,
            maxLines = 1,
            softWrap = false,
            layoutDirection = direction,
        ).size.height
        return with(density) { px.toDp() }
    }
    val titleLineHeight = measuredLineHeight(Weave.type.body)
    val subtitleLineHeight = measuredLineHeight(Weave.type.callout)
    val slot = ((index % SKELETON_TITLE_WIDTHS.size) + SKELETON_TITLE_WIDTHS.size) % SKELETON_TITLE_WIDTHS.size
    if (detail) {
        val captionLineHeight = measuredLineHeight(Weave.type.caption)
        val valueLineHeight = measuredLineHeight(Weave.type.body)
        val labelWidth = when (slot % 3) { 0 -> 0.28f; 1 -> 0.42f; else -> 0.20f }
        val valueWidth = when (slot % 3) { 0 -> 0.62f; 1 -> 0.48f; else -> 0.74f }
        Column(
            modifier.fillMaxWidth().padding(horizontal = space.space4, vertical = space.space3),
        ) {
            Box(Modifier.fillMaxWidth(labelWidth).height(captionLineHeight), contentAlignment = Alignment.CenterStart) {
                Box(Modifier.fillMaxWidth().height(space.space2).weaveSkeletonFill(Weave.shapes.pill))
            }
            Box(
                Modifier.fillMaxWidth(valueWidth).padding(top = space.space1).height(valueLineHeight),
                contentAlignment = Alignment.CenterStart,
            ) {
                Box(Modifier.fillMaxWidth().height(space.space3).weaveSkeletonFill(Weave.shapes.pill))
            }
        }
        return
    }
    val minHeight = if (twoLine && Weave.size.rowTwoLine > Weave.size.rowHeight) Weave.size.rowTwoLine else Weave.size.rowHeight
    Row(
        modifier.fillMaxWidth().heightIn(min = minHeight).padding(horizontal = space.space4, vertical = space.space2),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(space.space3),
    ) {
        if (leading) {
            Box(Modifier.size(space.space10).weaveSkeletonFill(Weave.shapes.control))
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(space.space05)) {
            Box(
                Modifier.fillMaxWidth(SKELETON_TITLE_WIDTHS[slot]).height(titleLineHeight),
                contentAlignment = Alignment.CenterStart,
            ) {
                Box(Modifier.fillMaxWidth().height(space.space3).weaveSkeletonFill(Weave.shapes.pill))
            }
            if (twoLine) {
                Box(
                    Modifier.fillMaxWidth(SKELETON_SUBTITLE_WIDTHS[slot]).height(subtitleLineHeight),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Box(Modifier.fillMaxWidth().height(space.space2).weaveSkeletonFill(Weave.shapes.pill))
                }
            }
        }
    }
}

/**
 * A block of text-shaped bars: [lines] rounded bars of the body-text height, each with a fixed natural width from a
 * descending pattern; the last line is shorter like a paragraph's. Put it in the loading area's
 * [WeaveSkeletonGroup].
 *
 * @param modifier applied to the block.
 * @param lines how many text lines to suggest; at least one.
 */
@WeaveComponent(WeaveCategory.Feedback, since = "0.5.0", keywords = ["skeleton", "loading", "text", "paragraph", "placeholder"])
@Composable
public fun WeaveSkeletonText(modifier: Modifier = Modifier, lines: Int = 3) {
    val space = Weave.space
    val density = LocalDensity.current
    val direction = LocalLayoutDirection.current
    val measurer = rememberTextMeasurer()
    val body = Weave.type.body
    val count = lines.coerceAtLeast(1)
    val sample = remember(count) { AnnotatedString(List(count) { "Ag" }.joinToString("\n")) }
    val totalHeight = with(density) {
        measurer.measure(
            sample,
            style = body,
            maxLines = count,
            softWrap = false,
            layoutDirection = direction,
        ).size.height.toDp()
    }
    Column(modifier.fillMaxWidth().height(totalHeight)) {
        repeat(count) { line ->
            val fraction = when {
                count == 1 -> 0.86f
                line == count - 1 -> 0.58f
                else -> SKELETON_PARAGRAPH_WIDTHS[line.coerceAtMost(SKELETON_PARAGRAPH_WIDTHS.lastIndex)]
            }
            Box(
                Modifier.fillMaxWidth().weight(1f),
                contentAlignment = Alignment.CenterStart,
            ) {
                Box(Modifier.fillMaxWidth(fraction).height(space.space3).weaveSkeletonFill(Weave.shapes.pill))
            }
        }
    }
}

/**
 * The loading shape of a [WeaveHeroHeader]: an optional cover band at `Weave.metrics.mediaRatio`, an optional 56dp
 * avatar, a title and subtitle block, optional stat columns and optional action buttons, placed with the hero
 * header's own layout, sizes and insets on Compact and wide windows. With a cover the avatar overlaps the cover's
 * bottom edge by half and the title block starts below it; without a cover the avatar stands above the title on
 * Compact and beside it on Medium and wider windows, and the stats move to the end of the title block when they fit.
 * The lines use the measured heights of the display, callout, figure and caption roles and the actions the button's
 * touch height, so the screen that follows settles into the same frame.
 *
 * @param modifier applied to the header.
 * @param cover true draws the cover band across the full width at the media ratio.
 * @param leading true draws the avatar block in the hero header's leading slot.
 * @param stats how many stat columns to suggest; zero leaves the row out.
 * @param actions how many action button blocks to suggest; zero leaves the row out.
 * @param avatarSize the diameter of the leading avatar block, matching the real hero's avatar.
 * @param meta true adds the small meta line between the subtitle and the stats.
 */
@WeaveComponent(WeaveCategory.Feedback, since = "0.5.0", keywords = ["skeleton", "loading", "header", "hero", "profile", "placeholder"])
@Composable
public fun WeaveSkeletonHeader(
    modifier: Modifier = Modifier,
    cover: Boolean = true,
    leading: Boolean = true,
    stats: Int = 2,
    actions: Int = 2,
    avatarSize: Dp = Weave.size.avatarLg,
    meta: Boolean = false,
) {
    val space = Weave.space
    val density = LocalDensity.current
    val direction = LocalLayoutDirection.current
    val measurer = rememberTextMeasurer()
    fun measuredLineHeight(style: TextStyle): Dp {
        val px = measurer.measure(
            AnnotatedString("Ag"),
            style = style,
            maxLines = 1,
            softWrap = false,
            layoutDirection = direction,
        ).size.height
        return with(density) { px.toDp() }
    }
    val titleLineHeight = measuredLineHeight(Weave.type.display)
    val subtitleLineHeight = measuredLineHeight(Weave.type.callout)
    val subtitleTop = space.space1
    val figureLineHeight = measuredLineHeight(Weave.type.figure)
    val captionLineHeight = measuredLineHeight(Weave.type.caption)
    val statGap = space.space05
    val statIntrinsic = space.space10
    val actionWidth = space.space18 + space.space8
    val actionHeight = maxOf(Weave.size.touchMin, Weave.size.controlMd)
    val isMedium = Weave.window.width != WeaveWidthClass.Compact
    val gutter = space.screenGutter
    val gapAfterLeading = space.space3
    val gapAfterMedia = space.space4
    val gapRow = space.space4
    val gapBeforeStats = space.space4
    val gapBeforeActions = space.space4
    val minTitleWidth = space.space18 * 3
    val mediaRatio = Weave.metrics.mediaRatio
    val metaHeight = maxOf(Weave.size.iconSm, captionLineHeight)
    val statCount = stats.coerceAtLeast(0)
    val actionCount = actions.coerceAtLeast(0)
    Layout(
        modifier = modifier,
        content = {
            Box(
                if (cover) Modifier.fillMaxWidth().aspectRatio(mediaRatio).weaveSkeletonFill(RectangleShape) else Modifier,
            )
            Box(
                if (leading) Modifier.size(avatarSize).testTag(WEAVE_SKELETON_HEADER_AVATAR_TAG).weaveSkeletonFill(Weave.shapes.pill) else Modifier,
            )
            Column(Modifier.fillMaxWidth()) {
                Box(
                    Modifier.fillMaxWidth().height(titleLineHeight).testTag(WEAVE_SKELETON_HEADER_TITLE_TAG),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Box(
                        Modifier.fillMaxWidth(if (leading) 0.62f else 0.72f).height(space.space4)
                            .weaveSkeletonFill(Weave.shapes.pill),
                    )
                }
                Box(
                    Modifier.fillMaxWidth().padding(top = subtitleTop).height(subtitleLineHeight),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Box(
                        Modifier.fillMaxWidth(if (leading) 0.42f else 0.46f).height(space.space3)
                            .weaveSkeletonFill(Weave.shapes.pill),
                    )
                }
                if (meta) {
                    Box(
                        Modifier.fillMaxWidth().padding(top = space.space2).height(metaHeight),
                        contentAlignment = Alignment.CenterStart,
                    ) {
                        Box(
                            Modifier.fillMaxWidth(0.34f).height(space.space3)
                                .weaveSkeletonFill(Weave.shapes.pill),
                        )
                    }
                }
            }
            if (statCount > 0) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(gapRow),
                ) {
                    repeat(statCount) { index ->
                        Column(
                            Modifier.weight(1f).height(figureLineHeight + statGap + captionLineHeight)
                                .testTag("$WEAVE_SKELETON_HEADER_STAT_TAG-$index"),
                            verticalArrangement = Arrangement.spacedBy(statGap),
                        ) {
                            Box(
                                Modifier.fillMaxWidth().height(figureLineHeight),
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                Box(Modifier.width(statIntrinsic).height(space.space4).weaveSkeletonFill(Weave.shapes.pill))
                            }
                            Box(
                                Modifier.fillMaxWidth().height(captionLineHeight),
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                Box(Modifier.width(space.space6).height(space.space2).weaveSkeletonFill(Weave.shapes.pill))
                            }
                        }
                    }
                }
            } else {
                Box(Modifier)
            }
            if (actionCount > 0) {
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(space.space2),
                    verticalArrangement = Arrangement.spacedBy(space.space2),
                ) {
                    repeat(actionCount) { index ->
                        Box(
                            Modifier.width(actionWidth).height(actionHeight)
                                .testTag("$WEAVE_SKELETON_HEADER_ACTION_TAG-$index")
                                .weaveSkeletonFill(Weave.shapes.button),
                        )
                    }
                }
            } else {
                Box(Modifier)
            }
        },
    ) { measurables, constraints ->
        val gutterPx = gutter.roundToPx()
        val available = if (constraints.hasBoundedWidth) constraints.maxWidth else constraints.minWidth
        val contentWidth = (available - gutterPx * 2).coerceAtLeast(0)
        val bandHeight = (available / mediaRatio).roundToInt()
        val mediaPlaceable = measurables[0].measure(
            Constraints(minWidth = available, maxWidth = available, minHeight = 0, maxHeight = if (cover) bandHeight else 0),
        )
        val leadingPlaceable = measurables[1].measure(
            Constraints(minWidth = 0, maxWidth = available, minHeight = 0, maxHeight = Constraints.Infinity),
        )
        val packedStatsWidth = if (statCount > 0) {
            statIntrinsic.roundToPx() * statCount + gapRow.roundToPx() * (statCount - 1)
        } else {
            0
        }
        val hasMedia = cover && mediaPlaceable.height > 0
        val hasLeading = leading && leadingPlaceable.height > 0
        val hasStats = statCount > 0
        val gapRowPx = gapRow.roundToPx()
        val leadingBeside = isMedium && !hasMedia && hasLeading
        val statsCandidate = isMedium && hasStats
        val besideTitleWidth = contentWidth -
            (if (leadingBeside) leadingPlaceable.width + gapRowPx else 0) -
            (if (statsCandidate) packedStatsWidth + gapRowPx else 0)
        val statsBeside = statsCandidate && besideTitleWidth >= minTitleWidth.roundToPx()
        val titleWidth = when {
            leadingBeside && statsBeside -> besideTitleWidth
            leadingBeside -> contentWidth - leadingPlaceable.width - gapRowPx
            statsBeside -> contentWidth - packedStatsWidth - gapRowPx
            else -> contentWidth
        }.coerceAtLeast(0)
        val titlePlaceable = measurables[2].measure(
            Constraints(minWidth = 0, maxWidth = titleWidth, minHeight = 0, maxHeight = Constraints.Infinity),
        )
        val statsWidth = if (statsBeside) packedStatsWidth else contentWidth
        val statsPlaceable = measurables[3].measure(
            Constraints(minWidth = 0, maxWidth = statsWidth, minHeight = 0, maxHeight = Constraints.Infinity),
        )
        val actionsPlaceable = measurables[4].measure(
            Constraints(minWidth = 0, maxWidth = contentWidth, minHeight = 0, maxHeight = Constraints.Infinity),
        )
        val mediaHeight = mediaPlaceable.height
        val leadingWidth = leadingPlaceable.width
        val leadingHeight = leadingPlaceable.height
        fun gapFor(gap: Dp, slot: Int) = minOf(gap.roundToPx(), slot)
        val leadingOverlap = minOf(leadingHeight / 2, mediaHeight)
        var leadingX = gutterPx
        var leadingY = mediaHeight
        var titleX = gutterPx
        var titleY: Int
        if (hasMedia && hasLeading) {
            leadingX = gutterPx
            leadingY = mediaHeight - leadingOverlap
            titleY = leadingY + leadingHeight + gapFor(gapAfterLeading, leadingHeight)
        } else if (leadingBeside) {
            leadingX = gutterPx
            leadingY = 0
            titleX = gutterPx + leadingWidth + gapRowPx
            titleY = 0
        } else if (hasLeading) {
            leadingX = gutterPx
            titleY = mediaHeight + leadingHeight + gapFor(gapAfterLeading, leadingHeight)
        } else {
            titleY = mediaHeight + gapFor(gapAfterMedia, mediaHeight)
        }
        var bottom = 0
        val placements = mutableListOf<Triple<Placeable, Int, Int>>()
        fun place(placeable: Placeable, x: Int, y: Int) {
            placements += Triple(placeable, x, y)
            bottom = maxOf(bottom, y + placeable.height)
        }
        place(mediaPlaceable, 0, 0)
        if (hasLeading) place(leadingPlaceable, leadingX, leadingY)
        place(titlePlaceable, titleX, titleY)
        val titleBottom = titleY + titlePlaceable.height
        val besideBottom = if (leadingBeside) maxOf(titleBottom, leadingHeight) else titleBottom
        val statsX: Int
        val statsY: Int
        if (statsBeside) {
            statsX = available - gutterPx - statsPlaceable.width
            statsY = titleY
        } else {
            statsX = gutterPx
            statsY = besideBottom + gapFor(gapBeforeStats, statsPlaceable.height)
        }
        if (statsPlaceable.height > 0) place(statsPlaceable, statsX, statsY)
        val statsBottom = if (statsPlaceable.height > 0) statsY + statsPlaceable.height else besideBottom
        if (actionsPlaceable.height > 0) {
            val base = if (statsPlaceable.height > 0) statsBottom else besideBottom
            place(actionsPlaceable, gutterPx, base + gapFor(gapBeforeActions, actionsPlaceable.height))
        }
        val width = available.coerceIn(constraints.minWidth, if (constraints.hasBoundedWidth) constraints.maxWidth else available)
        val height = bottom.coerceIn(constraints.minHeight, if (constraints.hasBoundedHeight) constraints.maxHeight else bottom)
        layout(width, height) {
            for ((placeable, x, y) in placements) placeable.placeRelative(x, y)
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
