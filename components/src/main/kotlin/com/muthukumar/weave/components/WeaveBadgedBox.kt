package com.muthukumar.weave.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveBadgeValue
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.contentOn
import com.muthukumar.weave.description

/**
 * Marks its content with a badge: a dot for "something is there", or a count of what is waiting. Use it on a
 * bell, an inbox tab, an avatar or an icon button.
 *
 * The badge hangs on the content's top-end corner and takes no room, so nothing beside it moves when the count
 * changes or the badge comes and goes; a screen reader hears the content and then the badge ("3 new"). A count
 * of zero or less shows nothing.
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
        WeaveBadgeLayer(
            badge,
            Modifier.align(Alignment.TopEnd).hangPastCorner(),
            ground = c.danger,
            contentColor = c.contentOn(c.danger),
            announce = true,
        )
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
    val visible = badge?.visibleText() != null || badge == WeaveBadgeValue.Dot
    // The last badge stays on screen while it animates out, so a count never changes to nothing mid-fade.
    var last by remember { mutableStateOf<WeaveBadgeValue?>(null) }
    if (visible) last = badge
    val description = if (announce) (if (visible) badge else last)?.description.orEmpty() else ""
    val motion = Weave.motion
    Box(modifier) {
        AnimatedVisibility(
            visible = visible,
            // The fade is an effect and the scale is movement, so each takes its own kind of spec.
            enter = fadeIn(motion.enter()) + scaleIn(motion.snappy(), initialScale = BADGE_START_SCALE),
            exit = fadeOut(motion.enter()) + scaleOut(motion.snappy(), targetScale = BADGE_START_SCALE),
            label = "weave-badge",
        ) {
            last?.let { Badge(it, ground, contentColor, description) }
        }
    }
}

/**
 * The two shapes a badge has: a dot, or a count in a pill at least a line tall. Its digits are hidden from a
 * screen reader and replaced by [description], so the count is heard once, as "3 new", and never as "3".
 */
@Composable
private fun Badge(badge: WeaveBadgeValue, ground: Color, contentColor: Color, description: String) {
    val spoken = Modifier.clearAndSetSemantics {
        if (description.isEmpty()) return@clearAndSetSemantics
        contentDescription = description
    }
    when (badge) {
        WeaveBadgeValue.Dot -> WeaveSurface(
            spoken.size(Weave.space.space2),
            shape = Weave.shapes.round,
            ground = ground,
        ) {}
        is WeaveBadgeValue.Count -> WeaveSurface(
            spoken.sizeIn(minWidth = Weave.space.space4, minHeight = Weave.space.space4),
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
 * Places a zero-size child on its parent's top-end corner, pushed a quarter of its own size past both edges: the
 * badge hangs over the corner without moving the icon, and the quarter that sticks out is what makes it read as
 * a mark on the corner rather than part of the picture. Mirrors in right-to-left.
 */
private fun Modifier.hangPastCorner(): Modifier = layout { measurable, _ ->
    val placeable = measurable.measure(Constraints())
    val out = placeable.width / CORNER_DIVISOR
    val up = placeable.height / CORNER_DIVISOR
    layout(0, 0) { placeable.placeRelative(-(placeable.width - out), -up) }
}

/** The badge starts this much smaller than full size when it arrives (F-BADGE): a small pop, not a zoom. */
private const val BADGE_START_SCALE: Float = 0.8f

/** A badge's offset is a quarter of its size, in both axes. */
private const val CORNER_DIVISOR: Int = 4

@Preview
@Composable
private fun WeaveBadgedBoxPreview() {
    WeavePreview {
        WeaveBadgedBox(WeaveBadgeValue.Count(3)) { WeaveIcon(Weave.icons.bell, "Alerts") }
    }
}
