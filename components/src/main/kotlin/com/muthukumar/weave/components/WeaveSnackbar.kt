package com.muthukumar.weave.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.AlignmentLine
import androidx.compose.ui.layout.FirstBaseline
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.LastBaseline
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveChanged
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveIndication
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.weaveLiveRegion
import kotlin.math.roundToInt

/** How many lines a snackbar's message may take before it ends in an ellipsis. */
private const val MESSAGE_LINES = 3

/** The least contrast a tone's icon needs against the snackbar's inverted ground. Icons are not text. */
private const val ICON_CONTRAST = 3.0

/** How many 5% steps the icon's ink may take from the status colour toward the snackbar's ink. */
private const val ICON_STEPS = 20

/**
 * The snackbar itself: a short message with an optional action ("Undo"). Usually shown through
 * [WeaveSnackbarHost]; use it directly only in custom hosts.
 *
 * The ground is the inverted page and the message is its ink, so the snackbar reads as a message arriving over the
 * app. A [tone] leaves that ground alone and colours the leading icon instead; the icon is moved from the status
 * colour toward the message's ink until it reads at 3:1 on the inverted ground, so every tone is legible in light and
 * dark. An [actionLabel] stays beside the message while it is short; a long one moves under the message rather than
 * squeezing it. [countdownProgress] draws a hairline along the bottom edge that shrinks from its end toward its start,
 * inside the surface's rounded corners.
 *
 * The message is a polite live region, so a screen reader says it once when the snackbar appears. It is announced
 * again for a new snackbar even when the words are the same, because the host contains each snackbar separately.
 *
 * @param message what just happened ("Task deleted"); three lines at most, then an ellipsis.
 * @param modifier applied to the snackbar.
 * @param actionLabel an optional action, shown with [onAction].
 * @param onAction called when the action is tapped.
 * @param tone the colour of the leading icon; [WeaveTone.Neutral] keeps the snackbar's own ink.
 * @param icon an optional leading icon from `Weave.icons`, drawn in [tone]'s colour.
 * @param countdownProgress how much time is left, 1 = all of it, 0 = none; read while drawing, so the line follows a
 *   running countdown without recomposing. Null draws no line.
 */
@WeaveComponent(WeaveCategory.Feedback, since = "0.1.0", keywords = ["snackbar", "toast", "undo", "message", "confirmation"])
@WeaveChanged("0.2.0", "Adds a tone, a leading icon and a countdown line; a long action moves under the message")
@Composable
public fun WeaveSnackbar(
    message: String,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: () -> Unit = {},
    tone: WeaveTone = WeaveTone.Neutral,
    icon: ImageVector? = null,
    countdownProgress: (() -> Float)? = null,
) {
    val c = Weave.colors
    val space = Weave.space
    val messageStyle = Weave.type.callout
    val actionStyle = Weave.type.label
    val measurer = rememberTextMeasurer()
    val iconInk = tone.snackbarIconInk()
    val hairline = Weave.stroke.hairline
    val lineInk = c.background.copy(alpha = Weave.opacity.dimmed)
    WeaveSurface(
        modifier
            .widthIn(max = Weave.size.snackbarMaxWidth)
            .heightIn(min = Weave.size.touchMin)
            // One node for a screen reader: the message is its text, so the host's "Dismiss" action lands beside it
            // and the action button (which merges its own label) stays a button of its own.
            .semantics(mergeDescendants = true) {}
            .weaveLiveRegion(),
        shape = Weave.shapes.control,
        ground = c.text,
        contentColor = c.background,
        contentAlignment = Alignment.CenterStart,
    ) {
        // As tall as the snackbar's own minimum, so the countdown line sits on the surface's bottom edge even
        // when the message alone is shorter than a touch target.
        BoxWithConstraints(
            Modifier
                .heightIn(min = Weave.size.touchMin)
                .then(
                    if (countdownProgress == null) {
                        Modifier
                    } else {
                        Modifier.drawBehind {
                            val left = countdownProgress().coerceIn(0f, 1f)
                            val thickness = hairline.toPx()
                            val start = if (layoutDirection == LayoutDirection.Rtl) size.width * (1f - left) else 0f
                            drawRect(
                                lineInk,
                                topLeft = Offset(start, size.height - thickness),
                                size = Size(size.width * left, thickness),
                            )
                        }
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            val room = if (actionLabel == null) {
                0
            } else {
                measurer.measure(AnnotatedString(actionLabel), actionStyle, maxLines = 1).size.width +
                    with(LocalDensity.current) { (space.space3 * 2).roundToPx() }
            }
            // More than half the row is an action that would leave the message a column of broken words: it goes
            // under the message instead.
            val under = actionLabel != null && constraints.maxWidth != Constraints.Infinity && room > constraints.maxWidth / 2
            Column(Modifier.padding(start = space.space4, end = space.space1)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // The icon and the words are centred as one, so a taller button beside them can't pull them apart.
                    FirstLineRow(
                        icon = {
                            WeaveRowSlot(icon, Modifier.padding(end = space.space3)) { WeaveIcon(it, contentDescription = null, tint = iconInk) }
                        },
                        Modifier.weight(1f, fill = false).padding(top = space.space3, bottom = space.space3, end = space.space3),
                    ) { WeaveText(message, style = messageStyle, maxLines = MESSAGE_LINES) }
                    if (!under) {
                        WeaveRowSlot(actionLabel) { label -> SnackbarAction(label, onAction, actionStyle) }
                    }
                }
                // Under the message it has the whole row to itself: a long label is not squeezed into a column.
                if (under) {
                    WeaveRowSlot(actionLabel, Modifier.align(Alignment.End)) { label ->
                        SnackbarAction(label, onAction, actionStyle)
                    }
                }
            }
        }
    }
}

/**
 * An [icon] beside [words], centred on their first line: measured from the words' own baselines, so it holds for every
 * type role, text size and number of lines. The icon never moves the words.
 */
@Composable
internal fun FirstLineRow(icon: @Composable () -> Unit, modifier: Modifier = Modifier, words: @Composable () -> Unit) {
    Layout(content = { Box { icon() }; Box(propagateMinConstraints = true) { words() } }, modifier = modifier, measurePolicy = FirstLinePolicy)
}

/** See [FirstLineRow]. The sizes a parent may ask for are the words' in the room the icon leaves, not in no room at all. */
private object FirstLinePolicy : MeasurePolicy {
    override fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult {
        val (mark, text) = measurables
        val loose = constraints.copy(minWidth = 0, minHeight = 0)
        val drawn = mark.measure(loose)
        val room = if (constraints.hasBoundedWidth) (constraints.maxWidth - drawn.width).coerceAtLeast(0) else Constraints.Infinity
        val written = text.measure(loose.copy(minWidth = (constraints.minWidth - drawn.width).coerceIn(0, room), maxWidth = room))
        val first = written[FirstBaseline]
        val last = written[LastBaseline]
        // From the first baseline to the last is the height of all lines but one.
        val lines = if (first == AlignmentLine.Unspecified || last == AlignmentLine.Unspecified) 0 else last - first
        val middle = (written.height - lines) / 2f
        return layout(drawn.width + written.width, written.height) {
            drawn.placeRelative(0, (middle - drawn.height / 2f).roundToInt())
            written.placeRelative(drawn.width, 0)
        }
    }

    private fun room(measurables: List<IntrinsicMeasurable>, width: Int): Int =
        if (width == Constraints.Infinity) width else (width - measurables[0].maxIntrinsicWidth(Constraints.Infinity)).coerceAtLeast(0)

    override fun IntrinsicMeasureScope.minIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int =
        measurables[1].minIntrinsicHeight(room(measurables, width))

    override fun IntrinsicMeasureScope.maxIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int =
        measurables[1].maxIntrinsicHeight(room(measurables, width))

    override fun IntrinsicMeasureScope.minIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int =
        measurables.sumOf { it.minIntrinsicWidth(height) }

    override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int =
        measurables.sumOf { it.maxIntrinsicWidth(height) }
}

/** The action's button: the snackbar's ink, its own 48dp target, and no fill of its own. */
@Composable
private fun SnackbarAction(label: String, onAction: () -> Unit, style: TextStyle) {
    WeaveSurface(
        WeaveAction.Click(onAction),
        WeaveIndication.TonalRipple,
        Modifier.heightIn(min = Weave.size.touchMin),
        shape = Weave.shapes.control,
        contentAlignment = Alignment.Center,
    ) {
        WeaveText(label, Modifier.padding(horizontal = Weave.space.space3), style = style, maxLines = 1)
    }
}

/**
 * A slot in a row that opens and closes sideways instead of popping: it keeps the last value while it closes, its
 * width follows the gentle spring and what is inside fades with it. A slot that starts filled does not animate: the
 * first value is already at full width, so nothing moves when the component first appears.
 *
 * @param value what to show; null closes the slot.
 * @param modifier applied to the slot's box (alignment, the gap that belongs to it).
 * @param content the slot's content for the last shown value.
 */
@Composable
internal fun <T : Any> WeaveRowSlot(value: T?, modifier: Modifier = Modifier, content: @Composable (T) -> Unit) {
    val last = remember { LastSlot<T>() }
    if (value != null) last.value = value
    val open = animateFloatAsState(if (value != null) 1f else 0f, Weave.motion.gentle(), label = "weave-row-slot")
    val gone by remember { derivedStateOf { open.value <= 0f } }
    val shown = last.value
    if (shown == null || (value == null && gone)) return
    Box(
        modifier
            .clipToBounds()
            .layout { measurable, constraints ->
                val placeable = measurable.measure(constraints)
                val width = (placeable.width * open.value).roundToInt()
                layout(width, placeable.height) { placeable.placeRelativeWithLayer(0, 0) { alpha = open.value.coerceIn(0f, 1f) } }
            },
    ) { content(shown) }
}

/** The last value a [WeaveRowSlot] showed, kept so its content stays whole while the slot closes. */
private class LastSlot<T : Any> {
    var value: T? = null
}

/**
 * The ink of a snackbar's leading icon: [WeaveTone.Neutral] uses the snackbar's own ink; every other tone takes its
 * status colour and moves it toward that ink in 5% steps until it reads at 3:1 on the inverted ground, because a
 * status colour that reads on a light page cannot read on a near-black snackbar (and the other way round in dark).
 */
@Composable
@ReadOnlyComposable
internal fun WeaveTone.snackbarIconInk(): Color {
    val c = Weave.colors
    if (this == WeaveTone.Neutral) return c.background
    val ground = c.text
    val status = fill()
    if (contrastAgainst(status, ground) >= ICON_CONTRAST) return status
    for (step in 1..ICON_STEPS) {
        val ink = lerp(status, c.background, step / ICON_STEPS.toFloat())
        if (contrastAgainst(ink, ground) >= ICON_CONTRAST) return ink
    }
    return c.background
}

/** WCAG 2.2 contrast between two opaque colours, from their relative luminance. */
private fun contrastAgainst(a: Color, b: Color): Double {
    val first = a.luminance().toDouble()
    val second = b.luminance().toDouble()
    return (maxOf(first, second) + 0.05) / (minOf(first, second) + 0.05)
}

@Preview
@Composable
private fun WeaveSnackbarPreview() {
    WeavePreview { WeaveSnackbar("Task deleted", actionLabel = "Undo") }
}

@Preview
@Composable
private fun WeaveSnackbarTonePreview() {
    WeavePreview { WeaveSnackbar("Upload failed", actionLabel = "Retry", tone = WeaveTone.Danger, icon = Weave.icons.error) }
}
