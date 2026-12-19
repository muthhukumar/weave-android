package com.muthukumar.weave.components

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorProducer
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveChanged
import com.muthukumar.weave.WeaveColors
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveEqualWidthRow
import com.muthukumar.weave.WeaveForEach
import com.muthukumar.weave.WeaveLift
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.weaveInteractive
import com.muthukumar.weave.weavePressScale

/**
 * A segmented control: two to four equal options on a track; the selected pill glides between them, with a haptic
 * tick. Pressing an option scales only that option's icon and label, never its cell, ground or the pill.
 * For more than four use a single-choice [WeaveChipRow] or [WeaveTabs]: the labels no longer fit.
 *
 * One progress drives the pill and the labels: at the start of a move each cell's lit share is remembered and then
 * blended to its target, so only the cell left and the cell reached change (a skipped middle cell stays unlit),
 * and an interrupted move continues from what is on screen. An option may carry an icon before its label. Labels
 * share one style chosen by measuring once per width: label when every option fits, otherwise caption, so no
 * option ends in an early ellipsis while another fits; where a label has no room beside its icon all icons go.
 *
 * @param options the options, found by value; two equal values are a mistake the caller must not make.
 * @param selected the value that is chosen; a value that is not in [options] draws no pill.
 * @param onSelect called with the tapped option's value; not called for the option already chosen.
 * @param label the words of an option.
 * @param modifier applied to the control.
 * @param icon an optional glyph for an option, from `Weave.icons`; null (the default) shows words only.
 * @param enabled false greys the whole control out, ignores taps, keeps it out of the keyboard's reach and says
 *   "disabled" to a screen reader.
 */
@WeaveComponent(
    WeaveCategory.Inputs,
    since = "0.1.0",
    keywords = ["segmented", "toggle", "switch views", "tabs", "filter", "range", "one of many"],
)
@WeaveChanged(
    "0.2.0",
    "Chooses by value, with an icon per option and a disabled control",
)
@Composable
public fun <T : Any> WeaveSegmented(
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    label: (T) -> String,
    modifier: Modifier = Modifier,
    icon: (T) -> ImageVector? = { null },
    enabled: Boolean = true,
) {
    SegmentedRow(
        options = options,
        selectedIndex = options.indexOf(selected),
        onSelectIndex = { if (options[it] != selected) onSelect(options[it]) },
        label = label,
        icon = icon,
        modifier = modifier,
        enabled = enabled,
    )
}

private const val CELL_PRESS_SCALE = 0.94f

/** The one segmented control: it is told which index is chosen (or -1) and answers with an index. */
@Composable
private fun <T : Any> SegmentedRow(
    options: List<T>,
    selectedIndex: Int,
    onSelectIndex: (Int) -> Unit,
    label: (T) -> String,
    icon: (T) -> ImageVector?,
    modifier: Modifier,
    enabled: Boolean,
) {
    val c = Weave.colors
    val haptics = Weave.haptics
    val mark = rememberWeaveMark(selectedIndex)
    val labels = options.map(label)
    val hasIcon = options.map { icon(it) != null }
    val measurer = rememberTextMeasurer()
    val labelStyle = Weave.type.label
    val captionStyle = Weave.type.caption
    val density = LocalDensity.current
    val gap = Weave.space.space1
    val (pillGround, trackGround) = segmentedGrounds(c, Weave.mode.isDark)
    // The width is taken by a regular layout pass (not BoxWithConstraints), so a parent can still ask for
    // intrinsic sizes; the label measurement below is remembered per width and runs once on each change.
    var widthPx by remember { mutableIntStateOf(0) }
    WeaveSurface(
        modifier
            .fillMaxWidth()
            .height(Weave.size.touchMin - Weave.space.space1),
        shape = Weave.shapes.pill,
        ground = trackGround,
    ) {
        Box(Modifier.fillMaxSize().padding(Weave.space.space05).onSizeChanged { widthPx = it.width }) {
            // One measurement per width: all options share one type role, dropping to caption together when label
            // would ellipsize any of them.
            val labelsInfo = remember(widthPx, labels, hasIcon, measurer, density, labelStyle, captionStyle, gap) {
                val cellPx = widthPx / options.size.coerceAtLeast(1)
                val available = cellPx - with(density) { gap.roundToPx() } * 2
                fun widths(style: TextStyle) = labels.map { measurer.measure(it, style, maxLines = 1).size.width }
                val labelWidths = widths(labelStyle)
                val style = if (widthPx <= 0 || labelWidths.all { it <= available }) labelStyle else captionStyle
                val labelPx = if (style == labelStyle) labelWidths else widths(captionStyle)
                val widestIconLabel = labelPx.indices.maxOfOrNull { if (hasIcon[it]) labelPx[it] else 0 } ?: 0
                SegmentedLabelFit(style, widestIconLabel)
            }
            // The pill always sits above its track (lighter); Raised adds the hairline under "borders" and the
            // small shadow under "shadows". Nothing to mark: it fades out where it is.
            WeaveSurface(
                Modifier
                    .cellMark(options.size, { mark.position.value })
                    .testTag(SELECTION_MARK_TAG)
                    .fillMaxHeight()
                    .graphicsLayer { alpha = mark.shown.value },
                shape = Weave.shapes.pill,
                ground = pillGround,
                lift = WeaveLift.Raised,
            ) {}
            WeaveEqualWidthRow(Modifier.fillMaxWidth().fillMaxHeight()) {
                WeaveForEach(options.indices.toList(), key = { it }) { i ->
                    val source = remember { MutableInteractionSource() }
                    val option = options[i]
                    val ink = ColorProducer { if (enabled) lerp(c.textSecondary, c.accentText, mark.lit(i)) else c.textDisabled }
                    val glyph = icon(option)
                    Box(
                        Modifier.fillMaxHeight().weaveInteractive(
                            WeaveAction.Select(i == selectedIndex, { if (i != selectedIndex) haptics.tick(); onSelectIndex(i) }, Role.Tab),
                            source,
                            enabled = enabled,
                            focusShape = Weave.shapes.pill,
                        ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(Modifier.weavePressScale(source, CELL_PRESS_SCALE), verticalAlignment = Alignment.CenterVertically) {
                            if (glyph != null) {
                                WeaveIcon(glyph, contentDescription = null, modifier = Modifier.onlyWithRoomFor(labelsInfo.widestIconLabel, Weave.space.space1), tint = ink, size = Weave.size.iconSm)
                            }
                            WeaveText(
                                labels[i],
                                ink,
                                Modifier.padding(horizontal = Weave.space.space1),
                                style = labelsInfo.style,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

private class SegmentedLabelFit(val style: TextStyle, val widestIconLabel: Int)
/**
 * An icon before a label: there with [gap] on both sides while a label [label] pixels wide (and its own [gap] on both
 * sides) still fits beside it, and gone, without taking room, when it doesn't.
 */
private fun Modifier.onlyWithRoomFor(label: Int, gap: Dp): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(Constraints())
    val space = gap.roundToPx()
    val fits = placeable.width + label + space * 4 <= constraints.maxWidth
    layout(if (fits) placeable.width + space else 0, placeable.height) { if (fits) placeable.placeRelative(space, 0) }
}

/**
 * The selected pill and the track of [WeaveSegmented]. The pill is always the lighter, so it reads as raised, and the
 * track is never the ground it lies on: a screen, a group's surface or a sheet. Dark: `skeleton` on `controlGround`.
 * Light: the lightest ground on the darkest one (`controlGround`, or `surfaceOverlay` in a theme whose controls are white).
 */
internal fun segmentedGrounds(c: WeaveColors, dark: Boolean): Pair<Color, Color> {
    if (dark) return c.skeleton to c.controlGround
    val grounds = listOf(c.surface, c.controlGround, c.surfaceOverlay)
    return grounds.maxBy { it.luminance() } to grounds.minBy { it.luminance() }
}

@Preview
@Composable
private fun WeaveSegmentedPreview() {
    WeavePreview { WeaveSegmented(listOf("Day", "Week", "Month"), "Week", {}, label = { it }) }
}