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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorProducer
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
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

/**
 * A segmented control: two to four equal options on a track; the selected pill glides between them, with a haptic
 * tick. For more than four use a single-choice [WeaveChipRow] or [WeaveTabs]: the labels no longer fit.
 *
 * One progress drives the pill and the labels, so a label under half the pill is half lit: the colour can never lag or
 * lead the pill. An option may carry an icon before its label. Where one of the labels has no room beside its icon
 * (large text, a narrow control) all icons go, and only then is a label cut.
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
    "Chooses by value, with an icon per option and a disabled control; the index call is a deprecated shim",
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

/**
 * [WeaveSegmented] over a list of labels chosen by position, kept so a caller that counts its options still compiles.
 *
 * @param options the option labels, two to four.
 * @param selected the selected index; an index that is not in [options] draws no pill and crashes nothing.
 * @param onSelect called with the tapped index.
 * @param modifier applied to the control.
 */
@WeaveComponent(
    WeaveCategory.Inputs,
    since = "0.1.0",
    keywords = ["segmented", "toggle", "switch views", "tabs", "filter", "range", "one of many"],
)
@Deprecated(
    message = "The segmented control chooses by value now. Pass selected = options[i], onSelect = { value -> … } and " +
        "label = { it }.",
    replaceWith = ReplaceWith(
        "WeaveSegmented(options, options[selected], { onSelect(options.indexOf(it)) }, label = { it }, modifier = modifier)",
        "com.muthukumar.weave.components.WeaveSegmented",
    ),
)
@Composable
public fun WeaveSegmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    SegmentedRow(
        options = options,
        selectedIndex = selected.takeIf { it in options.indices } ?: -1,
        onSelectIndex = onSelect,
        label = { it },
        icon = { null },
        modifier = modifier,
        enabled = true,
    )
}

/** The one segmented control behind both overloads: it is told which index is chosen (or -1) and answers with an index. */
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
    // The widest label that has an icon decides for all of them: icons on some options only would look broken.
    val measurer = rememberTextMeasurer()
    val style = Weave.type.label
    val widest = options.maxOfOrNull { if (icon(it) == null) 0 else measurer.measure(label(it), style, maxLines = 1).size.width } ?: 0
    val (pillGround, trackGround) = segmentedGrounds(c, Weave.mode.isDark)
    WeaveSurface(
        modifier
            .fillMaxWidth()
            .height(Weave.size.touchMin - Weave.space.space1),
        shape = Weave.shapes.pill,
        ground = trackGround,
    ) {
        Box(Modifier.fillMaxSize().padding(Weave.space.space05)) {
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
                    // The ink is the pill's share over this cell, read while drawing: a gliding pill recomposes no label.
                    val ink = ColorProducer { if (enabled) lerp(c.textSecondary, c.accentText, mark.lit(i)) else c.textDisabled }
                    val glyph = icon(option)
                    // NoRipple: the pill gliding is the feedback.
                    Box(
                        Modifier.fillMaxHeight().weaveInteractive(
                            WeaveAction.Select(i == selectedIndex, { if (i != selectedIndex) haptics.tick(); onSelectIndex(i) }, Role.Tab),
                            source,
                            enabled = enabled,
                            // The pill is what a person sees; the ring is drawn in its shape, by the cell, over it.
                            focusShape = Weave.shapes.pill,
                        ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (glyph != null) {
                                WeaveIcon(glyph, contentDescription = null, modifier = Modifier.onlyWithRoomFor(widest, Weave.space.space1), tint = ink, size = Weave.size.iconSm)
                            }
                            WeaveText(
                                label(option),
                                ink,
                                Modifier.padding(horizontal = Weave.space.space1),
                                style = Weave.type.label,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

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