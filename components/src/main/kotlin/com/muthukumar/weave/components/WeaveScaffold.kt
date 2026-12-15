package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.MutableWindowInsets
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.onConsumedWindowInsetsChanged
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.IntrinsicMeasurable
import androidx.compose.ui.layout.IntrinsicMeasureScope
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasurePolicy
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.LayoutDirection
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveChanged
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveScrollBehavior
import com.muthukumar.weave.WeaveSurface

/**
 * A screen's frame: an optional side rail, top bar, content, bottom bar, a floating action at the bottom end
 * and snackbars at the bottom. Tab screens pass a [WeaveNavBar] as [bottomBar]; detail screens a [WeaveTopBar]
 * with back; on Medium and Expanded windows pass a [WeaveNavRail] as [navRail] and leave the bottom slot empty.
 * The caller picks between bottom bar and rail from [Weave.window]; the content stays the same node in both,
 * so its scroll position and state survive a fold or rotation.
 *
 * The [navRail] slot sits at the start edge, never over the content, and the top and bottom bars occupy the
 * rest of the width; a [WeaveTopBar] is not pushed in — its ground starts after the rail and reaches the screen
 * edge under a cutout. [contentWindowInsets] (safe drawing by default) pads the content edges that no bar
 * covers — the start and end for cutouts in landscape and the bottom when no bar covers it — and is consumed
 * for the content subtree, so a child that asks for the same insets with `windowInsetsPadding`, or a scaffold inside
 * this one, gets nothing more. For a list that runs behind the navigation bar pass `WindowInsets(0, 0, 0, 0)` and give
 * the list that inset as content padding; the floating action and snackbar clear the navigation bar either way. The floating action and snackbar sit inside that padded area,
 * clear of the rail, bars, cutouts and keyboard; a snackbar stands below the FAB and lifts it while it shows.
 *
 * [scrollBehavior] installs its `nestedScroll` connection on the content container; bars follow it only when
 * the caller passes the same behaviour to them.
 *
 * @param modifier applied to the screen surface.
 * @param topBar the top bar; a [WeaveTopBar] pads itself for the status bar and sides.
 * @param bottomBar the bottom bar, usually a [WeaveNavBar] or a [WeaveBottomActionBar]; empty on a rail layout.
 * @param floatingAction a [WeaveFab]; empty leaves the space out.
 * @param snackbarHostState where snackbars show; null for none.
 * @param navRail the side rail at the start edge, usually a [WeaveNavRail]; empty leaves it out.
 * @param contentWindowInsets the insets padded around the content where bars do not cover them; safe drawing
 *   by default. Consumed for the content subtree.
 * @param scrollBehavior the screen's scroll behaviour; its nested-scroll connection is installed on the content
 *   container. Pass it to bars and the FAB yourself; it is null by default and wires nothing.
 * @param content the screen's content.
 */
@OptIn(ExperimentalLayoutApi::class)
@WeaveComponent(
    WeaveCategory.Navigation,
    since = "0.1.0",
    keywords = ["scaffold", "screen frame", "app shell", "layout", "top bar", "bottom bar", "navigation rail", "insets"],
)
@WeaveChanged("0.2.0", "Adds the start nav-rail slot, content window insets with consumption and the scroll behavior hook.")
@Composable
public fun WeaveScaffold(
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    floatingAction: @Composable () -> Unit = {},
    snackbarHostState: WeaveSnackbarHostState? = null,
    navRail: @Composable () -> Unit = {},
    contentWindowInsets: WindowInsets = WindowInsets.safeDrawing,
    scrollBehavior: WeaveScrollBehavior? = null,
    content: @Composable () -> Unit,
) {
    var railPresent by remember { mutableStateOf(false) }
    // What is left of the insets here: a scaffold inside another one (a tab's own screen) must not pad a second time.
    val remaining = remember { MutableWindowInsets() }
    var barHeight by remember { mutableIntStateOf(0) }
    val latestInsets by rememberUpdatedState(contentWindowInsets)
    WeaveSurface(modifier.fillMaxSize().onConsumedWindowInsetsChanged { remaining.insets = latestInsets.exclude(it) }, ground = Weave.colors.background) {
        Layout(
            content = {
                // Slot 0: the rail at the start edge. Its measured width tells the top bar whether to consume the
                // start inset (the rail already padded it).
                Box(Modifier.onSizeChanged { railPresent = it.width > 0 }) { navRail() }
                // Slot 1: the top bar, not pushed in by the scaffold. With a rail it consumes the start side it
                // would otherwise pad a second time.
                Box(
                    Modifier.then(
                        if (railPresent) Modifier.consumeWindowInsets(contentWindowInsets.only(WindowInsetsSides.Start)) else Modifier,
                    ),
                ) { topBar() }
                // Slot 2: the content and the floating overlay. Insets are consumed for everything inside it.
                Box(
                    Modifier
                        .consumeWindowInsets(contentWindowInsets)
                        // The bottom bar covers this much of the navigation bar's inset.
                        .consumeWindowInsets(with(LocalDensity.current) { PaddingValues(bottom = barHeight.toDp()) })
                        .then(if (scrollBehavior != null) Modifier.nestedScroll(scrollBehavior.nestedScrollConnection) else Modifier),
                ) {
                    content()
                    // The FAB sits above the snackbar; the host expands and collapses, so the FAB glides up and back.
                    Column(
                        // With [contentWindowInsets] the body already ends above the navigation bar and this adds nothing.
                        Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                            .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom)),
                        horizontalAlignment = Alignment.End,
                    ) {
                        Box(Modifier.padding(Weave.space.space4)) { floatingAction() }
                        WeaveVisible(snackbarHostState, Modifier.fillMaxWidth()) { WeaveSnackbarHost(it) }
                    }
                }
                // Slot 3: the bottom bar.
                Box(Modifier.onSizeChanged { barHeight = it.height }) { bottomBar() }
            },
            measurePolicy = remember(remaining) { ScaffoldMeasurePolicy(remaining) },
        )
    }
}

/**
 * Lays out rail, top bar, content and bottom bar in one pass: measures the bars first so the content edges
 * they do not cover get [contentWindowInsets] padding without a frame of guesswork. Answers all four
 * intrinsic sizes so a parent that asks for its height (e.g. `Row(Modifier.height(IntrinsicSize.Min))`)
 * gets the same height as an ordinary layout.
 */
private class ScaffoldMeasurePolicy(private val insets: WindowInsets) : MeasurePolicy {
    override fun MeasureScope.measure(measurables: List<Measurable>, constraints: Constraints): MeasureResult {
        val rail = measurables[0]
        val top = measurables[1]
        val body = measurables[2]
        val bottom = measurables[3]
        val boundedWidth = constraints.hasBoundedWidth
        val boundedHeight = constraints.hasBoundedHeight
        val screenW = constraints.maxWidth
        val screenH = constraints.maxHeight
        val railPlaceable = rail.measure(Constraints(maxWidth = screenW, maxHeight = screenH))
        val railW = railPlaceable.width
        val mainW = if (boundedWidth) (screenW - railW).coerceAtLeast(0) else Constraints.Infinity
        val topPlaceable = top.measure(Constraints(minWidth = 0, maxWidth = mainW, minHeight = 0, maxHeight = screenH))
        val topH = topPlaceable.height
        val bottomMaxH = if (boundedHeight) (screenH - topH).coerceAtLeast(0) else Constraints.Infinity
        val bottomPlaceable = bottom.measure(Constraints(minWidth = 0, maxWidth = mainW, minHeight = 0, maxHeight = bottomMaxH))
        val bottomH = bottomPlaceable.height

        val left = insets.getLeft(this, layoutDirection)
        val topInset = insets.getTop(this)
        val right = insets.getRight(this, layoutDirection)
        val bottomInset = insets.getBottom(this)
        val ltr = layoutDirection == LayoutDirection.Ltr
        val startInset = if (ltr) left else right
        val endInset = if (ltr) right else left
        val topPad = maxOf(0, topInset - topH)
        val bottomPad = maxOf(0, bottomInset - bottomH)
        val startPad = maxOf(0, startInset - railW)
        val endPad = maxOf(0, endInset)
        val bodyW = if (boundedWidth) (mainW - startPad - endPad).coerceAtLeast(0) else Constraints.Infinity
        val bodyPlaceable = if (boundedHeight) {
            val bodyH = (screenH - topH - bottomH - topPad - bottomPad).coerceAtLeast(0)
            body.measure(Constraints(minWidth = if (boundedWidth) bodyW else 0, maxWidth = bodyW, minHeight = bodyH, maxHeight = bodyH))
        } else {
            body.measure(Constraints(minWidth = if (boundedWidth) bodyW else 0, maxWidth = bodyW, minHeight = 0, maxHeight = Constraints.Infinity))
        }
        val bodyH = bodyPlaceable.height
        val contentHeight = topH + topPad + bodyH + bottomPad + bottomH
        val layoutW = if (boundedWidth) screenW else maxOf(railW + topPlaceable.width, railW + bodyPlaceable.width, railW + bottomPlaceable.width)
        val layoutH = if (boundedHeight) screenH else contentHeight
        return layout(layoutW, layoutH) {
            railPlaceable.placeRelative(0, 0)
            topPlaceable.placeRelative(railW, 0)
            val bodyY = topH + topPad
            bodyPlaceable.placeRelative(railW + startPad, bodyY)
            val bottomY = if (boundedHeight) layoutH - bottomH else bodyY + bodyH + bottomPad
            bottomPlaceable.placeRelative(railW, bottomY)
        }
    }

    override fun IntrinsicMeasureScope.minIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int =
        intrinsicWidth(measurables, height) { it.minIntrinsicWidth(height) }

    override fun IntrinsicMeasureScope.maxIntrinsicWidth(measurables: List<IntrinsicMeasurable>, height: Int): Int =
        intrinsicWidth(measurables, height) { it.maxIntrinsicWidth(height) }

    private fun IntrinsicMeasureScope.intrinsicWidth(
        measurables: List<IntrinsicMeasurable>,
        height: Int,
        measure: (IntrinsicMeasurable) -> Int,
    ): Int {
        val railW = measure(measurables[0])
        val mainW = maxOf(measure(measurables[1]), measure(measurables[2]), measure(measurables[3]))
        val horizontal = insets.getLeft(this, layoutDirection) + insets.getRight(this, layoutDirection)
        return railW + mainW + horizontal
    }

    override fun IntrinsicMeasureScope.minIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int =
        intrinsicHeight(measurables, width) { it.minIntrinsicHeight(width) }

    override fun IntrinsicMeasureScope.maxIntrinsicHeight(measurables: List<IntrinsicMeasurable>, width: Int): Int =
        intrinsicHeight(measurables, width) { it.maxIntrinsicHeight(width) }

    private fun IntrinsicMeasureScope.intrinsicHeight(
        measurables: List<IntrinsicMeasurable>,
        width: Int,
        measure: (IntrinsicMeasurable) -> Int,
    ): Int {
        val topH = measure(measurables[1])
        val bottomH = measure(measurables[3])
        val bodyH = measure(measurables[2])
        val topPad = maxOf(0, insets.getTop(this) - topH)
        val bottomPad = maxOf(0, insets.getBottom(this) - bottomH)
        return topH + topPad + bodyH + bottomPad + bottomH
    }
}

@Preview
@Composable
private fun WeaveScaffoldPreview() {
    WeavePreview { WeaveScaffold(topBar = { WeaveTopBar("Today") }) { WeaveText("Content") } }
}
