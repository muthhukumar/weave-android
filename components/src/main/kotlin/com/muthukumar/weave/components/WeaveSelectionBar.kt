package com.muthukumar.weave.components

import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.ParentDataModifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveIconAction
import com.muthukumar.weave.WeaveIndication
import com.muthukumar.weave.WeaveLift
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSelectionState
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.components.internal.keepTaps
import com.muthukumar.weave.weaveHeading
import com.muthukumar.weave.weaveLiveRegion
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * The floating bottom bar shown while items are selected: a container-shaped bar inset from the screen gutters, a close
 * button that leaves selection mode, the rolling count
 * ("3 selected") read politely as one sentence, an optional "Select all", and up to four labelled actions (icon
 * over caption). Use it in place of [WeaveNavBar] while [WeaveSelectionState] is active; the caller decides
 * when it shows, and Back, or Escape while focus is inside the bar, calls [onClear] once while something is
 * selected.
 *
 * The count is always whole, never cut or covered: actions give way first, from the end into "More", with
 * "Select all" moving there before them. Every visible action cell has the same width and at least a 48 × 48 dp
 * target; a label that cannot fit on one line moves its action to "More" instead of being ellipsized. The "More"
 * menu keeps the order (dropped actions, then [overflow]) and leaves a disabled action visible and disabled, inline
 * or behind "More". On a wide screen the bar fills the width; on a narrow one at 200 % text only "More" may remain
 * beside the close button and the whole count.
 *
 * With `count = 0` the bar is leaving: it keeps showing the last positive count while the caller removes it, so
 * "0 selected" never flashes and nothing turns grey; every control ignores taps and Back, and Escape does nothing. If it was never given a
 * positive count it shows nothing and takes no room (the caller's [modifier] is still applied to the empty box).
 * Two quick taps on the same close, action or "Select all" act once; a caller that answers after a moment or not at
 * all leaves the bar usable again after the double-tap window. While the bar leaves, taps, Back, and Escape
 * while focus was inside it do nothing.
 *
 * @param count how many items are selected; 0 means the selection has been cleared and the bar is on its way out.
 * @param onClear leaves selection mode: the close button, system Back and Escape call it once.
 * @param actions the bulk actions as labelled icon cells, in order; at most four show inline and the rest move to
 *   the "More" menu.
 * @param modifier applied to the floating bar's outer wrapper.
 * @param onSelectAll adds every item to the selection, as an inline "Select all" button or in the "More" menu;
 *   null leaves it out.
 * @param overflow extra actions that always live in the "More" menu, after the actions that did not fit.
 */
@WeaveComponent(
    WeaveCategory.Navigation,
    since = "0.2.0",
    keywords = ["selection bar", "selection mode", "bulk actions", "select all", "multi-select", "action bar"],
)
@Composable
public fun WeaveSelectionBar(
    count: Int,
    onClear: () -> Unit,
    actions: List<WeaveIconAction>,
    modifier: Modifier = Modifier,
    onSelectAll: (() -> Unit)? = null,
    overflow: List<WeaveIconAction> = emptyList(),
) {
    val last = remember { SelectionLastCount() }
    if (count > 0) last.value = count
    val shown = last.value
    if (shown <= 0) {
        Box(modifier) {}
        return
    }
    val active = count > 0
    val motion = Weave.motion
    val colors = Weave.colors
    val space = Weave.space
    val density = LocalDensity.current
    val measurer = rememberTextMeasurer()
    val countStyle = Weave.type.titleSmall
    val labelStyle = Weave.type.caption
    val selectAllStyle = Weave.type.label
    val touchMinPx = with(density) { Weave.size.touchMin.roundToPx() }
    val countPadPx = with(density) { space.space1.roundToPx() }
    val hPadPx = with(density) { space.space1.roundToPx() }
    val selectAllPadPx = with(density) { (space.space5 * 2).roundToPx() }
    val reservedCountText = selectionBarLabel(maxOf(shown, WIDEST_USUAL_COUNT))
    val countBlockPx = maxOf(
        measurer.measure(reservedCountText, countStyle).size.width,
        measurer.measure(selectionBarLabel(shown), countStyle).size.width,
    ) + countPadPx * 2
    val labelWidthsPx = actions.map { measurer.measure(it.contentDescription, labelStyle).size.width }
    val selectAllWidthPx = if (onSelectAll != null) {
        maxOf(touchMinPx, measurer.measure(SELECT_ALL, selectAllStyle).size.width + selectAllPadPx)
    } else {
        0
    }
    val overflowPresent = overflow.isNotEmpty()
    val windowWidthPx = with(density) { Weave.window.widthDp.roundToPx() }
    val estimateWidth = (windowWidthPx - with(density) { space.screenGutter.roundToPx() } * 2 - with(density) { space.space2.roundToPx() } * 2).coerceAtLeast(0)
    val initialFit = selectionFit(
        widthPx = estimateWidth,
        closePx = touchMinPx,
        countPx = countBlockPx,
        touchMinPx = touchMinPx,
        hPadPx = hPadPx,
        hasSelectAll = onSelectAll != null,
        selectAllPx = selectAllWidthPx,
        actionLabelWidthsPx = labelWidthsPx,
        overflow = overflowPresent,
    )
    val fitState = remember(actions.size, actions.map { it.contentDescription }, onSelectAll != null, overflow.size, countBlockPx, labelWidthsPx) {
        mutableStateOf(initialFit)
    }
    val fit = fitState.value
    val needsMore = actions.size > fit.inline || overflowPresent || (onSelectAll != null && !fit.selectAllInline)
    val selectAllInline = onSelectAll != null && fit.selectAllInline

    val clearOnce = rememberSelectionActOnce()
    val selectAllOnce = rememberSelectionActOnce()
    val requestClear = { if (active) clearOnce.run(onClear) }
    val requestAll = { if (active) onSelectAll?.let { selectAllOnce.run(it) } }
    SelectionBackHandler(active) { requestClear() }
    var menuOpen by remember { mutableStateOf(false) }
    LaunchedEffect(active) { if (!active) menuOpen = false }
    val enterRise = remember { Animatable(if (motion.reduced) 1f else 0f) }
    val enterFade = remember { Animatable(0f) }
    LaunchedEffect(motion.reduced) {
        if (motion.reduced) {
            enterRise.snapTo(1f)
            enterFade.animateTo(1f, motion.enter<Float>())
        } else {
            coroutineScope {
                launch { enterRise.animateTo(1f, motion.gentle<Float>()) }
                enterFade.animateTo(1f, motion.color<Float>())
            }
        }
    }

    Box(
        modifier
            .fillMaxWidth()
            .keepTaps()
            .then(if (active) Modifier.escapeClearsSelection { requestClear() } else Modifier)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
            .padding(start = space.screenGutter, end = space.screenGutter, bottom = space.screenGutter)
            .graphicsLayer {
                translationY = (1f - enterRise.value.coerceIn(0f, 1f)) * size.height
                alpha = enterFade.value.coerceIn(0f, 1f)
            },
    ) {
        WeaveSurface(
            modifier = Modifier.fillMaxWidth().testTag(SELECTION_BAR_SURFACE_TAG),
            shape = Weave.shapes.container,
            ground = colors.surfaceOverlay,
            contentColor = colors.text,
            lift = WeaveLift.Overlay,
        ) {
            Layout(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = space.space2, vertical = space.space2),
                content = {
                    WeaveIconButton(
                        Weave.icons.close,
                        CLEAR_SELECTION,
                        onClick = requestClear,
                        modifier = Modifier.testTag(SELECTION_BAR_CLOSE_TAG).selectionPart(SelectionPart.Close),
                        tint = colors.text,
                    )
                    CountLabel(
                        count = shown,
                        modifier = Modifier.selectionPart(SelectionPart.Count).testTag(SELECTION_BAR_COUNT_TAG),
                    )
                    onSelectAll?.let { selectAll ->
                        if (selectAllInline) {
                            WeaveButton(
                                SELECT_ALL,
                                onClick = { if (active) selectAllOnce.run(selectAll) },
                                modifier = Modifier.selectionPart(SelectionPart.SelectAll),
                                kind = WeaveButtonKind.Text,
                            )
                        }
                    }
                    actions.take(fit.inline).forEachIndexed { index, action ->
                        key(index) {
                            SelectionActionCell(
                                action = action,
                                active = active,
                                modifier = Modifier.selectionPart(SelectionPart.Action(index)),
                            )
                        }
                    }
                    if (needsMore) {
                        SelectionMore(
                            active = active,
                            open = menuOpen && active,
                            onOpen = { if (active) menuOpen = true },
                            onDismiss = { menuOpen = false },
                            onSelectAll = requestAll,
                            showSelectAll = onSelectAll != null && !fit.selectAllInline,
                            dropped = actions.drop(fit.inline),
                            overflow = overflow,
                            modifier = Modifier.selectionPart(SelectionPart.More),
                        )
                    }
                },
                measurePolicy = SelectionBarMeasurePolicy(
                    countBlockPx = countBlockPx,
                    touchMinPx = touchMinPx,
                    hPadPx = hPadPx,
                    selectAllWidthPx = selectAllWidthPx,
                    labelWidthsPx = labelWidthsPx,
                    hasSelectAll = onSelectAll != null,
                    overflow = overflowPresent,
                    onFit = { next -> if (fitState.value != next) fitState.value = next },
                ),
            )
        }
    }
}

/** The visible floating pill's tag, for measured-width tests. */
internal const val SELECTION_BAR_SURFACE_TAG = "weave-selection-bar-surface"

/** The count shown while leaving: [value] keeps the last positive count so "0 selected" never appears. */
private class SelectionLastCount {
    var value: Int = 0
}

@Composable
private fun CountLabel(count: Int, modifier: Modifier) {
    val colors = Weave.colors
    val style = Weave.type.titleSmall
    Row(
        modifier
            .padding(horizontal = Weave.space.space1)
            .weaveHeading()
            .semantics { contentDescription = selectionBarLabel(count) }
            .weaveLiveRegion(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        WeaveRollingNumber(
            count.toString(),
            Modifier.clearAndSetSemantics {},
            style = style,
            color = colors.text,
        )
        WeaveText(
            " selected",
            Modifier.clearAndSetSemantics {},
            style = style,
            color = colors.text,
            maxLines = 1,
        )
    }
}

@Composable
private fun SelectionActionCell(action: WeaveIconAction, active: Boolean, modifier: Modifier) {
    val once = rememberSelectionActOnce()
    val enabled = action.enabled
    val colors = Weave.colors
    val ink = if (enabled) colors.text else colors.textDisabled
    WeaveSurface(
        action = WeaveAction.Click({ if (active) once.run(action.onClick) }),
        indication = WeaveIndication.TonalRipple,
        modifier = modifier,
        enabled = enabled,
        shape = Weave.shapes.control,
        ground = Color.Transparent,
        contentColor = ink,
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier.padding(horizontal = Weave.space.space1, vertical = Weave.space.space1),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Weave.space.space05),
        ) {
            WeaveIcon(action.icon, contentDescription = null, size = Weave.size.iconMd)
            WeaveText(action.contentDescription, style = Weave.type.caption, maxLines = 1)
        }
    }
}

@Composable
private fun SelectionMore(
    active: Boolean,
    open: Boolean,
    onOpen: () -> Unit,
    onDismiss: () -> Unit,
    onSelectAll: () -> Unit,
    showSelectAll: Boolean,
    dropped: List<WeaveIconAction>,
    overflow: List<WeaveIconAction>,
    modifier: Modifier,
) {
    val colors = Weave.colors
    Box(modifier) {
        WeaveIconButton(
            Weave.icons.more,
            MORE_ACTIONS,
            onClick = onOpen,
            tint = colors.text,
        )
        val iconInset = (Weave.size.touchMin - Weave.size.controlMd) / 2
        WeaveMenu(
            expanded = open,
            onDismiss = onDismiss,
            anchorInset = androidx.compose.foundation.layout.PaddingValues(iconInset),
            alignment = Alignment.End,
        ) {
            if (showSelectAll) {
                WeaveMenuItem(
                    SELECT_ALL,
                    onClick = {
                        onDismiss()
                        onSelectAll()
                    },
                )
            }
            (dropped + overflow).forEach { action ->
                WeaveMenuItem(
                    action.contentDescription,
                    onClick = {
                        onDismiss()
                        if (active && action.enabled) action.onClick()
                    },
                    icon = action.icon,
                    enabled = action.enabled,
                )
            }
        }
    }
}

private sealed interface SelectionPart {
    data object Close : SelectionPart
    data object Count : SelectionPart
    data object SelectAll : SelectionPart
    data class Action(val index: Int) : SelectionPart
    data object More : SelectionPart
}

private data class SelectionPartElement(val part: SelectionPart) : ParentDataModifier {
    override fun Density.modifyParentData(parentData: Any?): Any = part
}

private fun Modifier.selectionPart(part: SelectionPart): Modifier = then(SelectionPartElement(part))

private fun Measurable.selectionPart(): SelectionPart? = parentData as? SelectionPart

private fun IntrinsicMeasurable.selectionPart(): SelectionPart? = parentData as? SelectionPart

private data class SelectionFit(val inline: Int, val selectAllInline: Boolean)

private fun selectionFit(
    widthPx: Int,
    closePx: Int,
    countPx: Int,
    touchMinPx: Int,
    hPadPx: Int,
    hasSelectAll: Boolean,
    selectAllPx: Int,
    actionLabelWidthsPx: List<Int>,
    overflow: Boolean,
): SelectionFit {
    val room = widthPx.toLong() - closePx - countPx
    val totalActions = actionLabelWidthsPx.size
    val maxInline = minOf(totalActions, MAX_INLINE_ACTIONS)
    fun cellWidth(n: Int): Long {
        if (n <= 0) return 0L
        var widest = 0
        for (i in 0 until n) if (actionLabelWidthsPx[i] > widest) widest = actionLabelWidthsPx[i]
        return maxOf(touchMinPx.toLong(), widest.toLong() + hPadPx * 2L)
    }
    val morePx = touchMinPx.toLong()
    if (totalActions <= MAX_INLINE_ACTIONS) {
        val cell = cellWidth(totalActions)
        val needed = totalActions * cell +
            (if (hasSelectAll) selectAllPx.toLong() else 0L) +
            (if (overflow) morePx else 0L)
        if (needed <= room) return SelectionFit(totalActions, hasSelectAll)
    }
    // The count never gives way: "Select all" goes behind More first, then the actions from the end.
    for (n in maxInline downTo 0) {
        val needed = n * cellWidth(n) + morePx
        if (needed <= room) return SelectionFit(n, false)
    }
    return SelectionFit(0, false)
}

private class SelectionBarMeasurePolicy(
    private val countBlockPx: Int,
    private val touchMinPx: Int,
    private val hPadPx: Int,
    private val selectAllWidthPx: Int,
    private val labelWidthsPx: List<Int>,
    private val hasSelectAll: Boolean,
    private val overflow: Boolean,
    private val onFit: (SelectionFit) -> Unit,
) : MeasurePolicy {
    override fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult {
        val bounded = constraints.hasBoundedWidth
        val width = if (bounded) constraints.maxWidth else Constraints.Infinity
        val fit = selectionFit(
            widthPx = if (bounded) width else Int.MAX_VALUE / 4,
            closePx = touchMinPx,
            countPx = countBlockPx,
            touchMinPx = touchMinPx,
            hPadPx = hPadPx,
            hasSelectAll = hasSelectAll,
            selectAllPx = selectAllWidthPx,
            actionLabelWidthsPx = labelWidthsPx,
            overflow = overflow,
        )
        onFit(fit)
        val closeMeasurable = measurables.first { it.selectionPart() == SelectionPart.Close }
        val countMeasurable = measurables.first { it.selectionPart() == SelectionPart.Count }
        val selectAllMeasurable = measurables.firstOrNull { it.selectionPart() == SelectionPart.SelectAll }
        val moreMeasurable = measurables.firstOrNull { it.selectionPart() == SelectionPart.More }
        val actionMeasurables = measurables
            .mapNotNull { measurable -> (measurable.selectionPart() as? SelectionPart.Action)?.let { it.index to measurable } }
            .sortedBy { it.first }

        val close = closeMeasurable.measure(Constraints())
        val count = countMeasurable.measure(Constraints(minWidth = countBlockPx, maxWidth = countBlockPx))
        val selectAll = selectAllMeasurable?.measure(Constraints(minWidth = selectAllWidthPx, maxWidth = selectAllWidthPx))
        val cellWidth = cellWidthFor(fit.inline, labelWidthsPx, touchMinPx, hPadPx)
        val actions = actionMeasurables.map { (index, measurable) ->
            index to measurable.measure(
                Constraints(minWidth = cellWidth, maxWidth = cellWidth, minHeight = touchMinPx),
            )
        }
        val more = moreMeasurable?.measure(Constraints())
        val placedSelectAll = if (fit.selectAllInline) selectAll else null
        val placedMore = if (overflow || labelWidthsPx.size > fit.inline || (hasSelectAll && !fit.selectAllInline)) more else null
        val placeActions = actions.filter { (index, _) -> index < fit.inline }

        var rowHeight = maxOf(close.height, count.height)
        placedSelectAll?.let { rowHeight = maxOf(rowHeight, it.height) }
        placeActions.forEach { (_, placeable) -> rowHeight = maxOf(rowHeight, placeable.height) }
        placedMore?.let { rowHeight = maxOf(rowHeight, it.height) }

        val groupItems = buildList {
            placedSelectAll?.let { add(it.width) }
            placeActions.forEach { (_, placeable) -> add(placeable.width) }
            placedMore?.let { add(it.width) }
        }
        val groupWidth = groupItems.sum()
        val contentWidth = close.width + count.width + groupWidth
        val layoutWidth = if (bounded) constraints.maxWidth else contentWidth
        val layoutHeight = constraints.constrainHeight(rowHeight)
        return layout(constraints.constrainWidth(layoutWidth), layoutHeight) {
            close.placeRelative(0, (rowHeight - close.height) / 2)
            count.placeRelative(close.width, (rowHeight - count.height) / 2)
            var x = layoutWidth - groupWidth
            placedSelectAll?.let { placeable ->
                placeable.placeRelative(x, (rowHeight - placeable.height) / 2)
                x += placeable.width
            }
            placeActions.forEach { (_, placeable) ->
                placeable.placeRelative(x, (rowHeight - placeable.height) / 2)
                x += placeable.width
            }
            placedMore?.let { placeable ->
                placeable.placeRelative(x, (rowHeight - placeable.height) / 2)
            }
        }
    }

    override fun IntrinsicMeasureScope.minIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int =
        intrinsicHeight(measurables, width, min = true)

    override fun IntrinsicMeasureScope.maxIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int =
        intrinsicHeight(measurables, width, min = false)

    private fun IntrinsicMeasureScope.intrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int, min: Boolean): Int {
        val fit = selectionFit(
            widthPx = if (width == Constraints.Infinity) Int.MAX_VALUE / 4 else width,
            closePx = touchMinPx,
            countPx = countBlockPx,
            touchMinPx = touchMinPx,
            hPadPx = hPadPx,
            hasSelectAll = hasSelectAll,
            selectAllPx = selectAllWidthPx,
            actionLabelWidthsPx = labelWidthsPx,
            overflow = overflow,
        )
        fun heightOf(measurable: IntrinsicMeasurable, w: Int): Int =
            if (min) measurable.minIntrinsicHeight(w) else measurable.maxIntrinsicHeight(w)
        val closeMeasurable = measurables.firstOrNull { it.selectionPart() == SelectionPart.Close }
        val countMeasurable = measurables.firstOrNull { it.selectionPart() == SelectionPart.Count }
        val selectAllMeasurable = measurables.firstOrNull { it.selectionPart() == SelectionPart.SelectAll }
        val moreMeasurable = measurables.firstOrNull { it.selectionPart() == SelectionPart.More }
        val actions = measurables
            .mapNotNull { measurable -> (measurable.selectionPart() as? SelectionPart.Action)?.let { it.index to measurable } }
            .sortedBy { it.first }
        val cellWidth = cellWidthFor(fit.inline, labelWidthsPx, touchMinPx, hPadPx)
        val placeMore = overflow || labelWidthsPx.size > fit.inline || (hasSelectAll && !fit.selectAllInline)
        var rowHeight = maxOf(
            closeMeasurable?.let { heightOf(it, touchMinPx) } ?: 0,
            countMeasurable?.let { heightOf(it, countBlockPx) } ?: 0,
        )
        if (fit.selectAllInline) {
            selectAllMeasurable?.let { rowHeight = maxOf(rowHeight, heightOf(it, selectAllWidthPx)) }
        }
        actions.forEach { (index, measurable) ->
            if (index < fit.inline) rowHeight = maxOf(rowHeight, heightOf(measurable, cellWidth))
        }
        if (placeMore) moreMeasurable?.let { rowHeight = maxOf(rowHeight, heightOf(it, touchMinPx)) }
        return rowHeight
    }

    override fun IntrinsicMeasureScope.minIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int =
        touchMinPx + countBlockPx +
            (if (hasSelectAll || labelWidthsPx.isNotEmpty() || overflow) touchMinPx else 0)

    override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int {
        val fit = selectionFit(
            widthPx = Int.MAX_VALUE / 4,
            closePx = touchMinPx,
            countPx = countBlockPx,
            touchMinPx = touchMinPx,
            hPadPx = hPadPx,
            hasSelectAll = hasSelectAll,
            selectAllPx = selectAllWidthPx,
            actionLabelWidthsPx = labelWidthsPx,
            overflow = overflow,
        )
        val cellWidth = cellWidthFor(fit.inline, labelWidthsPx, touchMinPx, hPadPx)
        val placeMore = overflow || labelWidthsPx.size > fit.inline || (hasSelectAll && !fit.selectAllInline)
        return touchMinPx + countBlockPx +
            (if (fit.selectAllInline) selectAllWidthPx else 0) +
            fit.inline * cellWidth +
            (if (placeMore) touchMinPx else 0)
    }
}

private fun cellWidthFor(inline: Int, labelWidthsPx: List<Int>, touchMinPx: Int, hPadPx: Int): Int {
    if (inline <= 0) return touchMinPx
    var widest = 0
    for (i in 0 until minOf(inline, labelWidthsPx.size)) if (labelWidthsPx[i] > widest) widest = labelWidthsPx[i]
    return maxOf(touchMinPx, widest + hPadPx * 2)
}

/** One tap or key press acts once within the double-tap window; a caller that never answers leaves it usable again. */
@Stable
private class SelectionActOnce {
    var acted by mutableStateOf(false)

    fun run(action: () -> Unit) {
        if (!acted) {
            acted = true
            action()
        }
    }
}

@Composable
private fun rememberSelectionActOnce(): SelectionActOnce {
    val timeout = LocalViewConfiguration.current.doubleTapTimeoutMillis
    val gate = remember { SelectionActOnce() }
    LaunchedEffect(gate.acted) {
        if (!gate.acted) return@LaunchedEffect
        delay(timeout)
        gate.acted = false
    }
    return gate
}

/** Back while the bar is active, registered a frame after composition so it sits after the screen's own handler. */
@Composable
private fun SelectionBackHandler(active: Boolean, onBack: () -> Unit) {
    val dispatcher = LocalOnBackPressedDispatcherOwner.current?.onBackPressedDispatcher
    val latest by rememberUpdatedState(onBack)
    val scope = rememberCoroutineScope()
    if (!active || dispatcher == null) return
    DisposableEffect(dispatcher) {
        val callback = object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                latest()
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

/** Escape leaves the selection, when the focused node is inside the bar and the platform delivers the key. */
private fun Modifier.escapeClearsSelection(onClear: () -> Unit): Modifier =
    onPreviewKeyEvent { event ->
        if (event.type == KeyEventType.KeyDown && event.key == Key.Escape) {
            onClear()
            true
        } else {
            false
        }
    }

/** What the bar shows and announces as the selection count: one sentence, never one per digit. */
private fun selectionBarLabel(count: Int): String = "$count selected"

private const val MAX_INLINE_ACTIONS = 4

private const val SELECT_ALL = "Select all"

private const val CLEAR_SELECTION = "Clear selection"

private const val MORE_ACTIONS = "More actions"

/** The count the bar keeps room for, so the buttons stand still while it grows to three digits. */
private const val WIDEST_USUAL_COUNT = 888

/** The close button of the bar, for a keyboard-focus snapshot. */
internal const val SELECTION_BAR_CLOSE_TAG = "weave-selection-bar-close"

/** The count sentence of the bar, for a measured-width test. */
internal const val SELECTION_BAR_COUNT_TAG = "weave-selection-bar-count"

@Preview
@Composable
private fun WeaveSelectionBarPreview() {
    WeavePreview {
        WeaveSelectionBar(
            count = 3,
            onClear = {},
            actions = listOf(
                WeaveIconAction(Weave.icons.archive, "Archive", {}),
                WeaveIconAction(Weave.icons.delete, "Delete", {}),
            ),
            onSelectAll = {},
        )
    }
}
