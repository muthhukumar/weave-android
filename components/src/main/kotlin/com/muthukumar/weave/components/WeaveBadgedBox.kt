package com.muthukumar.weave.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.layout
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import kotlin.math.roundToInt
import kotlin.math.sqrt
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveBadgeValue
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.contentOn
import com.muthukumar.weave.description

/**
 * Marks its content with a badge: a dot for "something is there", or a count of what is waiting. Use it on an icon or
 * an avatar. A button has its own `badge` ([WeaveIconButton]): wrapped in this box, a screen reader would stop twice,
 * first on the count and then on the button.
 *
 * The badge hangs on the content's top-end corner and takes no room, so nothing beside it moves when the count
 * changes or the badge comes and goes; a screen reader hears the content and then the badge ("3 new", and only
 * the content once the badge is on its way out). A count of zero or less shows nothing. Larger content such as an
 * avatar or an icon button hangs it on the 45° point of its inscribed circle, so a dot touches the rim of a
 * round picture instead of floating in the empty corner of its box.
 *
 * Don't use it for a label that sits in the flow — that is [WeaveBadge]. Don't use it for a number a person
 * needs to read exactly on a crowded row: a count above 99 reads "99+".
 *
 * @param badge what to show: a dot, a count, or null for none (the badge animates out, keeping its last count
 *   while it leaves).
 * @param modifier applied to the box; the content decides its size.
 * @param content the icon, avatar or button being marked.
 */
@WeaveComponent(WeaveCategory.Display, since = "0.2.0", keywords = ["badge", "count", "unread", "notification dot"])
@Composable
public fun WeaveBadgedBox(
    badge: WeaveBadgeValue?,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val c = Weave.colors
    Box(modifier.semantics(mergeDescendants = true) {}) {
        content()
        WeaveContentBadge(badge, ground = c.danger, contentColor = c.contentOn(c.danger), announce = true)
    }
}

/**
 * The badge drawn over the content it marks — here and in the nav bar, so a dot and a count sit alike on an icon,
 * an avatar and an icon button. It takes no room: the content decides the box's size.
 *
 * @param badge what to show; null animates the last one out.
 * @param ground the badge's fill (a dot, a count pill).
 * @param contentColor the count's ink.
 * @param announce true appends the badge's description to the merged content the badge marks.
 */
@Composable
internal fun BoxScope.WeaveContentBadge(
    badge: WeaveBadgeValue?,
    ground: Color,
    contentColor: Color,
    announce: Boolean,
) {
    val overlap = Weave.space.space1
    val iconLimit = Weave.size.iconLg
    // A full-size layer, so the badge can measure the box it hangs on: an avatar is round, its box's corner is not.
    Box(Modifier.matchParentSize()) {
        WeaveBadgeLayer(badge, Modifier.align(Alignment.TopEnd).hangOffCorner(overlap, iconLimit), ground, contentColor, announce)
    }
}

/**
 * The badge itself, placed by [modifier] and taking no layout room: it is where a screen reader hears the badge
 * when [announce] is true, and silent where the component it sits in already says it (the nav bar's state
 * description). Colours come from the caller so a bar can keep its own look.
 *
 * @param badge what to show; null animates the last one out.
 * @param modifier placement of the zero-size anchor, e.g. `Modifier.align(Alignment.TopEnd)` plus a corner.
 * @param ground the badge's fill (a dot, a count pill).
 * @param contentColor the count's ink.
 * @param announce true appends the badge's description to the merged content the badge marks.
 */
@Composable
internal fun WeaveBadgeLayer(
    badge: WeaveBadgeValue?,
    modifier: Modifier,
    ground: Color,
    contentColor: Color,
    announce: Boolean,
) {
    val visible = badge.visibleText() != null || badge == WeaveBadgeValue.Dot
    // The last badge stays on screen while it animates out, so a count never changes to nothing mid-fade.
    var last by remember { mutableStateOf<WeaveBadgeValue?>(null) }
    if (visible) last = badge
    // Only a badge that is still wanted is announced: one on its way out keeps its count drawn but has nothing
    // left to say, so a screen reader never hears a number that is gone.
    val description = if (announce && visible) badge?.description.orEmpty() else ""
    val motion = Weave.motion
    // The description sits on the layer, not on the badge that animates: it changes the moment the badge is no
    // longer wanted, while the count it was drawn with finishes leaving in silence.
    Box(
        modifier.clearAndSetSemantics {
            if (description.isNotEmpty()) this[SemanticsProperties.ContentDescription] = listOf(description)
        },
    ) {
        AnimatedVisibility(
            visible = visible,
            // The fade is an effect and the scale is movement, so each takes its own kind of spec.
            enter = fadeIn(motion.enter()) + scaleIn(motion.snappy(), initialScale = BADGE_START_SCALE),
            exit = fadeOut(motion.enter()) + scaleOut(motion.snappy(), targetScale = BADGE_START_SCALE),
            label = "weave-badge",
        ) {
            last?.let { Badge(it, ground, contentColor) }
        }
    }
}

/**
 * The two shapes a badge has: a dot, or a count in a pill at least a line tall. Purely visual: [WeaveBadgeLayer]
 * clears its digits and says the count once, as "3 new", so it is never heard as "3" as well.
 */
@Composable
private fun Badge(badge: WeaveBadgeValue, ground: Color, contentColor: Color) {
    when (badge) {
        WeaveBadgeValue.Dot -> WeaveSurface(
            Modifier.size(Weave.space.space2),
            shape = Weave.shapes.round,
            ground = ground,
        ) {}
        is WeaveBadgeValue.Count -> WeaveSurface(
            Modifier.sizeIn(minWidth = Weave.space.space4, minHeight = Weave.space.space4),
            shape = Weave.shapes.pill,
            ground = ground,
            contentColor = contentColor,
            contentAlignment = Alignment.Center,
        ) {
            val text = badge.visibleText() ?: return@WeaveSurface
            WeaveRollingNumber(text, Modifier.padding(horizontal = Weave.space.space1), style = Weave.type.caption, color = contentColor)
        }
    }
}

/**
 * The badge's visible text: "3", "99+" above [com.muthukumar.weave.WeaveMetrics.badgeMaxCount], and null for a
 * dot (which shows no text) and for a count of zero or less (which shows no badge at all).
 */
internal fun WeaveBadgeValue?.visibleText(): String? = when (this) {
    null, WeaveBadgeValue.Dot -> null
    is WeaveBadgeValue.Count -> when {
        count <= 0 -> null
        count > Weave.metrics.badgeMaxCount -> "${Weave.metrics.badgeMaxCount}+"
        else -> count.toString()
    }
}

/**
 * Places a zero-size badge on its parent's top-end corner without taking room: it starts [overlap] inside the
 * corner and grows outwards, its middle half of that step below the top, so a count never covers the icon it
 * marks. Content whose shorter side is over [iconLimit] has no corner to hang on — an avatar is a circle inside a
 * square box — so its anchor is the 45° point of the inscribed circle instead, 0.146 of the shorter side inwards
 * on both axes, and the badge straddles the rim. Mirrors in right-to-left.
 */
private fun Modifier.hangOffCorner(overlap: Dp, iconLimit: Dp): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(Constraints())
    val intoCorner = overlap.roundToPx()
    val shorterSide = minOf(constraints.maxWidth, constraints.maxHeight)
    val inset = if (shorterSide > iconLimit.roundToPx()) (shorterSide * INSCRIBED_POINT).roundToInt() else 0
    layout(0, 0) {
        placeable.placeRelative(-(inset + intoCorner), inset + intoCorner / 2 - placeable.height / 2)
    }
}

/** The badge starts this much smaller than full size when it arrives (F-BADGE): a small pop, not a zoom. */
private const val BADGE_START_SCALE: Float = 0.8f

/** The 45° point of a circle sits (1 − 1/√2) / 2 (about 0.146) of the shorter side from its box's corner. */
private val INSCRIBED_POINT: Float = (0.5 * (1.0 - 1.0 / sqrt(2.0))).toFloat()

@Preview
@Composable
private fun WeaveBadgedBoxPreview() {
    WeavePreview {
        WeaveBadgedBox(WeaveBadgeValue.Count(3)) { WeaveIcon(Weave.icons.bell, "Alerts") }
    }
}
