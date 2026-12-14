package com.muthukumar.weave.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.util.lerp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveColors
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveEqualWidthRow
import com.muthukumar.weave.WeaveForEach
import com.muthukumar.weave.WeaveLift
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.weaveInteractive
import kotlin.math.abs

/**
 * A segmented control: two to four equal options on a track; the selected pill glides between them,
 * with a haptic tick. For more than four use a single-choice [WeaveChipRow] or [WeaveTabs]: the labels no longer fit.
 *
 * @param options the option labels, two to four.
 * @param selected the selected index.
 * @param onSelect called with the tapped index.
 * @param modifier applied to the control.
 */
@WeaveComponent(WeaveCategory.Inputs, since = "0.1.0")
@Composable
public fun WeaveSegmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val c = Weave.colors
    val motion = Weave.motion
    val haptics = Weave.haptics
    // One progress drives the pill and the labels: a label is lit by how much of the pill sits under it,
    // so the colour can never lag or lead the pill.
    val position = animateFloatAsState(selected.toFloat(), motion.snappy(), label = "weave-segmented-pill")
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
            // small shadow under "shadows".
            WeaveSurface(
                Modifier.cellMark(options.size, { position.value }).testTag(SELECTION_MARK_TAG).fillMaxHeight(),
                shape = Weave.shapes.pill,
                ground = pillGround,
                lift = WeaveLift.Raised,
            ) {}
            WeaveEqualWidthRow(Modifier.fillMaxWidth().fillMaxHeight()) {
                WeaveForEach(options.withIndex().toList(), key = { it.index }) { (i, text) ->
                    val source = remember { MutableInteractionSource() }
                    // NoRipple: the pill gliding is the feedback.
                    Box(
                        Modifier.fillMaxHeight().weaveInteractive(
                            WeaveAction.Select(i == selected, { if (i != selected) haptics.tick(); onSelect(i) }, Role.Tab), source,
                            // The pill is what a person sees; the ring is drawn in its shape, by the cell, over it.
                            focusShape = Weave.shapes.pill,
                        ),
                        contentAlignment = Alignment.Center,
                    ) {
                        WeaveText(
                            text,
                            { lerp(c.textSecondary, c.accentText, (1f - abs(position.value - i)).coerceIn(0f, 1f)) },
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
    WeavePreview { WeaveSegmented(listOf("Day", "Week", "Month"), 1, {}) }
}
