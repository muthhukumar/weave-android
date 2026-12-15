package com.muthukumar.weave.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector4D
import androidx.compose.animation.core.VectorConverter
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.toSize
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveOverlayWindow
import com.muthukumar.weave.WeavePopup
import com.muthukumar.weave.WeavePopupPanel
import com.muthukumar.weave.WeavePopupPosition
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveScrimAndPanel
import com.muthukumar.weave.WeaveWidthClass
import com.muthukumar.weave.weaveHidden
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * A search field that opens into a search page: the pill of [WeaveSearchField], grown into a full-screen layer on a
 * phone or a popover under the bar on a wider window, with the field at the top, optional [scopes] and the
 * suggestions or results in [content].
 *
 * [expanded] belongs to the caller: the trigger only asks for it with `onExpandedChange(true)`, and the back arrow,
 * system Back or Escape ask for false. Collapsing keeps the query, and the trigger shows it as its words. While the
 * layer is open the trigger keeps its room but is hidden, and the layer's field takes the focus; the focus goes back
 * to the trigger once the layer is gone.
 *
 * On a Compact window the layer fills the screen over the bars, on the `background` ground: the field and the ground
 * grow out of the trigger's place, and go back to it (wherever it is by then) when the layer closes. The content runs
 * behind the navigation bar and ends at the keyboard. On Medium and wider it is a popover under the trigger's start
 * edge, [Weave.size.dialogMaxWidth] wide and no taller than the room down to the keyboard; a tap outside collapses it.
 * A window that changes between the two while expanded keeps the query, the focus and the scroll place; another query
 * starts at the top again.
 *
 * [content] sits in a column that scrolls under the fixed [scopes] row. A lazy list cannot be put in it without a
 * fixed height: a scrolling column gives its child unlimited height. Use a plain column of rows, or give the lazy
 * list a fixed height.
 *
 * @param query the search text.
 * @param onQueryChange called with the new text.
 * @param expanded whether the search layer is open.
 * @param onExpandedChange asked for true by the trigger and for false by the back arrow, Back and Escape.
 * @param onSearch called with the text as it is when the keyboard's search key is pressed; the layer stays open.
 * @param modifier applied to the search bar.
 * @param placeholder shown while the query is empty; also the layer's screen-reader title.
 * @param scopes the scope chips under the field, e.g. [WeaveSearchScopes]; they stay while [content] scrolls.
 * @param content the suggestions or results under the field.
 */
@WeaveComponent(
    WeaveCategory.Navigation,
    since = "0.2.0",
    keywords = ["search", "search bar", "search page", "suggestions", "scopes", "popover"],
)
@Composable
public fun WeaveSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    onSearch: (String) -> Unit,
    modifier: Modifier = Modifier,
    placeholder: String = "Search",
    scopes: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val compact = Weave.window.width == WeaveWidthClass.Compact
    val openGate = rememberTapGate()
    val closeGate = rememberTapGate()
    val latestExpanded by rememberUpdatedState(expanded)
    val requestOpen: () -> Unit = { if (!latestExpanded) openGate { onExpandedChange(true) } }
    val requestClose: () -> Unit = { if (latestExpanded) closeGate { onExpandedChange(false) } }
    val triggerFocus = remember { FocusRequester() }
    val scroll = rememberSaveable(saver = ScrollState.Saver) { ScrollState(0) }
    // The results of another query start at the top; the same query after a rotation stays where it was.
    val scrolledQuery = remember { arrayOf(query) }
    LaunchedEffect(query) {
        if (scrolledQuery[0] != query) {
            scrolledQuery[0] = query
            scroll.scrollTo(0)
        }
    }
    var trigger by remember { mutableStateOf(Rect.Zero) }
    var anchor by remember { mutableStateOf(Rect.Zero) }
    var layerDrawn by remember { mutableStateOf(false) }
    // The phone's layer keeps its window until the field has gone back to the trigger; the popover has no such return.
    var returned by remember { mutableStateOf(true) }
    LaunchedEffect(expanded) { if (expanded) returned = false }
    // A fresh opening grows out of the trigger; a layer that first appears open (a rotation, a restored screen)
    // is drawn at once, and so is one whose window changed while it stayed open.
    val lastExpanded = remember { booleanArrayOf(expanded) }
    val opening = expanded && !lastExpanded[0]
    SideEffect { lastExpanded[0] = expanded }
    val layerVisible = expanded || (compact && layerDrawn && !returned)
    val seen = remember { SeenOpen() }
    LaunchedEffect(expanded) { if (expanded) seen.opened = true }
    LaunchedEffect(layerDrawn, expanded) {
        if (!layerDrawn && seen.opened && !expanded) {
            seen.opened = false
            triggerFocus.requestFocus()
        }
    }
    val hidden = expanded || layerDrawn

    Box(modifier.onGloballyPositioned { anchor = it.windowBounds() }) {
        WeaveSearchField(
            onClick = requestOpen,
            modifier = Modifier
                .onGloballyPositioned { trigger = it.windowBounds() }
                .focusRequester(triggerFocus)
                .graphicsLayer { alpha = if (hidden) 0f else 1f }
                .weaveHidden(hidden)
                .testTag(SEARCH_TRIGGER_TAG),
            placeholder = query.ifEmpty { placeholder },
        )
        if (layerVisible || layerDrawn) {
            if (compact) {
                CompactSearchLayer(
                    windowVisible = layerVisible,
                    expanded = expanded,
                    requestClose = requestClose,
                    query = query,
                    onQueryChange = onQueryChange,
                    onSearch = onSearch,
                    placeholder = placeholder,
                    scopes = scopes,
                    content = content,
                    trigger = trigger,
                    scroll = scroll,
                    animateOpen = opening,
                    onDrawn = { layerDrawn = it },
                    onReturned = { returned = true },
                )
            } else {
                PopoverSearchLayer(
                    expanded = expanded,
                    requestClose = requestClose,
                    query = query,
                    onQueryChange = onQueryChange,
                    onSearch = onSearch,
                    placeholder = placeholder,
                    scopes = scopes,
                    content = content,
                    scroll = scroll,
                    anchor = anchor,
                    onDrawn = { layerDrawn = it },
                )
            }
        }
    }
}

/** Whether the layer has been opened once, so the trigger gets the focus back only after a real close. */
private class SeenOpen {
    var opened = false
}

/** The bounds of a node in its window, in pixels. */
private fun LayoutCoordinates.windowBounds(): Rect = Rect(positionInWindow(), size.toSize())

/** [from] at [fraction] 0 and [to] at 1, for every edge. */
private fun between(from: Rect, to: Rect, fraction: Float): Rect = Rect(
    left = from.left + (to.left - from.left) * fraction,
    top = from.top + (to.top - from.top) * fraction,
    right = from.right + (to.right - from.right) * fraction,
    bottom = from.bottom + (to.bottom - from.bottom) * fraction,
)

/** The field and its ground on their way from the trigger to their place, read in layout and draw only. */
@Stable
private class SearchGrowth {
    val field: Animatable<Rect, AnimationVector4D> = Animatable(Rect.Zero, Rect.VectorConverter)
    val ground: Animatable<Rect, AnimationVector4D> = Animatable(Rect.Zero, Rect.VectorConverter)

    /** True once the field has reached its place: the back arrow, which the field covers on the way, waits for it. */
    var arrived by mutableStateOf(false)
}

/**
 * Moves [SearchGrowth] from the trigger to the target and back, on the theme's shared-bounds spring. A layer that
 * first appears already open (a rotation) starts at the target, with no opening animation; a turn in the middle
 * continues from where it is. Calls [onReturned] once the way back is over.
 */
@Composable
private fun rememberSearchGrowth(
    expanded: Boolean,
    trigger: Rect,
    target: Rect,
    groundEnd: Rect,
    animateOpen: Boolean,
    onReturned: () -> Unit,
): SearchGrowth {
    val motion = Weave.motion
    val growth = remember { SearchGrowth() }
    var appeared by remember { mutableStateOf(false) }
    val returned by rememberUpdatedState(onReturned)
    LaunchedEffect(expanded, trigger, target, groundEnd) {
        if (!expanded && growth.field.value == Rect.Zero) {
            // Closed before it ever moved: there is no way back, and a window that waits for it would cover the app.
            returned()
            return@LaunchedEffect
        }
        if (target.isEmpty || trigger.isEmpty || groundEnd.isEmpty) return@LaunchedEffect
        if (!appeared) {
            appeared = true
            if (expanded && !animateOpen) {
                growth.arrived = true
                growth.field.snapTo(target)
                growth.ground.snapTo(groundEnd)
                return@LaunchedEffect
            }
        }
        if (expanded) {
            if (!growth.arrived) {
                if (growth.field.value == Rect.Zero) {
                    growth.field.snapTo(trigger)
                    growth.ground.snapTo(trigger)
                }
                val spec = motion.sharedBounds().createAnimationSpec(growth.field.value, target)
                coroutineScope {
                    launch { growth.field.animateTo(target, spec) }
                    launch { growth.ground.animateTo(groundEnd, spec) }
                }
                growth.arrived = true
            } else {
                growth.field.snapTo(target)
                growth.ground.snapTo(groundEnd)
            }
        } else {
            growth.arrived = false
            val spec = motion.sharedBounds().createAnimationSpec(growth.field.value, trigger)
            coroutineScope {
                launch { growth.field.animateTo(trigger, spec) }
                launch { growth.ground.animateTo(trigger, spec) }
            }
            returned()
        }
    }
    return growth
}

/** The full-screen layer of a Compact window: field at the top, scopes, scrolling content, over the bars. */
@Composable
private fun CompactSearchLayer(
    windowVisible: Boolean,
    expanded: Boolean,
    requestClose: () -> Unit,
    query: String,
    onQueryChange: (String) -> Unit,
    onSearch: (String) -> Unit,
    placeholder: String,
    scopes: (@Composable () -> Unit)?,
    content: @Composable ColumnScope.() -> Unit,
    trigger: Rect,
    scroll: ScrollState,
    animateOpen: Boolean,
    onDrawn: (Boolean) -> Unit,
    onReturned: () -> Unit,
) {
    val ground = Weave.colors.background
    // The dialog is a window of its own: its root would take the system's direction, not the one the app is in.
    val direction = LocalLayoutDirection.current
    var origin by remember { mutableStateOf(Offset.Zero) }
    var target by remember { mutableStateOf(Rect.Zero) }
    var groundEnd by remember { mutableStateOf(Rect.Zero) }
    val fieldFocus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val growth = rememberSearchGrowth(expanded, trigger, target, groundEnd, remember { animateOpen }, onReturned)
    LaunchedEffect(expanded) { if (!expanded) keyboard?.hide() }
    WeaveOverlayWindow(
        visible = windowVisible,
        onDismissRequest = requestClose,
        leavesFieldBelow = true,
        paneTitle = placeholder,
        behindStatusBar = ground,
    ) { transition ->
        DisposableEffect(Unit) {
            onDrawn(true)
            onDispose { onDrawn(false) }
        }
        CompositionLocalProvider(LocalLayoutDirection provides direction) {
            // A modal window with an opaque ground of its own: the panel's exit keeps the window until it ends.
            WeaveScrimAndPanel(
                transition = transition,
                onScrimClick = null,
                alignment = Alignment.TopStart,
                spec = Weave.motion.dialog(),
                scrim = true,
            ) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .onGloballyPositioned {
                            origin = it.positionInWindow()
                            groundEnd = it.windowBounds()
                        }
                        .escapeKey(requestClose)
                        .testTag(SEARCH_LAYER_TAG),
                ) {
                    Box(
                        Modifier
                            .fillMaxSize()
                            .drawBehind {
                                if (groundEnd.isEmpty) return@drawBehind
                                // Before the first frame of the motion it already covers the trigger: the field is never gone.
                                val g = growth.ground.value.takeIf { !it.isEmpty } ?: trigger
                                val r = g.translate(-origin.x, -origin.y)
                                val span = (groundEnd.width - trigger.width).coerceAtLeast(1f)
                                val p = ((r.width - trigger.width) / span).coerceIn(0f, 1f)
                                drawRoundRect(ground, r.topLeft, r.size, CornerRadius((trigger.height / 2f) * (1f - p)))
                            },
                    )
                    WeaveSearchField(
                        query = query,
                        onQueryChange = onQueryChange,
                        modifier = Modifier
                            // Before the first frame of the motion it already stands on the trigger: the field is never gone.
                            .fixedAt({ growth.field.value.takeIf { !it.isEmpty } ?: trigger }, { origin })
                            .focusRequester(fieldFocus)
                            .testTag(SEARCH_FIELD_TAG),
                        placeholder = placeholder,
                        onSearch = onSearch,
                    )
                    FocusOnOpen(expanded, fieldFocus)
                    Column(
                        Modifier
                            .fillMaxSize()
                            .drawWithContent {
                                // What is below the ground while it still grows stays hidden.
                                val g = growth.ground.value.takeIf { !it.isEmpty } ?: trigger
                                clipRect(g.left - origin.x, g.top - origin.y, g.right - origin.x, g.bottom - origin.y) { this@drawWithContent.drawContent() }
                            }
                            .windowInsetsPadding(WindowInsets.ime),
                    ) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .windowInsetsPadding(WindowInsets.statusBars)
                                .padding(horizontal = Weave.space.space2, vertical = Weave.space.space2),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            WeaveIconButton(
                                icon = Weave.icons.back,
                                contentDescription = "Back",
                                onClick = requestClose,
                                // On the way in and out the field passes over it: a tap there must not undo the opening.
                                enabled = growth.arrived,
                                modifier = Modifier.graphicsLayer {
                                    val from = trigger.width
                                    val to = target.width
                                    alpha = if (to > from) ((growth.field.value.width - from) / (to - from)).coerceIn(0f, 1f) else if (expanded) 1f else 0f
                                },
                                ground = false,
                            )
                            Box(
                                Modifier
                                    .weight(1f)
                                    .heightIn(min = Weave.size.touchMin)
                                    .onGloballyPositioned { target = it.windowBounds() }
                                    .testTag(SEARCH_SLOT_TAG),
                            )
                        }
                        Scopes(scopes)
                        SearchContent(expanded = expanded, animate = animateOpen, scroll = scroll, content = content)
                    }
                }
            }
        }
    }
}

/** The popover of a Medium or wider window: under the trigger's start edge, never past the keyboard. */
@Composable
private fun PopoverSearchLayer(
    expanded: Boolean,
    requestClose: () -> Unit,
    query: String,
    onQueryChange: (String) -> Unit,
    onSearch: (String) -> Unit,
    placeholder: String,
    scopes: (@Composable () -> Unit)?,
    content: @Composable ColumnScope.() -> Unit,
    scroll: ScrollState,
    anchor: Rect,
    onDrawn: (Boolean) -> Unit,
) {
    val density = LocalDensity.current
    val window = LocalWindowInfo.current.containerSize
    val ime = WindowInsets.ime.getBottom(density)
    val room = with(density) { (window.height - anchor.bottom.roundToInt() - ime).toDp() }
    // What the panel may take: the room below the trigger, less the popup's own margin and a little air above the keyboard.
    val panelMax = (room - Weave.space.space1 * 2 - Weave.space.space2).coerceAtLeast(Weave.space.space18 * 2)
    val fieldFocus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(expanded) { if (!expanded) keyboard?.hide() }
    WeavePopup(
        expanded = expanded,
        onDismissRequest = requestClose,
        position = WeavePopupPosition.Below,
        alignment = Alignment.Start,
        focusable = true,
    ) { transition ->
        DisposableEffect(Unit) {
            onDrawn(true)
            onDispose { onDrawn(false) }
        }
        WeavePopupPanel(
            transition = transition,
            minWidth = Weave.size.dialogMaxWidth,
            modifier = Modifier
                .heightIn(max = panelMax)
                .escapeKey(requestClose)
                .semantics { paneTitle = placeholder }
                .testTag(SEARCH_PANEL_TAG),
            contentPadding = PaddingValues(Weave.space.space2),
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                WeaveIconButton(Weave.icons.back, "Back", requestClose, ground = false)
                WeaveSearchField(
                    query = query,
                    onQueryChange = onQueryChange,
                    modifier = Modifier.weight(1f).focusRequester(fieldFocus).testTag(SEARCH_FIELD_TAG),
                    placeholder = placeholder,
                    onSearch = onSearch,
                )
            }
            FocusOnOpen(expanded, fieldFocus)
            Scopes(scopes)
            Column(
                Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
                    .verticalScroll(scroll)
                    .testTag(SEARCH_CONTENT_TAG),
            ) {
                content()
            }
        }
    }
}

/** Asks for the field's focus and the keyboard once per opening, also one that turns round a closing. */
@Composable
private fun FocusOnOpen(expanded: Boolean, focus: FocusRequester) {
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(expanded) {
        if (!expanded) return@LaunchedEffect
        withFrameNanos { }
        focus.requestFocus()
        keyboard?.show()
    }
}

/** The caller's scope chips, animated in and out. */
@Composable
private fun Scopes(scopes: (@Composable () -> Unit)?) {
    WeaveVisible(scopes) { slot ->
        Box(Modifier.padding(top = Weave.space.space2, bottom = Weave.space.space2)) { slot() }
    }
}

/** The scrolling suggestions or results, fading through when the layer opens. */
@Composable
private fun ColumnScope.SearchContent(
    expanded: Boolean,
    animate: Boolean,
    scroll: ScrollState,
    content: @Composable ColumnScope.() -> Unit,
) {
    val motion = Weave.motion
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(expanded) {
        if (expanded) {
            if (animate) withFrameNanos { }
            shown = true
        } else {
            shown = false
        }
    }
    AnimatedContent(
        targetState = shown,
        modifier = Modifier.weight(1f).fillMaxWidth(),
        transitionSpec = { motion.fadeThrough() },
        label = "weave-search-content",
    ) { open ->
        if (open) {
            Column(Modifier.fillMaxSize().verticalScroll(scroll).testTag(SEARCH_CONTENT_TAG)) {
                content()
                Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars))
            }
        } else {
            Box(Modifier.fillMaxSize())
        }
    }
}

/** Escape asks to close the layer, once; both edges are consumed so the field does not clear itself instead. */
private fun Modifier.escapeKey(requestClose: () -> Unit): Modifier = onPreviewKeyEvent { event ->
    if (event.key != Key.Escape) return@onPreviewKeyEvent false
    if (event.type == KeyEventType.KeyDown && event.nativeKeyEvent.repeatCount == 0) requestClose()
    true
}

/**
 * Sizes the child to [bounds] (window pixels, read while measuring) and puts it at that place. Both are absolute,
 * like the measured bounds: a right-to-left layout moves the slot, not the field away from it.
 */
private fun Modifier.fixedAt(bounds: () -> Rect, origin: () -> Offset): Modifier = layout { measurable, constraints ->
    val place = bounds().translate(-origin().x, -origin().y)
    val w = place.width.roundToInt().coerceIn(0, constraints.maxWidth)
    val h = place.height.roundToInt().coerceIn(0, constraints.maxHeight)
    val placeable = measurable.measure(Constraints.fixed(w, h))
    layout(constraints.maxWidth, constraints.maxHeight) {
        placeable.place(place.left.roundToInt(), place.top.roundToInt())
    }
}

/** Test tag of the collapsed trigger of [WeaveSearchBar]. */
internal const val SEARCH_TRIGGER_TAG = "weave-search-trigger"

/** Test tag of the field inside the expanded layer of [WeaveSearchBar]. */
internal const val SEARCH_FIELD_TAG = "weave-search-field"

/** Test tag of the root of the expanded layer of [WeaveSearchBar]. */
internal const val SEARCH_LAYER_TAG = "weave-search-layer"

/** Test tag of the scrolling suggestions or results of [WeaveSearchBar]. */
internal const val SEARCH_CONTENT_TAG = "weave-search-content"

/** Test tag of the place the expanded field lands on in a Compact window. */
internal const val SEARCH_SLOT_TAG = "weave-search-slot"

/** Test tag of the popover panel of [WeaveSearchBar] on a Medium or wider window. */
internal const val SEARCH_PANEL_TAG = "weave-search-panel"

@Preview
@Composable
private fun WeaveSearchBarPreview() {
    WeavePreview {
        WeaveSearchBar("", {}, expanded = false, onExpandedChange = {}, onSearch = {}) {}
    }
}
