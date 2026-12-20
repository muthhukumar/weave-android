package com.muthukumar.weave.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.layout.AlignmentLine
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import com.muthukumar.weave.LocalGroupPosition
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveA11yAction
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveChanged
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.WeaveTextStartLine
import com.muthukumar.weave.weaveA11yActions
import com.muthukumar.weave.weaveItemShape
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** An action revealed by swiping a [WeaveSwipeActions] row. */
@Immutable
public data class WeaveSwipeAction(
    val icon: ImageVector,
    val label: String,
    val tone: WeaveTone = WeaveTone.Danger,
    val onTrigger: () -> Unit,
)

/**
 * A row that reveals actions when swiped: crossing the threshold blends the first action's colour in
 * with a haptic tick; letting go past it slides the row off and triggers the action (remove the item
 * in [WeaveSwipeAction.onTrigger] and the list closes the gap). Letting go before it springs the row
 * back. The row can be caught again at any moment while it springs back, slides off or returns;
 * catching it on the way off stops that trigger, and the row then follows the finger.
 *
 * Up to two actions per side. The first in the list is the near one: it arms at the swipe threshold.
 * The second arms at the second-stage distance; the first action fades out before the second arrives, so
 * their labels never overlap, and long labels ellipsize inside the uncovered part of the row. Going back to
 * the first distance arms the first again. Actions past the first two are ignored. Letting go
 * triggers the action armed where the finger let go, even on a fling. In right-to-left layouts
 * "start" is on the right and the whole row mirrors. Every action is also offered as a TalkBack
 * custom action on the row, calling the same callback; give actions on one row different labels.
 *
 * @param modifier applied to the row.
 * @param startActions revealed by swiping towards the end (e.g. archive, then schedule), at most two.
 * @param endActions revealed by swiping towards the start (e.g. schedule, then delete), at most two.
 * @param content the row.
 */
@WeaveComponent(WeaveCategory.Layout, since = "0.1.0", keywords = ["swipe", "delete row", "archive row", "dismiss", "gesture action", "schedule"])
@WeaveChanged("0.2.0", "startActions/endActions lists with a two-stage swipe, TalkBack custom actions and RTL mirroring")
@Composable
public fun WeaveSwipeActions(
    modifier: Modifier = Modifier,
    startActions: List<WeaveSwipeAction> = emptyList(),
    endActions: List<WeaveSwipeAction> = emptyList(),
    content: @Composable () -> Unit,
) {
    SwipeActionsImpl(modifier, startActions, endActions, content)
}

/**
 * A row with no swipe actions: the plain row, for call sites that always show a row the same way.
 *
 * @param modifier applied to the row.
 * @param content the row.
 */
@WeaveComponent(WeaveCategory.Layout, since = "0.1.0", keywords = ["swipe", "delete row", "archive row", "dismiss", "gesture action", "schedule"])
@Composable
public fun WeaveSwipeActions(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    SwipeActionsImpl(modifier, emptyList(), emptyList(), content)
}

@Composable
private fun SwipeActionsImpl(
    modifier: Modifier,
    startActions: List<WeaveSwipeAction>,
    endActions: List<WeaveSwipeAction>,
    content: @Composable () -> Unit,
) {
    val startLim = startActions.take(2)
    val endLim = endActions.take(2)
    val liveStart by rememberUpdatedState(startLim)
    val liveEnd by rememberUpdatedState(endLim)
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    // Physical x sign that swipes towards the logical start: right in LTR, left in RTL.
    val startSign = if (rtl) -1f else 1f
    val liveStartSign by rememberUpdatedState(startSign)
    val motion = Weave.motion
    val haptics = Weave.haptics
    val offset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    var width by remember { mutableFloatStateOf(1f) }
    // 0 at rest, 1 with the first action armed, 2 with the second; armStart says which side (either
    // side at 0, where the choice only picks the ground the blend fades through).
    var stage by remember { mutableIntStateOf(0) }
    var armStart by remember { mutableStateOf(false) }
    val settleJob = remember { object { var job: Job? = null } }
    // 0 → 2 as the row crosses the stages: the colours and icons blend instead of switching.
    val blend = remember { Animatable(0f) }
    var prevBlendTarget by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(armStart, stage) {
        val target = stage.toFloat()
        // Arming like today (snappy); switching between the two armed actions blends with color().
        // An interrupted blend always continues from what is on the screen: animateTo starts from
        // the current value, even when the finger jumps straight to the other side.
        val spec: AnimationSpec<Float> = if (target == 2f || prevBlendTarget == 2f) motion.color() else motion.snappy()
        prevBlendTarget = target
        blend.animateTo(target, spec)
    }

    fun stageFor(absX: Float, actions: List<WeaveSwipeAction>): Int =
        if (actions.isEmpty() || absX < width * Weave.metrics.swipeThreshold) {
            0
        } else if (actions.size > 1 && absX >= width * Weave.metrics.swipeSecondStage) {
            2
        } else {
            1
        }

    val startColors = startLim.getOrNull(0)?.tone?.colors()
    val startSecondColors = startLim.getOrNull(1)?.tone?.colors()
    val endColors = endLim.getOrNull(0)?.tone?.colors()
    val endSecondColors = endLim.getOrNull(1)?.tone?.colors()
    val density = LocalDensity.current
    val iconSize = with(density) { Weave.size.iconMd.toPx() }
    val gutter = with(density) { Weave.space.space5.toPx() }
    val labelGap = with(density) { Weave.space.space2.toPx() }
    val labelMargin = with(density) { Weave.space.space1.toPx() }
    val textMeasurer = rememberTextMeasurer()
    val labelStyle = Weave.type.label
    val maxIcon = iconSize * (1f + Weave.metrics.swipeIconGrowth)
    fun labelLimit(uncovered: Float): Int =
        (uncovered - gutter - maxIcon - labelGap - labelMargin).coerceAtLeast(0f).toInt()
    // A label must stay inside whatever part of the row it has uncovered at the moment it is drawn. Measure a few
    // widths once per layout (not per frame) from the earliest place the action shows to the widest it can uncover;
    // drawing picks the widest measured label that fits, so a short label is never clipped when still there is room.
    fun measureLabels(actions: List<WeaveSwipeAction>): List<List<TextLayoutResult>> = actions.mapIndexed { index, action ->
        val earliest = if (index == 0) width * Weave.metrics.swipeThreshold else width * Weave.metrics.swipeSecondStage
        val minLimit = labelLimit(earliest).coerceAtLeast(1)
        val maxLimit = labelLimit(width).coerceAtLeast(minLimit)
        val limits = (0..4).map { minLimit + ((maxLimit - minLimit) * it / 4) }.distinct()
        limits.map { limit ->
            textMeasurer.measure(
                text = AnnotatedString(action.label),
                style = labelStyle,
                overflow = TextOverflow.Ellipsis,
                maxLines = 1,
                softWrap = false,
                constraints = Constraints(maxWidth = limit),
            )
        }
    }
    val startLabels = remember(startLim, labelStyle, textMeasurer, density, width) { measureLabels(startLim) }
    val endLabels = remember(endLim, labelStyle, textMeasurer, density, width) { measureLabels(endLim) }
    val startFirstPainter = startLim.getOrNull(0)?.let { rememberVectorPainter(it.icon) }
    val startSecondPainter = startLim.getOrNull(1)?.let { rememberVectorPainter(it.icon) }
    val endFirstPainter = endLim.getOrNull(0)?.let { rememberVectorPainter(it.icon) }
    val endSecondPainter = endLim.getOrNull(1)?.let { rememberVectorPainter(it.icon) }
    val ground = if (LocalGroupPosition.current != null) Weave.colors.surface else Weave.colors.background
    // The coloured ground is clipped to the item shape (square in a group, where the group clips its
    // outer corners; the control shape standalone), so it never shows outside the row's corners.
    val shape = weaveItemShape()
    val a11yActions = (startLim + endLim).map { action -> WeaveA11yAction(action.label) { action.onTrigger() } }
    Box(
        modifier
            .fillMaxWidth()
            .clipToBounds()
            .onSizeChanged { width = it.width.toFloat() }
            .weaveA11yActions(a11yActions),
    ) {
        Box(
            Modifier
                .matchParentSize()
                .clip(shape)
                .drawBehind {
                    val x = offset.value
                    val onStart = x * startSign > 0
                    val firstColors = (if (onStart) startColors else endColors) ?: return@drawBehind
                    val firstPainter = (if (onStart) startFirstPainter else endFirstPainter) ?: return@drawBehind
                    val secondColors = if (onStart) startSecondColors else endSecondColors
                    val secondPainter = if (onStart) startSecondPainter else endSecondPainter
                    val p = blend.value
                    // The start side's icon sits at the start edge: left in LTR, right in RTL; the end side mirrors.
                    fun iconLeft(s: Float): Float {
                        val atLeft = if (onStart) !rtl else rtl
                        return if (atLeft) gutter else size.width - gutter - s
                    }
                    val open = (abs(x) / (size.width * Weave.metrics.swipeThreshold).coerceAtLeast(1f)).coerceIn(0f, 1f)
                    val layouts = if (onStart) startLabels else endLabels
                    val uncovered = abs(x).coerceAtMost(size.width)
                    fun drawAction(painter: Painter, candidates: List<TextLayoutResult>?, tint: Color, alpha: Float, growth: Float) {
                        val s = iconSize * (0.86f + 0.14f * open) * (1f + Weave.metrics.swipeIconGrowth * growth)
                        val a = alpha * open
                        translate(iconLeft(s), (size.height - s) / 2) {
                            with(painter) { draw(Size(s, s), a, ColorFilter.tint(tint)) }
                        }
                        if (candidates != null && candidates.isNotEmpty()) {
                            val room = (uncovered - gutter - s - labelGap - labelMargin).coerceAtLeast(0f)
                            var layout: TextLayoutResult? = null
                            for (candidate in candidates) {
                                if (candidate.size.width <= room) layout = candidate
                            }
                            val chosen = layout ?: candidates.first()
                            val atLeft = iconLeft(s) < size.width / 2f
                            val lx = if (atLeft) iconLeft(s) + s + labelGap else iconLeft(s) - labelGap - chosen.size.width
                            drawText(chosen, color = tint, topLeft = Offset(lx, (size.height - chosen.size.height) / 2f), alpha = a)
                        }
                    }
                    if (secondColors == null || secondPainter == null || p <= 1f) {
                        val clamped = p.coerceIn(0f, 1f)
                        drawRect(lerp(firstColors.ground, firstColors.content, clamped))
                        drawAction(firstPainter, layouts.getOrNull(0), lerp(firstColors.content, firstColors.ground, clamped), 1f, clamped)
                    } else {
                        val t = (p - 1f).coerceIn(0f, 1f)
                        drawRect(lerp(firstColors.content, secondColors.content, t))
                        // The first action leaves in the first half, then the second arrives: two readable labels never overlap.
                        val leaving = (1f - 2f * t).coerceIn(0f, 1f)
                        val arriving = (2f * t - 1f).coerceIn(0f, 1f)
                        if (leaving > 0f) drawAction(firstPainter, layouts.getOrNull(0), firstColors.ground, leaving, 1f)
                        if (arriving > 0f) drawAction(secondPainter, layouts.getOrNull(1), secondColors.ground, arriving, 1f)
                    }
                },
        )
        WeaveSurface(
            Modifier
                .weaveSwipeTranslation { offset.value.roundToInt() }
                .draggable(
                    rememberDraggableState { delta ->
                        val next = offset.value + delta
                        val logical = next * liveStartSign
                        val actions = if (logical > 0) liveStart else liveEnd
                        val allowed = (logical > 0 && liveStart.isNotEmpty()) || (logical < 0 && liveEnd.isNotEmpty())
                        // At once, not queued: a step running after the finger lifts would cancel the slide and leave the row hanging.
                        scope.launch(start = CoroutineStart.UNDISPATCHED) { offset.snapTo(if (allowed) next else 0f) }
                        val nowStage = if (allowed) stageFor(abs(next), actions) else 0
                        // One threshold tick on arming; moving between the two stages of one side only changes the action.
                        if (stage == 0 && nowStage > 0) haptics.threshold()
                        stage = nowStage
                        armStart = logical > 0
                    },
                    Orientation.Horizontal,
                    onDragStarted = {
                        // A finger may come back at any moment: catching the row cancels the settle
                        // (an action not yet triggered does not run) and the row follows the finger.
                        settleJob.job?.cancel()
                        settleJob.job = null
                        val logical = offset.value * liveStartSign
                        val onStart = logical > 0
                        stage = stageFor(abs(offset.value), if (onStart) liveStart else liveEnd)
                        armStart = onStart
                        // Resume the blend from where the catch froze it (the effect only reruns on a change).
                        scope.launch { blend.animateTo(stage.toFloat(), if (stage == 2) motion.color() else motion.snappy()) }
                    },
                    onDragStopped = { velocity ->
                        settleJob.job?.cancel()
                        val x = offset.value
                        val onStart = x * liveStartSign > 0
                        val actions = if (onStart) liveStart else liveEnd
                        val releaseStage = stageFor(abs(x), actions)
                        if (releaseStage > 0) {
                            // The action the finger was over at release; the fling's speed never chooses it.
                            val trigger = actions[releaseStage - 1].onTrigger
                            haptics.confirm()
                            settleJob.job = scope.launch {
                                // Off the edge the way it was going, carrying the finger's speed, then the action
                                // (which usually removes the row).
                                offset.animateTo(sign(x) * width, motion.drag(), initialVelocity = velocity)
                                trigger()
                                // Still here after the list had time to remove it: glide back. Disarmed only after the fade, or the
                                // effect above would animate the same value, cancel this and leave the row off screen.
                                blend.animateTo(0f, motion.enter())
                                stage = 0
                                armStart = false
                                offset.animateTo(0f, motion.gentle())
                            }
                        } else {
                            stage = 0
                            // Early release returns to rest on the zero-overshoot spring, never bouncing past the edge.
                            settleJob.job = scope.launch { offset.animateTo(0f, motion.gentle()) }
                        }
                    },
                ),
            shape = shape,
            ground = ground,
        ) { content() }
    }
}

/**
 * Moves the swiped row sideways with its layer, keeping the row's [WeaveTextStartLine] where it rests. A group reads
 * that line to start its divider above the row: the swipe moves the row, never the divider, and only the layer's
 * placement changes per frame, so the group item is not measured again during the swipe.
 */
private fun Modifier.weaveSwipeTranslation(offset: () -> Int): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    val line = placeable[WeaveTextStartLine]
    val lines = if (line != AlignmentLine.Unspecified) mapOf<AlignmentLine, Int>(WeaveTextStartLine to line) else emptyMap()
    layout(placeable.width, placeable.height, lines) {
        placeable.placeWithLayer(0, 0) {
            translationX = offset().toFloat()
        }
    }
}

@Preview
@Composable
private fun WeaveSwipeActionsPreview() {
    WeavePreview {
        WeaveSwipeActions(endActions = listOf(WeaveSwipeAction(Weave.icons.delete, "Delete") {})) { WeaveListRow("Swipe me") }
    }
}

@Preview
@Composable
private fun WeaveSwipeActionsTwoStagesPreview() {
    WeavePreview {
        WeaveSwipeActions(
            startActions = listOf(
                WeaveSwipeAction(Weave.icons.archive, "Archive", WeaveTone.Success) {},
                WeaveSwipeAction(Weave.icons.clock, "Schedule", WeaveTone.Warning) {},
            ),
            endActions = listOf(
                WeaveSwipeAction(Weave.icons.clock, "Schedule", WeaveTone.Warning) {},
                WeaveSwipeAction(Weave.icons.delete, "Delete") {},
            ),
        ) { WeaveListRow("Swipe further") }
    }
}
