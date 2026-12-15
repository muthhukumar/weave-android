package com.muthukumar.weave.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.invalidateMeasurement
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.invisibleToUser
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.util.lerp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveBasicField
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveChanged
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveIndication
import com.muthukumar.weave.WeaveInteraction
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.WeaveWidthClass
import com.muthukumar.weave.components.internal.rememberFieldCursor
import com.muthukumar.weave.weaveInteractive

/**
 * A search field with a search icon and a clear button: a pill with the text fields' one border, a hairline at rest
 * and the focus ring while typing. The clear button appears once there is text; on a [collapsible] field it is also
 * there while the field is empty and shrinks the field back to the round search button. A control that only looks like
 * it and opens a search screen is the overload with `onClick`. With
 * [collapsible] it starts as a round search button and grows into the field when tapped: one pill that
 * widens from its start edge with the icon pinned inside it, while the text fades in. Growing is the answer to
 * the tap, so it does not ripple.
 *
 * On an [WeaveWidthClass.Expanded] window [collapsible] is ignored: the field is always shown, without taking focus,
 * and its clear button shows only while there is text. Escape with focus in the field clears the text and keeps focus,
 * or, when the field is empty, leaves it and closes a collapsible field to the round button.
 *
 * @param query the search text.
 * @param onQueryChange called with the new text.
 * @param modifier applied to the field.
 * @param placeholder shown while empty.
 * @param collapsible true starts collapsed to an icon button on Compact and Medium windows; ignored on Expanded.
 * @param onSearch called with the text as it is when the keyboard's Search action or hardware Enter is pressed, also
 *   when empty or only spaces. The soft keyboard then hides and the field keeps focus. Null leaves the keyboard's key
 *   as it is.
 * @param label the field's screen-reader name; by default the placeholder. The drawn placeholder is never read, so
 *   an empty field says its label once and a filled field its text and its label. The collapsed round button is named
 *   by the label.
 */
@WeaveComponent(
    WeaveCategory.Inputs,
    since = "0.1.0",
    keywords = ["search", "find", "filter", "query", "clear", "collapsible search"],
)
@WeaveChanged(
    "0.2.0",
    "Rebuilt on WeaveBasicField: onSearch, label, Escape clears then leaves, and the expanded-width field ignores " +
        "collapsible",
)
@Composable
public fun WeaveSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Search",
    collapsible: Boolean = false,
    onSearch: ((String) -> Unit)? = null,
    label: String = placeholder,
) {
    val c = Weave.colors
    val motion = Weave.motion
    val expanded = Weave.window.width == WeaveWidthClass.Expanded
    val collapsibleNow = collapsible && !expanded
    var opened by rememberSaveable { mutableStateOf(query.isNotEmpty()) }
    val focus = remember { FocusRequester() }
    val source = remember { MutableInteractionSource() }
    var focused by remember { mutableStateOf(false) }
    // A field that is open because it has focus (an empty field on Expanded width, before the window narrows) stays
    // open while focused, then collapses once it is left empty and unfocused.
    val open = !collapsibleNow || opened || query.isNotEmpty() || focused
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
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    // Focus is asked for only when the person opens the collapsed button, never because the window grew or a
    // non-empty query arrived.
    var focusOnOpen by remember { mutableStateOf(query.isNotEmpty() && collapsibleNow) }
    val latestQuery by rememberUpdatedState(query)
    val latestOnQueryChange by rememberUpdatedState(onQueryChange)
    val latestOnSearch by rememberUpdatedState(onSearch)
    val keyboardOptions = if (onSearch != null) KeyboardOptions.Default.copy(imeAction = ImeAction.Search) else KeyboardOptions.Default
    val keyboardActions = if (onSearch != null) {
        KeyboardActions(onSearch = {
            latestOnSearch?.invoke(latestQuery)
            keyboard?.hide()
        })
    } else {
        KeyboardActions.Default
    }
    var escapePending by remember { mutableStateOf(false) }
    // In keyboard mode clearing focus lets Android refocus the first focusable (the field itself when it is alone).
    // Keeping the field unfocusable for the frame focus is cleared stops that jump; it is focusable again next frame.
    var leaving by remember { mutableStateOf(false) }
    LaunchedEffect(leaving) {
        if (leaving) {
            withFrameNanos { }
            focusManager.clearFocus()
            withFrameNanos { }
            leaving = false
        }
    }
    val escape = if (open) {
        Modifier.onKeyEvent { event ->
            if (event.key != Key.Escape) return@onKeyEvent false
            when (event.type) {
                KeyEventType.KeyDown -> {
                    if (latestQuery.isNotEmpty()) {
                        if (!focused) focus.requestFocus()
                        latestOnQueryChange("")
                    } else {
                        escapePending = true
                    }
                    true
                }
                KeyEventType.KeyUp -> {
                    if (escapePending) {
                        escapePending = false
                        if (collapsibleNow) {
                            opened = false
                            focusOnOpen = false
                        }
                        leaving = true
                    }
                    true
                }
                else -> false
            }
        }
    } else {
        Modifier
    }
    val enterRepeatGuard = if (open && onSearch != null) {
        Modifier.onPreviewKeyEvent { event ->
            (event.key == Key.Enter || event.key == Key.NumPadEnter) &&
                event.type == KeyEventType.KeyDown &&
                event.nativeKeyEvent.repeatCount > 0
        }
    } else {
        Modifier
    }
    val shownField = expanded || showsField
    WeaveSurface(
        modifier
            .pillSize(pill, round, touch) { if (expanded) 1f else width.value }
            .then(enterRepeatGuard)
            .then(
                if (open) {
                    escape
                } else {
                    Modifier
                        .weaveInteractive(WeaveAction.Click({ opened = true; focusOnOpen = true }), press)
                        .semantics { contentDescription = label }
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
            Modifier.pillContent(pill, round, touch) { if (expanded) 1f else width.value }.padding(start = Weave.space.space3),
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
            if (shownField) {
                if (collapsibleNow) {
                    LaunchedEffect(focusOnOpen) {
                        if (focusOnOpen) {
                            focusOnOpen = false
                            focus.requestFocus()
                        }
                    }
                    LaunchedEffect(open) {
                        if (!open) focus.freeFocus()
                    }
                }
                Box(
                    Modifier.weight(1f).graphicsLayer { alpha = if (expanded) 1f else fade.value },
                ) {
                    if (query.isEmpty()) {
                        WeaveText(placeholder, Modifier.decorativePlaceholder(), color = c.textTertiary, maxLines = 1)
                    }
                    val cursor = rememberFieldCursor(query)
                    WeaveBasicField(
                        value = cursor.value(query),
                        onValueChange = { cursor.change(it, onQueryChange) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focus)
                            .onFocusChanged { focused = it.isFocused }
                            .focusProperties { canFocus = !leaving },
                        style = Weave.type.body,
                        color = c.text,
                        enabled = open,
                        singleLine = true,
                        keyboardOptions = keyboardOptions,
                        keyboardActions = keyboardActions,
                        semanticLabel = label,
                        interactionSource = source,
                    )
                }
                // The close button sits at the far edge: it shows once the pill has grown past it, so the edge never cuts it.
                WeaveVisible(
                    query.takeIf { it.isNotEmpty() || collapsibleNow },
                    Modifier.graphicsLayer {
                        alpha = if (expanded) {
                            1f
                        } else {
                            fade.value * ((width.value - CLOSE_SHOWS_FROM) / (1f - CLOSE_SHOWS_FROM)).coerceIn(0f, 1f)
                        }
                    },
                ) {
                    WeaveIconButton(Weave.icons.close, "Clear search", onClick = {
                        if (query.isEmpty()) {
                            opened = false
                            focusOnOpen = false
                            leaving = true
                        } else if (collapsibleNow) {
                            // Clearing text keeps the field open, so a field filled elsewhere stays open after one tap.
                            opened = true
                        }
                        onQueryChange("")
                    }, ground = false, tint = c.textSecondary)
                }
            }
        }
    }
}

/**
 * Keeps the drawn placeholder out of the accessibility tree: the field's hint says the label instead, so it is read
 * once. `weaveHidden()` would do the same, but it also hides the placeholder node itself from tests that check the
 * collapsing top bar hides its search field; TalkBack skips either.
 */
@Suppress("DEPRECATION")
private fun Modifier.decorativePlaceholder(): Modifier = semantics(mergeDescendants = true) { invisibleToUser() }

/** The full width of a pill that is growing from a round button, shared by the pill and its content while measuring. */
private class ExpandingPill {
    var full = 0
}

/** Sizes the pill: [openness] 0 is a [round] circle, 1 the whole width. The row around it keeps [touch]'s height throughout. */
private fun Modifier.pillSize(pill: ExpandingPill, round: Dp, touch: Dp, openness: () -> Float): Modifier =
    then(PillSizeElement(pill, round, touch, openness))

private data class PillSizeElement(
    val pill: ExpandingPill,
    val round: Dp,
    val touch: Dp,
    val openness: () -> Float,
) : ModifierNodeElement<PillSizeNode>() {
    override fun create(): PillSizeNode = PillSizeNode(pill, round, touch, openness)
    override fun update(node: PillSizeNode) {
        node.pill = pill
        node.round = round
        node.touch = touch
        node.openness = openness
        node.invalidateMeasurement()
    }
}

private class PillSizeNode(
    var pill: ExpandingPill,
    var round: Dp,
    var touch: Dp,
    var openness: () -> Float,
) : Modifier.Node(), LayoutModifierNode {
    override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints): MeasureResult {
        val small = round.roundToPx()
        pill.full = if (constraints.hasBoundedWidth) constraints.maxWidth else maxOf(constraints.minWidth, small * UNBOUNDED_FIELD)
        val w = lerp(small, pill.full, openness().coerceIn(0f, 1f))
        val placeable = measurable.measure(constraints.copy(minWidth = w, maxWidth = w, minHeight = 0))
        val h = maxOf(placeable.height, touch.roundToPx())
        return layout(w, h) { placeable.placeRelative(0, (h - placeable.height) / 2) }
    }

    private fun IntrinsicMeasureScope.heightOf(content: Int): Int {
        val open = openness().coerceIn(0f, 1f)
        return maxOf(touch.roundToPx(), if (open <= 0f) 0 else content)
    }

    override fun IntrinsicMeasureScope.minIntrinsicHeight(measurable: IntrinsicMeasurable, width: Int): Int =
        heightOf(measurable.minIntrinsicHeight(width))

    override fun IntrinsicMeasureScope.maxIntrinsicHeight(measurable: IntrinsicMeasurable, width: Int): Int =
        heightOf(measurable.maxIntrinsicHeight(width))

    override fun IntrinsicMeasureScope.minIntrinsicWidth(measurable: IntrinsicMeasurable, height: Int): Int =
        if (openness().coerceIn(0f, 1f) <= 0f) round.roundToPx() else maxOf(touch.roundToPx(), measurable.minIntrinsicWidth(height))

    override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurable: IntrinsicMeasurable, height: Int): Int =
        if (openness().coerceIn(0f, 1f) <= 0f) round.roundToPx() else maxOf(touch.roundToPx(), measurable.maxIntrinsicWidth(height))
}

/** Lays the content out at the full width, cut off by the pill: growing uncovers the text, which never reflows or moves. */
private fun Modifier.pillContent(pill: ExpandingPill, round: Dp, touch: Dp, openness: () -> Float): Modifier =
    then(PillContentElement(pill, round, touch, openness))

private data class PillContentElement(
    val pill: ExpandingPill,
    val round: Dp,
    val touch: Dp,
    val openness: () -> Float,
) : ModifierNodeElement<PillContentNode>() {
    override fun create(): PillContentNode = PillContentNode(pill, round, touch, openness)
    override fun update(node: PillContentNode) {
        node.pill = pill
        node.round = round
        node.touch = touch
        node.openness = openness
        node.invalidateMeasurement()
    }
}

private class PillContentNode(
    var pill: ExpandingPill,
    var round: Dp,
    var touch: Dp,
    var openness: () -> Float,
) : Modifier.Node(), LayoutModifierNode {
    override fun MeasureScope.measure(measurable: Measurable, constraints: Constraints): MeasureResult {
        val placeable = measurable.measure(constraints.copy(minWidth = pill.full, maxWidth = pill.full, minHeight = 0))
        val h = lerp(round.roundToPx(), maxOf(placeable.height, touch.roundToPx()), openness().coerceIn(0f, 1f))
        return layout(constraints.maxWidth, h) { placeable.placeRelative(0, (h - placeable.height) / 2) }
    }

    private fun IntrinsicMeasureScope.heightOf(content: Int): Int =
        lerp(round.roundToPx(), maxOf(content, touch.roundToPx()), openness().coerceIn(0f, 1f))

    override fun IntrinsicMeasureScope.minIntrinsicHeight(measurable: IntrinsicMeasurable, width: Int): Int =
        heightOf(measurable.minIntrinsicHeight(width))

    override fun IntrinsicMeasureScope.maxIntrinsicHeight(measurable: IntrinsicMeasurable, width: Int): Int =
        heightOf(measurable.maxIntrinsicHeight(width))

    override fun IntrinsicMeasureScope.minIntrinsicWidth(measurable: IntrinsicMeasurable, height: Int): Int =
        measurable.minIntrinsicWidth(height)

    override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurable: IntrinsicMeasurable, height: Int): Int =
        measurable.maxIntrinsicWidth(height)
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
@WeaveComponent(
    WeaveCategory.Inputs,
    since = "0.1.0",
    keywords = ["search", "find", "open search", "search screen"],
)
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
