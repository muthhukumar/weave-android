package com.muthukumar.weave.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.util.lerp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveIndication
import com.muthukumar.weave.WeaveInteraction
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.components.internal.rememberFieldCursor
import com.muthukumar.weave.weaveInteractive

/**
 * A search field with a search icon and a clear button that appears once there is text: a pill with the text fields'
 * one border, a hairline at rest and the focus ring while typing. A control that only looks like it and opens a search
 * screen is the overload with `onClick`. With
 * [collapsible] it starts as a round search button and grows into the field when tapped: one pill that
 * widens from its start edge with the icon pinned inside it, while the text fades in. Growing is the answer to
 * the tap, so it does not ripple. Its close button clears
 * the query, then shrinks it back.
 *
 * @param query the search text.
 * @param onQueryChange called with the new text.
 * @param modifier applied to the field.
 * @param placeholder shown while empty.
 * @param collapsible true starts collapsed to an icon button.
 */
@WeaveComponent(WeaveCategory.Inputs, since = "0.1.0")
@Composable
public fun WeaveSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Search",
    collapsible: Boolean = false,
) {
    val c = Weave.colors
    val motion = Weave.motion
    var opened by rememberSaveable { mutableStateOf(query.isNotEmpty()) }
    val open = opened || !collapsible
    val focus = remember { FocusRequester() }
    val source = remember { MutableInteractionSource() }
    val focused by source.collectIsFocusedAsState()
    val press = remember { MutableInteractionSource() }
    // The collapsed pill is a button: the surface draws its focus ring and hover in the pill's shape. While open the
    // field's own border is the focus line, so it takes no interaction (nothing would draw a second ring).
    val ring = remember(press) { WeaveInteraction(press, WeaveIndication.NoRipple) }
    // The same pill from button to field: its width moves on snappy, what is written in it fades on enter.
    val width = animateFloatAsState(if (open) 1f else 0f, motion.snappy(), label = "weave-search-width")
    val fade = animateFloatAsState(if (open) 1f else 0f, motion.enter(), label = "weave-search-text")
    val showsField by remember { derivedStateOf { fade.value > 0f } }
    val pill = remember { ExpandingPill() }
    val round = Weave.space.space10 + Weave.space.space1
    val touch = Weave.size.touchMin
    WeaveSurface(
        modifier
            .pillSize(pill, round, touch) { width.value }
            .then(
                if (open) {
                    Modifier
                } else {
                    Modifier
                        .weaveInteractive(WeaveAction.Click({ opened = true }), press)
                        .semantics { contentDescription = placeholder }
                },
            ),
        shape = Weave.shapes.pill,
        ground = if (open) c.surfaceRaised else c.controlGround,
        // One border slot, as in WeaveTextField: the hairline grows into the focus ring. The round button has none.
        border = when {
            !open -> c.border.copy(alpha = 0f)
            focused -> c.focusRing
            else -> c.border
        },
        borderWidth = if (focused && open) Weave.stroke.focus else Dp.Hairline,
        interaction = if (open) null else ring,
    ) {
        Row(
            Modifier.pillContent(pill, round, touch) { width.value }.padding(start = Weave.space.space3),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Weave.space.space2),
        ) {
            // In the round button the icon is an icon button's, centred in the circle; it never moves from there.
            WeaveIcon(
                Weave.icons.search,
                contentDescription = null,
                Modifier.testTag(SEARCH_ICON_TAG),
                tint = if (open) c.textSecondary else c.text,
                size = if (collapsible) Weave.size.iconMd else Weave.size.iconSm,
            )
            if (showsField) {
                if (collapsible) LaunchedEffect(open) { if (open) focus.requestFocus() else focus.freeFocus() }
                Box(Modifier.weight(1f).graphicsLayer { alpha = fade.value }) {
                    if (query.isEmpty()) WeaveText(placeholder, color = c.textTertiary, maxLines = 1)
                    val cursor = rememberFieldCursor(query)
                    BasicTextField(
                        cursor.value(query), { cursor.change(it, onQueryChange) }, Modifier.fillMaxWidth().focusRequester(focus), enabled = open,
                        textStyle = Weave.type.body.copy(color = c.text), singleLine = true, cursorBrush = SolidColor(c.focusRing),
                        interactionSource = source,
                    )
                }
                // The close button sits at the far edge: it shows once the pill has grown past it, so the edge never cuts it.
                WeaveVisible(
                    query.takeIf { it.isNotEmpty() || collapsible },
                    Modifier.graphicsLayer { alpha = fade.value * ((width.value - CLOSE_SHOWS_FROM) / (1f - CLOSE_SHOWS_FROM)).coerceIn(0f, 1f) },
                ) {
                    WeaveIconButton(Weave.icons.close, "Clear search", onClick = {
                        if (query.isEmpty()) opened = false
                        onQueryChange("")
                    }, ground = false, tint = c.textSecondary)
                }
            }
        }
    }
}

/** The full width of a pill that is growing from a round button, shared by the pill and its content while measuring. */
private class ExpandingPill {
    var full = 0
}

/** Sizes the pill: [openness] 0 is a [round] circle, 1 the whole width. The row around it keeps [touch]'s height throughout. */
private fun Modifier.pillSize(pill: ExpandingPill, round: Dp, touch: Dp, openness: () -> Float): Modifier = layout { measurable, constraints ->
    val small = round.roundToPx()
    pill.full = if (constraints.hasBoundedWidth) constraints.maxWidth else maxOf(constraints.minWidth, small * UNBOUNDED_FIELD)
    val w = lerp(small, pill.full, openness().coerceIn(0f, 1f))
    val placeable = measurable.measure(constraints.copy(minWidth = w, maxWidth = w, minHeight = 0))
    val h = maxOf(placeable.height, touch.roundToPx())
    layout(w, h) { placeable.place(0, (h - placeable.height) / 2) }
}

/** Lays the content out at the full width, cut off by the pill: growing uncovers the text, which never reflows or moves. */
private fun Modifier.pillContent(pill: ExpandingPill, round: Dp, touch: Dp, openness: () -> Float): Modifier = layout { measurable, constraints ->
    val placeable = measurable.measure(constraints.copy(minWidth = pill.full, maxWidth = pill.full, minHeight = 0))
    val h = lerp(round.roundToPx(), maxOf(placeable.height, touch.roundToPx()), openness().coerceIn(0f, 1f))
    layout(constraints.maxWidth, h) { placeable.place(0, (h - placeable.height) / 2) }
}

/** How open the pill of a search field is when its close button, inside the far edge, starts to show. */
private const val CLOSE_SHOWS_FROM = 0.95f

/** How many times its round size an open search field is where nothing bounds its width (a scrolling row). */
private const val UNBOUNDED_FIELD = 6

/** Test tag of the icon that stays put while [WeaveSearchField] opens. */
internal const val SEARCH_ICON_TAG = "weave-search-icon"

@Preview
@Composable
private fun WeaveSearchFieldPreview() {
    WeavePreview { WeaveSearchField("", {}) }
}
/**
 * A search field that only opens a search screen: the same pill, border, icon and placeholder as the field, but a tap
 * calls [onClick] instead of bringing up the keyboard. Use it at the top of a browse screen; never draw one by hand.
 *
 * @param onClick called on tap: open the search screen.
 * @param modifier applied to the field.
 * @param placeholder what can be searched.
 */
@WeaveComponent(WeaveCategory.Inputs, since = "0.1.0")
@Composable
public fun WeaveSearchField(onClick: () -> Unit, modifier: Modifier = Modifier, placeholder: String = "Search") {
    val c = Weave.colors
    WeaveSurface(
        WeaveAction.Click(onClick),
        WeaveIndication.TonalRipple,
        modifier.fillMaxWidth().heightIn(min = Weave.size.touchMin),
        shape = Weave.shapes.pill,
        ground = c.surfaceRaised,
        border = c.border,
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            Modifier.padding(start = Weave.space.space3),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Weave.space.space2),
        ) {
            WeaveIcon(Weave.icons.search, contentDescription = null, tint = c.textSecondary, size = Weave.size.iconSm)
            WeaveText(placeholder, Modifier.weight(1f), style = Weave.type.body, color = c.textTertiary, maxLines = 1)
        }
    }
}

@Preview
@Composable
private fun WeaveSearchFieldTriggerPreview() {
    WeavePreview { WeaveSearchField(onClick = {}, placeholder = "Search tasks and projects") }
}
