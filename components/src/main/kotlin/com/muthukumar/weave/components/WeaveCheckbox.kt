package com.muthukumar.weave.components

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.vector.VectorGroup
import androidx.compose.ui.graphics.vector.VectorPath
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveChanged
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveIndication
import com.muthukumar.weave.WeaveMotion
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * A checkbox, optionally with a label that is part of the touch target. The fill scales up from 0.8 with a fade
 * and the tick trims in from its short leg, with a toggle haptic; unticking fades the whole box plainly and reduce
 * motion snaps the shapes. That is the feedback, so it draws no press wash.
 *
 * Use it for a yes or no setting. Don't use it for a single choice among options — use [WeaveRadio] or
 * [WeaveRadioList] instead; for a row that edits its own state in place, use [WeaveListRow] with `checked`.
 *
 * @param checked whether it is ticked.
 * @param onCheckedChange called with the new state.
 * @param modifier applied to the row.
 * @param label optional text after the box.
 * @param enabled false mutes it and ignores taps.
 * @param error true colours the outline of an unticked box in the danger colour; a ticked or mixed box stays filled.
 *   A disabled box keeps its disabled look.
 * @param errorMessage what a screen reader says is wrong ("Accept the terms to continue"), while [error] is true and the
 *   box is enabled. It is not drawn: show the same words near the box. Without it the error is only a colour.
 */
@WeaveComponent(
    WeaveCategory.Inputs,
    since = "0.1.0",
    keywords = ["checkbox", "tick", "toggle", "multi select", "agree", "terms"],
)
@WeaveChanged("0.2.0", "The check mark draws along its path; adds an error state and a tri-state overload")
@Composable
public fun WeaveCheckbox(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    enabled: Boolean = true,
    error: Boolean = false,
    errorMessage: String? = null,
) {
    val haptics = Weave.haptics
    CheckboxSurface(
        state = if (checked) ToggleableState.On else ToggleableState.Off,
        action = WeaveAction.Toggle(checked, { haptics.toggle(it); onCheckedChange(it) }, Role.Checkbox),
        modifier = modifier,
        label = label,
        enabled = enabled,
        error = error,
        errorMessage = errorMessage,
    )
}

/**
 * A checkbox that can be on, off or partly on ("some items selected"), optionally with a label that is part
 * of the touch target. The fill scales up with a fade, the check trims in from its short leg and the horizontal
 * bar opens from the middle; the toggle haptic matches the state change a tap produced.
 *
 * Use it for "select all" over a list or a tree of choices. Don't use it for a single on/off setting — use the
 * boolean [WeaveCheckbox] overload instead.
 *
 * @param state on, off or [ToggleableState.Indeterminate] (a horizontal bar on the filled box).
 * @param onClick called on a tap; the caller decides the next state.
 * @param modifier applied to the row.
 * @param label optional text after the box.
 * @param enabled false mutes it and ignores taps.
 * @param error true colours the outline of an unticked box in the danger colour; a ticked or mixed box stays filled.
 * @param errorMessage what a screen reader says is wrong, while [error] is true and the box is enabled. It is not drawn:
 *   show the same words near the box.
 */
@WeaveComponent(
    WeaveCategory.Inputs,
    since = "0.2.0",
    keywords = ["checkbox", "tristate", "select all", "mixed", "partly checked"],
)
@Composable
public fun WeaveCheckbox(
    state: ToggleableState,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    enabled: Boolean = true,
    error: Boolean = false,
    errorMessage: String? = null,
) {
    val haptics = Weave.haptics
    // The caller decides what a tap does, so the haptic follows the state that actually arrived, not an assumption.
    var armed by remember { mutableStateOf(false) }
    var taps by remember { mutableIntStateOf(0) }
    val answerTime = LocalViewConfiguration.current.longPressTimeoutMillis
    // A caller may answer a little late, or refuse. After as long as a press needs to be a long one the tap is over: a
    // change that comes later has another cause and is not felt.
    LaunchedEffect(taps) {
        delay(answerTime)
        armed = false
    }
    var lastState by remember { mutableStateOf(state) }
    LaunchedEffect(state) {
        if (state != lastState) {
            lastState = state
            if (armed) {
                armed = false
                haptics.toggle(state == ToggleableState.On)
            }
        }
    }
    CheckboxSurface(
        state = state,
        action = WeaveAction.TriState(state, {
            armed = true
            taps++
            onClick()
        }),
        modifier = modifier,
        label = label,
        enabled = enabled,
        error = error,
        errorMessage = errorMessage,
    )
}

/** The shared row and box of both checkbox overloads. */
@Composable
private fun CheckboxSurface(
    state: ToggleableState,
    action: WeaveAction,
    modifier: Modifier,
    label: String?,
    enabled: Boolean,
    error: Boolean,
    errorMessage: String?,
) {
    val c = Weave.colors
    val on = if (enabled) c.accent else c.textDisabled
    val filled = state != ToggleableState.Off
    val outline = when {
        filled -> on
        error && enabled -> c.danger
        enabled -> c.borderStrong
        else -> c.border
    }
    val problem = errorMessage?.takeIf { error && enabled && it.isNotBlank() }
    val motion = Weave.motion
    val boxMotion = remember { CheckboxMotion(state) }
    LaunchedEffect(state) { boxMotion.moveTo(state, motion, this) }
    // NoRipple: the box filling and the mark drawing are the feedback. The row (box and label) is the touch target.
    WeaveSurface(
        action,
        WeaveIndication.NoRipple,
        modifier
            .then(if (problem != null) Modifier.semantics { error(problem) } else Modifier)
            .heightIn(min = Weave.size.touchMin),
        enabled = enabled,
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Weave.space.space3),
        ) {
            WeaveSurface(
                Modifier.size(Weave.size.iconMd),
                shape = Weave.shapes.indicator,
                ground = Color.Transparent,
                border = outline,
                borderWidth = Weave.stroke.emphasis,
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier.matchParentSize().graphicsLayer { alpha = boxMotion.fillAlpha.value },
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        Modifier.matchParentSize().graphicsLayer {
                            val scale = boxMotion.fillScale.value
                            scaleX = scale
                            scaleY = scale
                        },
                    ) {
                        WeaveSurface(
                            Modifier.matchParentSize(),
                            shape = Weave.shapes.indicator,
                            ground = on,
                        ) {}
                    }
                    CheckboxMark(boxMotion, Modifier.size(Weave.size.iconSm))
                }
            }
            WeaveVisible(label) { WeaveText(it, color = if (enabled) c.text else c.textDisabled) }
        }
    }
}

/** One box's fill and mark animation, read in draw. Fill scales from 0.8 with a fade; the mark trims from its short leg. */
@Stable
private class CheckboxMotion(initial: ToggleableState) {
    val fillAlpha = Animatable(if (initial != ToggleableState.Off) 1f else 0f)
    val fillScale = Animatable(1f)
    val check = Animatable(if (initial == ToggleableState.On) 1f else 0f)
    val bar = Animatable(if (initial == ToggleableState.Indeterminate) 1f else 0f)
    private var last = initial

    suspend fun moveTo(state: ToggleableState, motion: WeaveMotion, scope: CoroutineScope) {
        if (state == last) return
        val previous = last
        last = state
        val snappy = motion.snappy<Float>()
        val color = motion.color<Float>()
        val trim = motion.enter<Float>()
        if (state == ToggleableState.Off) {
            // Unticking is quick and plain: no scale and no retracting mark; the whole box fades away together.
            fillScale.snapTo(1f)
            fillAlpha.animateTo(0f, color)
            check.snapTo(0f)
            bar.snapTo(0f)
            return
        }
        if (motion.reduced) {
            // Shapes snap; only colour fades.
            fillScale.snapTo(1f)
            check.snapTo(if (state == ToggleableState.On) 1f else 0f)
            bar.snapTo(if (state == ToggleableState.Indeterminate) 1f else 0f)
            fillAlpha.animateTo(1f, color)
            return
        }
        if (previous == ToggleableState.Off) {
            // The fill scales up from 0.8 with a fade; the mark follows about three frames (~50ms) later, so the
            // fill is already coming in when the tick starts and the whole change still finishes in about 220ms.
            val fadingOut = fillAlpha.value > 0f
            if (!fadingOut) {
                fillScale.snapTo(0.8f)
                check.snapTo(0f)
                bar.snapTo(0f)
            }
            scope.launch { fillAlpha.animateTo(1f, color) }
            if (state == ToggleableState.On) {
                bar.snapTo(0f)
                scope.launch {
                    repeat(TICK_DELAY_FRAMES) { withFrameNanos { } }
                    check.animateTo(1f, trim)
                }
            } else {
                scope.launch { check.animateTo(0f, snappy) }
                scope.launch {
                    repeat(TICK_DELAY_FRAMES) { withFrameNanos { } }
                    bar.animateTo(1f, trim)
                }
            }
            fillScale.animateTo(1f, snappy)
        } else {
            fillScale.snapTo(1f)
            scope.launch { fillAlpha.animateTo(1f, color) }
            scope.launch { check.animateTo(if (state == ToggleableState.On) 1f else 0f, trim) }
            bar.animateTo(if (state == ToggleableState.Indeterminate) 1f else 0f, trim)
        }
    }
}

/** Frames between the fill starting and the mark starting: about 50 ms at 60 fps. */
private const val TICK_DELAY_FRAMES = 3

/**
 * Draws [mark] trimmed to [fraction] inside a square or rectangular icon box, scaled from the icon's viewport,
 * with [stroke] width. Shared by the checkbox and the success state so the mark has one drawing path.
 */
internal fun DrawScope.drawWeaveCheckMark(
    mark: CheckPath,
    icon: ImageVector,
    fraction: Float,
    color: Color,
    strokeWidth: Dp,
) {
    if (fraction <= 0f) return
    val scale = minOf(size.width / icon.viewportWidth, size.height / icon.viewportHeight)
    if (scale <= 0f) return
    val tickStroke = Stroke(width = strokeWidth.toPx() / scale, cap = mark.cap, join = mark.join)
    val dx = (size.width - icon.viewportWidth * scale) / 2f
    val dy = (size.height - icon.viewportHeight * scale) / 2f
    translate(dx, dy) {
        scale(scale, scale, pivot = Offset.Zero) {
            drawPath(mark.pathAt(fraction), color, style = tickStroke)
        }
    }
}

/**
 * The tick or the indeterminate bar, drawn from the theme's check icon at [WeaveIcons.check], scaled into
 * the box's icon area. The tick is trimmed from the end of its original path (the short leg) at
 * [Weave.stroke.tick] width; both are read in draw.
 */
@Composable
private fun CheckboxMark(motion: CheckboxMotion, modifier: Modifier) {
    val icon = Weave.icons.check
    val tickWidth = Weave.stroke.tick
    val mark = remember(icon) { CheckPath(icon) }
    val markColor = Weave.colors.onAccent
    val barLength = Weave.space.space3
    val barWidth = Weave.stroke.emphasis
    Box(
        modifier.drawWithCache {
            val lengthPx = barLength.toPx()
            val widthPx = barWidth.toPx()
            onDrawBehind {
                val barFraction = motion.bar.value.coerceIn(0f, 1f)
                if (barFraction > 0f) {
                    val half = lengthPx / 2f * barFraction
                    drawLine(
                        markColor,
                        Offset(center.x - half, center.y),
                        Offset(center.x + half, center.y),
                        strokeWidth = widthPx,
                        cap = StrokeCap.Round,
                    )
                }
                val checkFraction = motion.check.value.coerceIn(0f, 1f)
                drawWeaveCheckMark(mark, icon, checkFraction, markColor, tickWidth)
            }
        },
    )
}

/**
 * The trim path built from [icon]'s own path data (every `VectorPath` under its root), so the finished tick
 * is the theme's icon and a theme that swaps the glyph keeps it. It is trimmed from the path's end (the short
 * leg) with [PathMeasure.getSegment], so no reversed copy is built.
 */
internal class CheckPath(icon: ImageVector) {
    val path: Path
    val measure: PathMeasure
    val length: Float
    val cap: StrokeCap
    val join: StrokeJoin
    private val segment = Path()

    init {
        val vectors = mutableListOf<VectorPath>()
        fun collect(group: VectorGroup) {
            for (node in group) {
                when (node) {
                    is VectorPath -> vectors += node
                    is VectorGroup -> collect(node)
                }
            }
        }
        collect(icon.root)
        val parser = PathParser()
        vectors.forEach { parser.addPathNodes(it.pathData) }
        path = parser.toPath()
        measure = PathMeasure()
        measure.setPath(path, false)
        length = measure.length
        val first = vectors.firstOrNull()
        cap = first?.strokeLineCap ?: StrokeCap.Round
        join = first?.strokeLineJoin ?: StrokeJoin.Round
    }

    /** The part of the path from its end back [fraction] of its length: 0 invisible, 1 whole. */
    fun pathAt(fraction: Float): Path {
        if (fraction >= 1f || length <= 0f) return path
        val f = fraction.coerceIn(0f, 1f)
        segment.reset()
        measure.getSegment(length * (1f - f), length, segment, true)
        return segment
    }
}

@Preview
@Composable
private fun WeaveCheckboxPreview() {
    WeavePreview { WeaveCheckbox(checked = true, onCheckedChange = {}, label = "Don't ask again") }
}

@Preview
@Composable
private fun WeaveCheckboxStatesPreview() {
    WeavePreview {
        Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space4)) {
            WeaveCheckbox(checked = false, onCheckedChange = {})
            WeaveCheckbox(checked = true, onCheckedChange = {})
            WeaveCheckbox(state = ToggleableState.Indeterminate, onClick = {})
            WeaveCheckbox(checked = false, onCheckedChange = {}, error = true)
        }
    }
}
