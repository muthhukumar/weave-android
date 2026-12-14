package com.muthukumar.weave.components

import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusProperties
import androidx.compose.ui.focus.FocusPropertiesModifierNode
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.MultiContentMeasurePolicy
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.RootForTest
import androidx.compose.ui.node.SemanticsModifierNode
import androidx.compose.ui.node.invalidateSemantics
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveChanged
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveElevation
import com.muthukumar.weave.WeaveIconAction
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveScrollBehavior
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.animateWeaveColor
import com.muthukumar.weave.weaveHeading
import com.muthukumar.weave.weaveHidden
import com.muthukumar.weave.weaveLiveRegion
import com.muthukumar.weave.rememberWhileOpen
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Everything a [WeaveTopBar] shows instead of its title while a list is in selection mode: how many items are
 * selected, how to leave the mode, and what can be done with them.
 *
 * @param count how many items are selected; it rolls as it changes and is announced as "3 selected".
 * @param onClear leaves the selection: the close button, a Back press and Escape call it.
 * @param actions what the bar offers for the selection as icon buttons; more than three go behind a "More" menu.
 * @param onSelectAll adds every item of the list to the selection; null hides the "Select all" button.
 */
@Immutable
public data class WeaveTopBarSelection(
    val count: Int,
    val onClear: () -> Unit,
    val actions: List<WeaveIconAction> = emptyList(),
    val onSelectAll: (() -> Unit)? = null,
)

/**
 * The top of a screen: a round back button, the title (with an optional subtitle) and an action cluster.
 * With [largeTitle] the title is set large under the bar instead, for a screen's top level. An optional
 * [search] slot sits under it.
 *
 * With a [scrollBehavior] the large title collapses into the compact one as the content scrolls: it travels
 * up under the compact row and fades while the small title fades in, and the bar's ground changes once
 * content is under it. With a [selection] the bar swaps to the selection's count, actions and a close
 * button, and the large title closes with it.
 *
 * @param title the screen title.
 * @param modifier applied to the bar.
 * @param subtitle a line under the title.
 * @param onBack shows a back button.
 * @param largeTitle shows the title large under the bar; with a [scrollBehavior] it collapses on scroll.
 * @param actions icon buttons at the end.
 * @param search a slot under the title, usually a [WeaveSearchField]; it closes with a collapsing title
 *   unless it is focused or has text.
 * @param leading a slot before the title and subtitle, centred on both: a progress ring, an avatar.
 * @param titleLeading a slot on the title's own line, right before its text: a project's colour dot, a small icon.
 * @param scrollBehavior the scroll state of the content below, for the collapsing title and the scrolled-under
 *   ground; null keeps the bar still.
 * @param selection the selection mode to show; null shows the title as usual.
 */
@WeaveComponent(
    WeaveCategory.Navigation,
    since = "0.1.0",
    keywords = ["top bar", "app bar", "header", "title", "back", "actions", "collapse", "selection"],
)
@WeaveChanged("0.2.0", "Adds a collapsing large title, the scrolled-under ground and a selection mode.")
@Composable
public fun WeaveTopBar(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    onBack: (() -> Unit)? = null,
    largeTitle: Boolean = false,
    actions: @Composable RowScope.() -> Unit = {},
    search: (@Composable () -> Unit)? = null,
    leading: (@Composable () -> Unit)? = null,
    titleLeading: (@Composable () -> Unit)? = null,
    scrollBehavior: WeaveScrollBehavior? = null,
    selection: WeaveTopBarSelection? = null,
) {
    // The selection stays composed while it fades out, so leaving it animates instead of cutting.
    val keptSelection = rememberWhileOpen(selection != null, selection)
    if (scrollBehavior == null && keptSelection == null) {
        StaticTopBar(title, modifier, subtitle, onBack, largeTitle, actions, search, leading, titleLeading)
        return
    }
    if (scrollBehavior == null) {
        SelectionTopBar(
            title, modifier, subtitle, onBack, largeTitle, actions, search, leading, titleLeading,
            selection = selection,
            keptSelection = keptSelection ?: return,
        )
        return
    }
    CollapsingTopBar(
        title, modifier, subtitle, onBack, largeTitle, actions, search, leading, titleLeading,
        scrollBehavior = scrollBehavior,
        selection = selection,
        keptSelection = keptSelection,
    )
}

/**
 * The bar as it has always been, for a caller that asks for neither a collapsing title nor a selection:
 * exactly the same composition, so every existing screen keeps its pixels.
 */
@Composable
private fun StaticTopBar(
    title: String,
    modifier: Modifier,
    subtitle: String?,
    onBack: (() -> Unit)?,
    largeTitle: Boolean,
    actions: @Composable RowScope.() -> Unit,
    search: (@Composable () -> Unit)?,
    leading: (@Composable () -> Unit)?,
    titleLeading: (@Composable () -> Unit)?,
) {
    WeaveSurface(modifier.fillMaxWidth(), ground = Weave.colors.background, propagateMinConstraints = true) {
    Column(Modifier.statusBarsPadding()) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = Weave.size.touchMin + Weave.space.space2).padding(horizontal = Weave.space.space2),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            WeaveVisible(onBack) { WeaveIconButton(Weave.icons.back, "Back", it) }
            WeaveVisible(leading.takeIf { !largeTitle }, Modifier.padding(start = Weave.space.space2)) { it() }
            Column(Modifier.weight(1f).padding(horizontal = Weave.space.space2)) {
                WeaveVisible(title.takeIf { !largeTitle }) { text ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        WeaveVisible(titleLeading, Modifier.padding(end = Weave.space.space2)) { it() }
                        WeaveText(text, Modifier.semantics { heading() }, style = Weave.type.titleSmall, maxLines = 1)
                    }
                }
                WeaveVisible(subtitle.takeIf { !largeTitle }) {
                    WeaveText(it, style = Weave.type.caption, color = Weave.colors.textSecondary, maxLines = 1)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, content = actions)
        }
        WeaveVisible(title.takeIf { largeTitle }) { text ->
            Row(
                Modifier.fillMaxWidth().padding(start = Weave.space.space4, end = Weave.space.space4, bottom = Weave.space.space2),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                WeaveVisible(leading, Modifier.padding(end = Weave.space.space3)) { it() }
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        WeaveVisible(titleLeading, Modifier.padding(end = Weave.space.space2)) { it() }
                        WeaveText(text, Modifier.semantics { heading() }, style = Weave.type.headline, maxLines = 2)
                    }
                    WeaveVisible(subtitle) { sub -> WeaveText(sub, style = Weave.type.callout, color = Weave.colors.textSecondary, maxLines = 1) }
                }
            }
        }
        WeaveVisible(search, Modifier.padding(horizontal = Weave.space.screenGutter, vertical = Weave.space.space2)) { it() }
    }
    }
}

/**
 * The bar with a selection and no scroll behaviour: the compact row swaps for the selection, and a large title
 * closes while it is on and opens again after it.
 */
@Composable
private fun SelectionTopBar(
    title: String,
    modifier: Modifier,
    subtitle: String?,
    onBack: (() -> Unit)?,
    largeTitle: Boolean,
    actions: @Composable RowScope.() -> Unit,
    search: (@Composable () -> Unit)?,
    leading: (@Composable () -> Unit)?,
    titleLeading: (@Composable () -> Unit)?,
    selection: WeaveTopBarSelection?,
    keptSelection: WeaveTopBarSelection,
) {
    val c = Weave.colors
    val selecting = selection != null
    val latestClear by rememberUpdatedState(selection?.onClear)
    SelectionBackHandler(selecting) { latestClear?.invoke() }
    WeaveSurface(
        modifier.fillMaxWidth().then(Modifier.escapeClearsSelection(selecting) { latestClear?.invoke() }),
        ground = if (selecting) c.accentSubtle else c.background,
        contentColor = if (selecting) c.accentText else Weave.contentColor,
        propagateMinConstraints = true,
    ) {
        Column(Modifier.statusBarsPadding()) {
            ModeSwap(selecting, keptSelection, active = selecting, onClear = { latestClear?.invoke() }) {
                CompactRow(
                    title, subtitle, onBack, actions,
                    leading = leading.takeIf { !largeTitle },
                    titleLeading = titleLeading,
                    compactTitle = !largeTitle,
                    showSubtitle = !largeTitle,
                )
            }
            WeaveVisible(title.takeIf { largeTitle && !selecting }) { text ->
                LargeTitleRow(text, subtitle, leading, titleLeading)
            }
            WeaveVisible(search.takeIf { !selecting }, Modifier.padding(horizontal = Weave.space.screenGutter, vertical = Weave.space.space2)) { it() }
        }
    }
}

/**
 * The bar with a scroll behaviour: a large title that collapses under the compact row, a search row that collapses
 * with it, a scrolled-under ground and, when there is one, the selection.
 */
@Composable
private fun CollapsingTopBar(
    title: String,
    modifier: Modifier,
    subtitle: String?,
    onBack: (() -> Unit)?,
    largeTitle: Boolean,
    actions: @Composable RowScope.() -> Unit,
    search: (@Composable () -> Unit)?,
    leading: (@Composable () -> Unit)?,
    titleLeading: (@Composable () -> Unit)?,
    scrollBehavior: WeaveScrollBehavior,
    selection: WeaveTopBarSelection?,
    keptSelection: WeaveTopBarSelection?,
) {
    val c = Weave.colors
    val motion = Weave.motion
    val selecting = selection != null
    val latestClear by rememberUpdatedState(selection?.onClear)
    SelectionBackHandler(selecting) { latestClear?.invoke() }

    // How much the selection has closed the large part: a state of its own, animated, so leaving reopens it.
    val close = remember { Animatable(0f) }
    LaunchedEffect(selecting) { close.animateTo(if (selecting) 1f else 0f, motion.gentle()) }

    // The search stays open while someone is using it: focused, or with text in it.
    val view = LocalView.current
    val searchInUse = remember(view) { SearchInUse(view) }
    val pin = remember { Animatable(0f) }
    LaunchedEffect(pin) {
        snapshotFlow { searchInUse.focused || searchInUse.hasText }.distinctUntilChanged().collect { inUse ->
            pin.animateTo(if (inUse) 1f else 0f, motion.gentle())
        }
    }

    val under = scrollBehavior.scrolledUnder
    val borders = Weave.style.elevation == WeaveElevation.Borders
    val hairline = Weave.stroke.hairline
    val edge = animateWeaveColor(if (under) c.border else c.border.copy(alpha = 0f))
    val hairlineModifier = if (!borders) {
        Modifier
    } else {
        Modifier.drawWithContent {
            drawContent()
            val width = hairline.toPx()
            val y = size.height - width / 2f
            drawLine(edge.value, Offset(0f, y), Offset(size.width, y), strokeWidth = width)
        }
    }

    WeaveSurface(
        modifier.fillMaxWidth().then(hairlineModifier).then(Modifier.escapeClearsSelection(selecting) { latestClear?.invoke() }),
        ground = when {
            selecting -> c.accentSubtle
            under -> c.surface
            else -> c.background
        },
        contentColor = if (selecting) c.accentText else Weave.contentColor,
        propagateMinConstraints = true,
    ) {
        Column(Modifier.statusBarsPadding()) {
            ModeSwap(selecting, keptSelection ?: WeaveTopBarSelection(0, {}), active = selecting, onClear = { latestClear?.invoke() }) {
                CompactRow(
                    title, subtitle, onBack, actions,
                    leading = leading,
                    titleLeading = titleLeading,
                    compactTitle = true,
                    showSubtitle = !largeTitle,
                    titleAlpha = if (largeTitle) ({ compactTitleAlpha(scrollBehavior.collapsedFraction) }) else null,
                )
            }
            if (largeTitle) {
                CollapsingSection(
                    fraction = { maxOf(scrollBehavior.collapsedFraction, close.value) },
                    pin = { pin.value },
                    onDistance = { scrollBehavior.collapseDistance = it },
                    searchInUse = searchInUse.takeIf { search != null },
                    title = {
                        LargeTitleRow(
                            title, subtitle,
                            leading = null,
                            titleLeading = null,
                            decorativeTitle = true,
                            alpha = { 1f - maxOf(scrollBehavior.collapsedFraction, close.value) },
                        )
                    },
                    search = search?.let { slot ->
                        {
                            Box(
                                Modifier
                                    .padding(horizontal = Weave.space.screenGutter, vertical = Weave.space.space2)
                                    .onFocusChanged { searchInUse.focused = it.hasFocus }
                                    .testTag(SEARCH_TAG),
                            ) { slot() }
                        }
                    },
                )
            } else {
                WeaveVisible(search, Modifier.padding(horizontal = Weave.space.screenGutter, vertical = Weave.space.space2)) { it() }
            }
        }
    }
}

/**
 * The compact row: back, a leading slot, the title (and subtitle) and the actions. The title can fade with a
 * collapsing bar; [titleAlpha] is read while drawing so the scroll never recomposes it.
 */
@Composable
private fun CompactRow(
    title: String,
    subtitle: String?,
    onBack: (() -> Unit)?,
    actions: @Composable RowScope.() -> Unit,
    leading: (@Composable () -> Unit)?,
    titleLeading: (@Composable () -> Unit)?,
    compactTitle: Boolean,
    showSubtitle: Boolean,
    titleAlpha: (() -> Float)? = null,
) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = Weave.size.touchMin + Weave.space.space2).padding(horizontal = Weave.space.space2),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        WeaveVisible(onBack) { WeaveIconButton(Weave.icons.back, "Back", it) }
        WeaveVisible(leading, Modifier.padding(start = Weave.space.space2)) { it() }
        Column(Modifier.weight(1f).padding(horizontal = Weave.space.space2)) {
            WeaveVisible(title.takeIf { compactTitle }) { text ->
                Row(
                    Modifier.then(
                        if (titleAlpha == null) {
                            Modifier
                        } else {
                            Modifier.graphicsLayer { alpha = titleAlpha().coerceIn(0f, 1f) }
                        },
                    ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    WeaveVisible(titleLeading, Modifier.padding(end = Weave.space.space2)) { it() }
                    WeaveText(text, Modifier.semantics { heading() }, style = Weave.type.titleSmall, maxLines = 1)
                }
            }
            WeaveVisible(subtitle.takeIf { showSubtitle }) {
                WeaveText(it, style = Weave.type.caption, color = Weave.colors.textSecondary, maxLines = 1)
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, content = actions)
    }
}

/**
 * The large title block: a leading slot, the title (a heading, or decorative when the compact row carries the one
 * accessible title) and a subtitle. [alpha] is read while drawing.
 */
@Composable
private fun LargeTitleRow(
    title: String,
    subtitle: String?,
    leading: (@Composable () -> Unit)?,
    titleLeading: (@Composable () -> Unit)?,
    decorativeTitle: Boolean = false,
    alpha: (() -> Float)? = null,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(start = Weave.space.space4, end = Weave.space.space4, bottom = Weave.space.space2)
            .then(if (alpha == null) Modifier else Modifier.graphicsLayer { this.alpha = alpha().coerceIn(0f, 1f) }),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        WeaveVisible(leading, Modifier.padding(end = Weave.space.space3)) { it() }
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                WeaveVisible(titleLeading, Modifier.padding(end = Weave.space.space2)) { it() }
                val titleModifier = if (decorativeTitle) Modifier.clearAndSetSemantics {} else Modifier.semantics { heading() }
                WeaveText(title, titleModifier, style = Weave.type.headline, maxLines = 2)
            }
            WeaveVisible(subtitle) { sub -> WeaveText(sub, style = Weave.type.callout, color = Weave.colors.textSecondary, maxLines = 1) }
        }
    }
}

/**
 * Swaps the compact row for the selection row (and back) with a fade-through: one is always readable, never both
 * and never neither. The content that is not the target is hidden from a screen reader at once, so only one mode
 * is ever announced while they cross-fade.
 */
@Composable
private fun ModeSwap(
    selecting: Boolean,
    selection: WeaveTopBarSelection,
    active: Boolean,
    onClear: () -> Unit,
    compact: @Composable () -> Unit,
) {
    val motion = Weave.motion
    AnimatedContent(
        targetState = selecting,
        transitionSpec = { motion.fadeThrough() },
        contentAlignment = Alignment.CenterStart,
        label = "weave-top-bar-mode",
    ) { inSelection ->
        if (inSelection) {
            SelectionRow(selection, active = active, onClear = onClear, modifier = Modifier.weaveHidden(inSelection != selecting))
        } else {
            Box(Modifier.weaveHidden(inSelection != selecting)) { compact() }
        }
    }
}

/**
 * The selection row: close at the start, the rolling count, "Select all" and the actions. Its height never depends
 * on the count, and more than three actions go behind a "More" menu so the count keeps its line.
 */
@Composable
private fun SelectionRow(
    selection: WeaveTopBarSelection,
    active: Boolean,
    onClear: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val c = Weave.colors
    Row(
        modifier.fillMaxWidth().heightIn(min = Weave.size.touchMin + Weave.space.space2).padding(horizontal = Weave.space.space2),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        WeaveIconButton(
            Weave.icons.close,
            "Clear selection",
            onClick = { if (active) onClear() },
            modifier = Modifier.testTag(TOP_BAR_CLOSE_TAG),
            tint = c.accentText,
        )
        Row(
            Modifier
                .weight(1f)
                .padding(horizontal = Weave.space.space2)
                .weaveHeading()
                .semantics { contentDescription = selectionLabel(selection.count) }
                .weaveLiveRegion(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // The digits are a picture of the count; the sentence above is what is read, once.
            WeaveRollingNumber(
                selection.count.toString(),
                Modifier.clearAndSetSemantics {},
                style = Weave.type.titleSmall,
                color = c.accentText,
            )
            WeaveText(
                " selected",
                Modifier.clearAndSetSemantics {},
                style = Weave.type.titleSmall,
                color = c.accentText,
                maxLines = 1,
            )
        }
        selection.onSelectAll?.let { selectAll ->
            WeaveButton("Select all", selectAll, kind = WeaveButtonKind.Text, enabled = active)
        }
        val inline = if (selection.actions.size > MAX_INLINE_ACTIONS) selection.actions.take(INLINE_WITH_OVERFLOW) else selection.actions
        inline.forEach { action ->
            WeaveIconButton(
                action.icon,
                action.contentDescription,
                action.onClick,
                enabled = active && action.enabled,
                tint = c.accentText,
            )
        }
        if (selection.actions.size > MAX_INLINE_ACTIONS) {
            var open by remember { mutableStateOf(false) }
            Box {
                WeaveIconButton(Weave.icons.more, "More actions", { open = true }, enabled = active, tint = c.accentText)
                WeaveMenu(open, { open = false }) {
                    selection.actions.drop(INLINE_WITH_OVERFLOW).forEach { action ->
                        WeaveMenuItem(
                            action.contentDescription,
                            onClick = {
                                open = false
                                if (active && action.enabled) action.onClick()
                            },
                            icon = action.icon,
                        )
                    }
                }
            }
        }
    }
}

/**
 * Back while a selection is shown, registered a frame after composition so it sits after the screen's own
 * handler: the selection bar wins, and the screen's handler does not also run.
 */
@Composable
private fun SelectionBackHandler(selecting: Boolean, onClear: () -> Unit) {
    val dispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher ?: return
    val latest by rememberUpdatedState(onClear)
    if (!selecting) return
    val scope = rememberCoroutineScope()
    DisposableEffect(dispatcher) {
        val callback = object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                latest.invoke()
            }
        }
        var added = false
        val job = scope.launch {
            withFrameNanos { }
            dispatcher.addCallback(callback)
            added = true
        }
        onDispose {
            job.cancel()
            if (added) callback.remove()
        }
    }
}

/** Escape leaves a selection, when the focused node is inside the bar and the platform delivers the key. */
private fun Modifier.escapeClearsSelection(selecting: Boolean, onClear: () -> Unit): Modifier =
    if (!selecting) {
        this
    } else {
        onPreviewKeyEvent { event ->
            if (event.type == KeyEventType.KeyDown && event.key == Key.Escape) {
                onClear()
                true
            } else {
                false
            }
        }
    }

/** What a collapsed title shows: the compact title fades in only after 60% of the travel. */
private fun compactTitleAlpha(fraction: Float): Float = ((fraction - COMPACT_TITLE_FROM) / (1f - COMPACT_TITLE_FROM)).coerceIn(0f, 1f)

/** The sentence a selection is announced as: one live region, never one per digit. */
private fun selectionLabel(count: Int): String = "$count selected"

/**
 * The part of the bar that goes away as the title collapses, laid out so that what it takes from the screen is
 * exactly what the scroll consumed: the height is `distance - taken`, with the distance the height of everything
 * that really goes away (the search stays when it is pinned open). The content is clipped and travels up with
 * the finger; nothing is placed once it is fully collapsed, so it can be neither tapped nor focused.
 */
@Composable
private fun CollapsingSection(
    fraction: () -> Float,
    pin: () -> Float,
    onDistance: (Float) -> Unit,
    searchInUse: SearchInUse?,
    title: @Composable () -> Unit,
    search: (@Composable () -> Unit)?,
) {
    // The same word to both parts: when the whole section is collapsed they leave the a11y tree together.
    val gate = remember { CollapseGate() }
    Layout(
        contents = listOf(
            { Box(Modifier.collapseGate(gate)) { title() } },
            { Box(Modifier.collapseGate(gate)) { search?.invoke() } },
        ),
        modifier = Modifier.fillMaxWidth().clipToBounds(),
        measurePolicy = MultiContentMeasurePolicy { measurables, constraints ->
            val titlePlaceable = measurables[0].first().measure(constraints.copy(minHeight = 0))
            // An empty slot composes no node at all: no measurables is no search row.
            val searchPlaceable = measurables[1].firstOrNull()?.measure(constraints.copy(minHeight = 0))
            val f = fraction().coerceIn(0f, 1f)
            // Read the search's semantics in layout, where the fraction already changes every frame: never in composition.
            if (f > 0f) searchInUse?.refresh()
            val p = pin().coerceIn(0f, 1f)
            val titleFull = titlePlaceable.height
            val searchFull = searchPlaceable?.height ?: 0
            val distance = titleFull + searchFull * (1f - p)
            onDistance(distance)
            val titleShown = (titleFull * (1f - f)).roundToInt().coerceIn(0, titleFull)
            val searchShown = (searchFull * (1f - f * (1f - p))).roundToInt().coerceIn(0, searchFull)
            // Fully collapsed: out of the a11y tree (and so out of TalkBack) without a recomposition.
            gate.set(titleShown + searchShown == 0)
            layout(titlePlaceable.width, titleShown + searchShown) {
                if (titleShown > 0) titlePlaceable.placeRelative(0, -(titleFull - titleShown))
                if (searchShown > 0) searchPlaceable?.placeRelative(0, titleShown)
            }
        },
    )
}

/**
 * Whether the search slot is in use. Focus comes from Compose's focus events; text is read from the semantics
 * tree during layout (the bar re-lays out on every scroll pixel, so it is fresh exactly when it matters), and
 * both are snapshot state so the pin follows them without recomposing the bar.
 */
@Stable
private class SearchInUse(private val view: android.view.View) {
    var focused by mutableStateOf(false)
    var hasText by mutableStateOf(false)

    fun refresh() {
        val root = (view as? RootForTest)?.semanticsOwner?.rootSemanticsNode ?: return
        hasText = root.subtreeHasText(SEARCH_TAG)
    }

    private fun SemanticsNode.subtreeHasText(tag: String): Boolean {
        if (config.getOrNull(SemanticsProperties.TestTag) == tag) return holdsText()
        return children.any { it.subtreeHasText(tag) }
    }

    private fun SemanticsNode.holdsText(): Boolean {
        if (config.getOrNull(SemanticsProperties.EditableText)?.text?.isNotEmpty() == true) return true
        return children.any { it.holdsText() }
    }
}

/**
 * One word shared by a layout and the semantics of what it holds: the layout says "collapsed", and the semantics
 * nodes under it hide themselves from accessibility. A plain field, not state, so saying it never recomposes.
 */
private class CollapseGate {
    private var node: CollapseGateNode? = null

    fun set(collapsed: Boolean) {
        node?.set(collapsed)
    }

    fun attach(node: CollapseGateNode) {
        this.node = node
    }

    fun detach(node: CollapseGateNode) {
        if (this.node === node) this.node = null
    }
}

private fun Modifier.collapseGate(gate: CollapseGate): Modifier = then(CollapseGateElement(gate))

private data class CollapseGateElement(val gate: CollapseGate) : ModifierNodeElement<CollapseGateNode>() {
    override fun create(): CollapseGateNode = CollapseGateNode(gate)
    override fun update(node: CollapseGateNode) {
        node.gate = gate
    }
}

/**
 * Hides its subtree from accessibility, and takes it out of the focus path, while collapsed. It is told so by the
 * layout that measured it, and the change only invalidates semantics, never composition.
 */
private class CollapseGateNode(var gate: CollapseGate) : Modifier.Node(), SemanticsModifierNode, FocusPropertiesModifierNode {
    private var collapsed = false

    override fun onAttach() = gate.attach(this)
    override fun onDetach() = gate.detach(this)

    override fun SemanticsPropertyReceiver.applySemantics() {
        if (collapsed) hideFromAccessibility()
    }

    override fun applyFocusProperties(focusProperties: FocusProperties) {
        if (collapsed) focusProperties.canFocus = false
    }

    fun set(value: Boolean) {
        if (value == collapsed) return
        collapsed = value
        invalidateSemantics()
    }
}

/** Above this many actions the rest go behind "More", so the count keeps its line. */
private const val MAX_INLINE_ACTIONS = 3

/** How many actions stay in the row when there is a "More" menu. */
private const val INLINE_WITH_OVERFLOW = 2

/** The fraction of the collapse at which the compact title starts to fade in. */
private const val COMPACT_TITLE_FROM = 0.6f

/** Names the search subtree for the layout's semantics read. */
private const val SEARCH_TAG = "weave-top-bar-search"

/** The close button of the selection row, for a keyboard-focus snapshot. */
internal const val TOP_BAR_CLOSE_TAG = "weave-top-bar-close"

@Preview
@Composable
private fun WeaveTopBarPreview() {
    WeavePreview { WeaveTopBar("Inbox", subtitle = "12 tasks", onBack = {}) }
}

@Preview
@Composable
private fun WeaveTopBarSelectionPreview() {
    WeavePreview {
        WeaveTopBar(
            "Inbox",
            selection = WeaveTopBarSelection(
                count = 3,
                onClear = {},
                actions = listOf(WeaveIconAction(Weave.icons.archive, "Archive", {})),
                onSelectAll = {},
            ),
        )
    }
}

@Preview
@Composable
private fun WeaveTopBarCollapsingPreview() {
    WeavePreview {
        val behavior = com.muthukumar.weave.rememberWeaveScrollBehavior()
        WeaveTopBar("Inbox", subtitle = "12 tasks", largeTitle = true, scrollBehavior = behavior, onBack = {})
    }
}
