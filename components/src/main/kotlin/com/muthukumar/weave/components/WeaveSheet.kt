package com.muthukumar.weave.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.addOutline
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.collapse
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.expand
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAction
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveChanged
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveIndication
import com.muthukumar.weave.WeaveInteraction
import com.muthukumar.weave.WeaveLift
import com.muthukumar.weave.WeaveMotion
import com.muthukumar.weave.WeaveOverlayTier
import com.muthukumar.weave.WeaveOverlayTransition
import com.muthukumar.weave.WeaveOverlayWindow
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveScrimAndPanel
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.components.internal.ignoreInputWhen
import com.muthukumar.weave.components.internal.keepTaps
import com.muthukumar.weave.rememberWeaveOverlayTransition
import com.muthukumar.weave.weaveHeading
import com.muthukumar.weave.weaveInteractive
import com.muthukumar.weave.weaveOverlayImePadding
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

/** A stop a [WeaveSheet] can rest at: it wraps its content, opens to half the window, or fills most of it. */
public enum class WeaveSheetDetent {
    /** Wraps the sheet's content, up to [Weave.metrics]'s sheet height limit. */
    Content,

    /** Half of the available window height. */
    Half,

    /** [Weave.metrics]'s sheet height limit (92% of the available window height). */
    Full,
}

/**
 * A bottom sheet over a scrim: a handle, a header with title, close or back and an optional action, then
 * the content. It slides up, follows a downward drag, and dismisses past a threshold or springs back.
 * For drill-in steps inside one sheet, put a [WeaveSheetPages] in the content.
 *
 * For quick, light choices: a few options, toggles, filters. Anything with a keyboard form, more than one field,
 * long scrolling content or pickers opening over it is a [WeaveFullScreenSheet]; a short confirmation is a
 * [WeaveDialog].
 *
 * **Detents.** [detents] are ordered by height, never by the set's order; an empty set means
 * `setOf(WeaveSheetDetent.Content)`. [WeaveSheetDetent.Content] is as tall as the content (up to the full height);
 * [WeaveSheetDetent.Half] is half the available window; [WeaveSheetDetent.Full] is [Weave.metrics]'s 92% limit.
 * Stops less than 8dp apart collapse to the taller one, so content as tall as the full height leaves a single
 * full stop and content within 8dp of half leaves one stop rather than two nearly equal ones. The sheet opens at
 * its smallest stop and remembers which stop it is on when the window or the content changes size, rather than
 * remembering pixels. With several stops the handle offers "Expand" to the next larger stop and "Collapse" to
 * the next smaller one, each only while it does something; Collapse on the smallest stop is not a dismiss.
 * A downward fling settles toward a lower stop rather than dismissing unless the sheet was dragged below its
 * smallest stop — past [Weave.metrics]'s dismiss distance, or with a fast downward fling.
 *
 * **One gesture.** On the largest stop a scrolling list scrolls; pulling down at the top of the list lowers the
 * sheet in the same gesture, and a fling that reaches the top never throws the sheet away. Below the largest
 * stop an upward drag on the list raises the sheet first. Horizontal scrolling, sliders and text fields keep
 * their own gestures.
 *
 * **Not modal.** `modal = false` is a persistent panel in the app's own layout, not in an overlay window: put it
 * as the last child of a `Box` the size of the page. It draws over what comes before it, swallows taps on its
 * own surface (its empty areas included), leaves the page behind scrollable, clickable, readable and focusable
 * right up to its edge, does not take Back and does not take focus from a field on the page. It cannot be
 * dismissed by a tap outside; drag it below its smallest stop or use a close action. Switching `modal` while open
 * is not supported.
 *
 * **Windows and insets.** On Medium and Expanded windows the panel is centred, at most [Weave.size.sheetMaxWidth]
 * wide, still at the bottom edge, with the scrim over the whole window; dragging works beside the content.
 * Content stays clear of side navigation bars and display cutouts. While the keyboard is up the available height
 * excludes it, so a field at Half stays visible above the keyboard.
 *
 * Opening it takes the focus from a field underneath, wherever the sheet is called from: the keyboard drops away
 * behind it and the sheet rises to its place without moving for it. Do not hide the keyboard by hand first.
 * Pressing close, Back or the scrim twice quickly dismisses once, and taps during the exit animation do nothing.
 * If the caller keeps the sheet open in [onDismiss] (for example to ask "Discard?"), the sheet returns to the stop
 * it was at instead of staying half out.
 *
 * @param visible whether the sheet shows; set false (in [onDismiss]) to slide it away.
 * @param onDismiss called on scrim tap, drag down past the dismiss threshold, close, or system Back when there is no
 *   [onBack]. Called at most once per dismissal; if the sheet stays visible it returns to its stop.
 * @param modifier applied to the sheet panel.
 * @param title the header title; also the window's pane title, and a heading for a screen reader.
 * @param onBack shows a back button instead of close (inside drill-in pages), and system Back does the same: one page
 *   back, not the whole sheet away. Null on the first page, where both close it.
 * @param action an optional header action (a small [WeaveButton] of kind Text).
 * @param detents the heights the sheet can rest at; empty means [WeaveSheetDetent.Content].
 * @param modal true shows a modal sheet over a scrim in its own window; false leaves it as a persistent panel in the
 *   caller's layout (see above).
 * @param content the sheet's content.
 */
@WeaveComponent(
    WeaveCategory.Overlays,
    since = "0.1.0",
    keywords = ["sheet", "bottom sheet", "panel", "drawer", "detent", "persistent", "overlay"],
)
@WeaveChanged(
    "0.2.0",
    "Adds height-ordered detents, a non-modal persistent panel, wide-window centring, nested scroll with content, " +
        "handle Expand/Collapse actions, heading and pane title semantics, and safe-drawing insets",
)
@Composable
public fun WeaveSheet(
    visible: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    title: String? = null,
    onBack: (() -> Unit)? = null,
    action: (@Composable () -> Unit)? = null,
    detents: Set<WeaveSheetDetent> = setOf(WeaveSheetDetent.Content),
    modal: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    val motion = Weave.motion
    // The stop outlives a rotation, which rebuilds the screen around an open sheet; closing forgets it. Kept out here,
    // because what is saved inside the overlay's own window is not restored.
    val savedStop = rememberSaveable { mutableStateOf<WeaveSheetDetent?>(null) }
    val stateHolder = remember { SheetStateHolder() }
    val sheetScope = rememberCoroutineScope()
    // Cancel a running refusal restore as soon as this outer composition sees the owner close, before the
    // dialog content's own composition catches up: the restore job stops instead of darkening the scrim.
    SideEffect { if (!visible) stateHolder.state?.stopRestore(sheetScope) }
    if (modal) {
        val dismissAction = remember { arrayOfNulls<() -> Unit>(1) }
        WeaveOverlayWindow(
            visible = visible,
            onDismissRequest = { if (onBack != null) onBack() else dismissAction[0]?.invoke() ?: onDismiss() },
            leavesFieldBelow = true,
            paneTitle = title?.takeIf { it.isNotBlank() },
        ) { transition ->
            SheetBody(
                transition = transition,
                stateHolder = stateHolder,
                onDismissReady = { dismissAction[0] = it },
                savedStop = savedStop,
                visible = visible,
                onDismiss = onDismiss,
                modifier = modifier,
                title = title,
                onBack = onBack,
                action = action,
                detents = detents,
                scrim = true,
                motion = motion,
                content = content,
            )
        }
    } else {
        val transition = rememberWeaveOverlayTransition(visible)
        SheetBody(
            transition = transition,
            stateHolder = stateHolder,
            savedStop = savedStop,
            visible = visible,
            onDismiss = onDismiss,
            modifier = modifier,
            title = title,
            onBack = onBack,
            action = action,
            detents = detents,
            scrim = false,
            motion = motion,
            content = content,
        )
    }
}

/** One stop of the sheet, ordered and deduplicated by height. */
private data class SheetStop(val kind: WeaveSheetDetent, val heightPx: Int)

/**
 * The stops for [detents], sorted by height and with stops less than [gapPx] apart collapsed to the taller one.
 * The content height is already capped at the full height by the caller.
 */
private fun computeSheetStops(
    detents: Set<WeaveSheetDetent>,
    contentPx: Int,
    halfPx: Int,
    fullPx: Int,
    gapPx: Int,
): List<SheetStop> {
    val chosen = detents.ifEmpty { setOf(WeaveSheetDetent.Content) }
    val rank = mapOf(WeaveSheetDetent.Content to 0, WeaveSheetDetent.Half to 1, WeaveSheetDetent.Full to 2)
    val candidates = buildList {
        if (WeaveSheetDetent.Content in chosen) add(SheetStop(WeaveSheetDetent.Content, contentPx.coerceIn(0, fullPx)))
        if (WeaveSheetDetent.Half in chosen) add(SheetStop(WeaveSheetDetent.Half, halfPx.coerceIn(0, fullPx)))
        if (WeaveSheetDetent.Full in chosen) add(SheetStop(WeaveSheetDetent.Full, fullPx))
    }.sortedWith(compareBy<SheetStop> { it.heightPx }.thenBy { rank[it.kind] })
    val stops = mutableListOf<SheetStop>()
    for (candidate in candidates) {
        if (stops.isEmpty()) {
            stops += candidate
        } else if (candidate.heightPx - stops.last().heightPx < gapPx) {
            stops[stops.lastIndex] = candidate
        } else {
            stops += candidate
        }
    }
    return stops
}

/** Lets the outer composition cancel a restore while the sheet's own composition stays inside its window. */
@Stable
private class SheetStateHolder {
    var state: SheetState? = null
}

/** The animated panel height, visible height and latest gesture values. Read the heights in layout, never composition. */
@Stable
private class SheetState {
    val panelHeight = Animatable(0f)
    val visibleHeight = Animatable(0f)
    // The scrim only lightens when a drag lowers the sheet below where it rested (or when it leaves); programmatic
    // grows, shrinks, expands and collapses leave it at full.
    val scrimAlpha = Animatable(1f)
    var ready by mutableStateOf(false)
    var activeDetent by mutableStateOf<WeaveSheetDetent?>(null)
    var naturalHeightPx by mutableIntStateOf(0)
    var dismissRequested by mutableStateOf(false)

    // Plain values, refreshed on each composition, for callbacks and the layout.
    var wasVisible = false
    var lastWindowPx = 0
    var lastReportedNatural = 0
    var panelHeightPx = 0
    var offsetPx = 0
    var isVisible = false
    var stops: List<SheetStop> = emptyList()
    var availableHeightPx = 0
    var motion: WeaveMotion? = null
    var onDismiss: () -> Unit = {}
    var restoreJob: Job? = null
    var lastLaidHeight = 0f
    var dismissNow: () -> Unit = {}
    var settleNow: (Float) -> Unit = {}
    var dragNow: (Float) -> Unit = {}
    var nestedMoved = false
    var pendingHeightTarget: Pair<Float, Float>? = null

    /**
     * Stops a refused-dismissal restore when the owner closes. A frame tick can run before this composition
     * sees the owner's answer; snap back to the frame already on screen so closing never darkens the scrim or
     * raises the sheet, then let the exit run. Nothing happens when no restore is running.
     */
    fun stopRestore(scope: CoroutineScope) {
        val job = restoreJob ?: return
        restoreJob = null
        val stop = stops.firstOrNull { it.kind == activeDetent } ?: stops.firstOrNull()
        val keptScrim = if (stop != null && stop.heightPx > 0) {
            (lastLaidHeight / stop.heightPx).coerceIn(0f, 1f)
        } else {
            0f
        }
        scope.launch(start = CoroutineStart.UNDISPATCHED) {
            visibleHeight.snapTo(lastLaidHeight)
            scrimAlpha.snapTo(keptScrim)
        }
        job.cancel()
    }
}

internal const val SHEET_HANDLE_TAG = "weave-sheet-handle"

private const val HANDLE_DESCRIPTION = "Sheet handle"
private const val HANDLE_EXPANDED = "Expanded"
private const val HANDLE_COLLAPSED = "Collapsed"
private const val BACK_DESCRIPTION = "Back"
private const val CLOSE_DESCRIPTION = "Close"
private const val GESTURE_END_VELOCITY = 4f
private const val HALF_PIXEL = 0.5f

/** Far past any window height, so the content clip leaves the bottom open for a page that is leaving. */
private const val SHEET_CONTENT_OPEN_BELOW = 1_000_000f

@Composable
private fun SheetBody(
    transition: WeaveOverlayTransition,
    stateHolder: SheetStateHolder,
    onDismissReady: ((() -> Unit) -> Unit)? = null,
    savedStop: MutableState<WeaveSheetDetent?>,
    visible: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier,
    title: String?,
    onBack: (() -> Unit)?,
    action: (@Composable () -> Unit)?,
    detents: Set<WeaveSheetDetent>,
    scrim: Boolean,
    motion: WeaveMotion,
    content: @Composable ColumnScope.() -> Unit,
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val state = remember {
        SheetState().apply {
            activeDetent = savedStop.value
            wasVisible = activeDetent != null
        }
    }
    SideEffect { stateHolder.state = state }
    val stopToSave = state.activeDetent.takeIf { visible }
    SideEffect { savedStop.value = stopToSave }
    val haptics = Weave.haptics
    val latestDismiss = rememberUpdatedState(onDismiss)
    val latestVisible = rememberUpdatedState(visible)
    val latestStops = rememberUpdatedState(state.stops)
    val latestMotion = rememberUpdatedState(motion)

    BoxWithConstraints(Modifier.fillMaxSize().weaveOverlayImePadding(transition)) {
        val availableHeightPx = with(density) { maxHeight.roundToPx() }.coerceAtLeast(1)
        val fullHeightPx = (availableHeightPx * Weave.metrics.sheetMaxHeight).roundToInt()
        val halfHeightPx = (availableHeightPx * 0.5f).roundToInt()
        val gapPx = with(density) { Weave.space.space2.roundToPx() }
        val contentPx = if (state.naturalHeightPx <= 0) fullHeightPx else state.naturalHeightPx.coerceAtMost(fullHeightPx)
        val stops = remember(detents, contentPx, halfHeightPx, fullHeightPx, gapPx) {
            computeSheetStops(detents, contentPx, halfHeightPx, fullHeightPx, gapPx)
        }

        state.isVisible = visible
        state.stops = stops
        state.availableHeightPx = availableHeightPx
        state.motion = motion
        state.onDismiss = { latestDismiss.value() }

        val requestDismiss: () -> Unit = {
            if (state.isVisible && !state.dismissRequested) {
                state.dismissRequested = true
                state.onDismiss()
            }
        }
        state.dismissNow = requestDismiss
        onDismissReady?.invoke(requestDismiss)

        // A late owner answer through a ViewModel or flow still gets the shared instant wait. Only an owner
        // that keeps the sheet visible after it is treated as refusing. Clear the request before restoring so
        // close, Back and scrim taps work again during the restore, and run the restore in its own job so an
        // owner closing halfway stops it rather than letting the scrim darken during the exit.
        LaunchedEffect(visible, state.dismissRequested) {
            if (!visible) {
                state.dismissRequested = false
                state.stopRestore(scope)
                return@LaunchedEffect
            }
            if (!state.dismissRequested) return@LaunchedEffect
            if (!motion.awaitDismissRefusal { latestVisible.value }) return@LaunchedEffect
            state.dismissRequested = false
            val target = state.stops.firstOrNull { it.kind == state.activeDetent } ?: state.stops.firstOrNull()
            if (target != null) {
                state.activeDetent = target.kind
                val spec = (state.motion ?: motion).gentle<Float>()
                state.restoreJob?.cancel()
                state.restoreJob = scope.launch {
                    try {
                        coroutineScope {
                            launch { state.visibleHeight.animateTo(target.heightPx.toFloat(), spec) }
                            if (state.scrimAlpha.value != 1f) launch { state.scrimAlpha.animateTo(1f, spec) }
                        }
                    } finally {
                        if (state.restoreJob === coroutineContext[Job]) state.restoreJob = null
                    }
                }
            }
        }

        state.dragNow = { requested ->
            if (state.isVisible) {
                val currentStops = state.stops
                if (currentStops.isNotEmpty()) {
                    val max = currentStops.last().heightPx.toFloat()
                    val target = requested.coerceIn(-max, max)
                    // The scrim lightens only below the lowest stop, where the sheet is actually leaving.
                    val lowest = currentStops.first().heightPx.toFloat()
                    val alpha = if (lowest > 0f && target < lowest) (target / lowest).coerceIn(0f, 1f) else 1f
                    scope.launch(start = CoroutineStart.UNDISPATCHED) {
                        state.visibleHeight.snapTo(target)
                        state.scrimAlpha.snapTo(alpha)
                    }
                }
            }
        }

        state.settleNow = settle@{ velocityY ->
            if (!state.isVisible) return@settle
            val currentStops = state.stops
            if (currentStops.isEmpty()) return@settle
            val current = state.visibleHeight.value
            val smallest = currentStops.first().heightPx.toFloat()
            val below = smallest - current
            val dismissPx = state.availableHeightPx * Weave.metrics.sheetDismissDistance
            if (below > dismissPx || (below > 0f && velocityY > dismissPx * GESTURE_END_VELOCITY)) {
                haptics.gestureEnd()
                // Continue at the finger's speed rather than starting a fresh exit from rest, without passing zero:
                // once the sheet reaches 0 it is dismissed in that same frame.
                scope.launch {
                    val motionNow = state.motion ?: motion
                    val spec = motionNow.gentle<Float>()
                    val start = state.visibleHeight.value
                    val velocity = motionNow.settleVelocity(0f - start, -velocityY)
                    val fade = launch {
                        val a = state.scrimAlpha.value
                        if (a > 0f) state.scrimAlpha.animateTo(0f, motionNow.enter<Float>())
                    }
                    var finished = false
                    try {
                        if (start > 0f) state.visibleHeight.animateTo(0f, spec, initialVelocity = velocity)
                        finished = true
                    } finally {
                        // A finger that catches the fall cancels this animation and takes over from where it is;
                        // only a fall that really reached the bottom dismisses the sheet.
                        if (finished) {
                            state.visibleHeight.snapTo(0f)
                            state.scrimAlpha.snapTo(0f)
                        }
                        fade.cancel()
                    }
                    if (finished && state.isVisible) state.dismissNow()
                }
            } else {
                val projected = current - velocityY * Weave.metrics.sheetDismissDistance
                val target = currentStops.minByOrNull { abs(it.heightPx - projected) } ?: return@settle
                val spec = (state.motion ?: motion).gentle<Float>()
                scope.launch {
                    coroutineScope {
                        launch { state.visibleHeight.animateTo(target.heightPx.toFloat(), spec) }
                        if (state.scrimAlpha.value != 1f) launch { state.scrimAlpha.animateTo(1f, spec) }
                    }
                    if (state.isVisible) state.activeDetent = target.kind
                }
            }
        }

        fun startHeightAnimation(targetPanel: Float, targetVisible: Float) {
            val target = targetPanel to targetVisible
            if (state.pendingHeightTarget == target) return
            val spec = (state.motion ?: motion).gentle<Float>()
            val movePanel = state.panelHeight.value != targetPanel
            val moveVisible = state.visibleHeight.value != targetVisible
            if (!movePanel && !moveVisible) return
            state.pendingHeightTarget = target
            scope.launch(start = CoroutineStart.UNDISPATCHED) {
                try {
                    coroutineScope {
                        if (movePanel) launch { state.panelHeight.animateTo(targetPanel, spec) }
                        if (moveVisible) launch { state.visibleHeight.animateTo(targetVisible, spec) }
                    }
                } finally {
                    if (state.pendingHeightTarget == target) state.pendingHeightTarget = null
                }
            }
        }

        LaunchedEffect(visible, availableHeightPx, stops, state.activeDetent) {
            if (!visible) {
                state.wasVisible = false
                state.dismissRequested = false
                return@LaunchedEffect
            }
            if (!state.wasVisible) {
                state.wasVisible = true
                state.dismissRequested = false
                state.activeDetent = null
                state.ready = false
                state.scrimAlpha.snapTo(1f)
            }
            if (state.naturalHeightPx <= 0 || stops.isEmpty()) return@LaunchedEffect
            val active = state.activeDetent
            val chosen = when {
                active == null -> stops.first()
                else -> stops.firstOrNull { it.kind == active }
                    ?: stops.minByOrNull { abs(it.heightPx - state.visibleHeight.value) }
                    ?: stops.first()
            }
            if (chosen.kind != active) {
                state.activeDetent = chosen.kind
                if (active != null) return@LaunchedEffect
            }
            val targetPanel = stops.last().heightPx.toFloat()
            val targetVisible = chosen.heightPx.toFloat()
            val windowChanged = state.lastWindowPx != availableHeightPx
            if (!state.ready || windowChanged) {
                state.panelHeight.snapTo(targetPanel)
                state.visibleHeight.snapTo(targetVisible)
                state.lastWindowPx = availableHeightPx
                state.ready = true
            } else {
                startHeightAnimation(targetPanel, targetVisible)
            }
        }

        val effectiveActive = state.activeDetent?.takeIf { kind -> stops.any { it.kind == kind } }
            ?: stops.firstOrNull()?.kind
        val activeIndex = stops.indexOfFirst { it.kind == effectiveActive }.coerceAtLeast(0)
        val canExpand = stops.isNotEmpty() && activeIndex < stops.lastIndex
        val canCollapse = stops.isNotEmpty() && activeIndex > 0
        val expand = {
            if (state.isVisible && canExpand) state.activeDetent = stops[activeIndex + 1].kind
        }
        val collapse = {
            if (state.isVisible && canCollapse) state.activeDetent = stops[activeIndex - 1].kind
        }

        val panelWrapper = Modifier.offset {
            val offset = if (state.ready) {
                val height = state.visibleHeight.value
                state.lastLaidHeight = height
                state.panelHeight.value.roundToInt() - height.roundToInt()
            } else {
                state.offsetPx
            }
            IntOffset(0, offset)
        }
        val margin = ((maxWidth - Weave.size.sheetMaxWidth) / 2).coerceAtLeast(Weave.space.space0)
        val sides = WindowInsets.systemBars.union(WindowInsets.displayCutout)
            .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
            .exclude(WindowInsets(left = margin, right = margin))
        WeaveScrimAndPanel(
            transition = transition,
            onScrimClick = if (scrim) requestDismiss else null,
            alignment = Alignment.BottomCenter,
            spec = motion.modalSheet(),
            modifier = panelWrapper,
            scrim = scrim,
            scrimAlpha = if (scrim) ({ state.scrimAlpha.value.coerceIn(0f, 1f) }) else null,
        ) {
            WeaveOverlayTier {
                SheetPanel(
                    modifier = modifier,
                    state = state,
                    detents = detents,
                    stops = stops,
                    fullHeightPx = fullHeightPx,
                    halfHeightPx = halfHeightPx,
                    gapPx = gapPx,
                    canExpand = canExpand,
                    canCollapse = canCollapse,
                    onExpand = expand,
                    onCollapse = collapse,
                    onNaturalHeight = { height ->
                        if (state.naturalHeightPx != height) {
                            state.naturalHeightPx = height
                            // The incoming page's height is measured in this frame: start the one gentle height
                            // change now, so the top edge moves without waiting for another composition round-trip.
                            if (state.ready && state.isVisible && state.activeDetent != null) {
                                val newContentPx = height.coerceAtMost(fullHeightPx)
                                val newStops = computeSheetStops(detents, newContentPx, halfHeightPx, fullHeightPx, gapPx)
                                val active = state.activeDetent
                                if (newStops.isNotEmpty() && active != null) {
                                    val chosen = newStops.firstOrNull { it.kind == active }
                                        ?: newStops.minByOrNull { abs(it.heightPx - state.visibleHeight.value) }
                                        ?: newStops.first()
                                    startHeightAnimation(newStops.last().heightPx.toFloat(), chosen.heightPx.toFloat())
                                }
                            }
                        }
                    },
                    title = title,
                    onBack = onBack,
                    action = action,
                    onClose = requestDismiss,
                    insets = sides,
                    content = content,
                )
            }
        }
    }
}

@Composable
private fun SheetPanel(
    modifier: Modifier,
    state: SheetState,
    detents: Set<WeaveSheetDetent>,
    stops: List<SheetStop>,
    fullHeightPx: Int,
    halfHeightPx: Int,
    gapPx: Int,
    canExpand: Boolean,
    canCollapse: Boolean,
    onExpand: () -> Unit,
    onCollapse: () -> Unit,
    onNaturalHeight: (Int) -> Unit,
    title: String?,
    onBack: (() -> Unit)?,
    action: (@Composable () -> Unit)?,
    onClose: () -> Unit,
    insets: WindowInsets,
    content: @Composable ColumnScope.() -> Unit,
) {
    val density = LocalDensity.current
    val nestedConnection = remember(state) {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (!state.isVisible || !state.ready || available.y == 0f) return Offset.Zero
                val currentStops = state.stops
                if (currentStops.isEmpty()) return Offset.Zero
                val max = currentStops.last().heightPx.toFloat()
                val current = state.visibleHeight.value
                if (current < max - HALF_PIXEL) {
                    state.dragNow(current - available.y)
                    state.nestedMoved = true
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (!state.isVisible || !state.ready || available.y <= 0f || source != NestedScrollSource.UserInput) {
                    return Offset.Zero
                }
                val currentStops = state.stops
                if (currentStops.isEmpty()) return Offset.Zero
                val max = currentStops.last().heightPx.toFloat()
                val current = state.visibleHeight.value
                if (current >= max - HALF_PIXEL) {
                    state.dragNow(current - available.y)
                    state.nestedMoved = true
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (!state.nestedMoved) return Velocity.Zero
                state.nestedMoved = false
                // Raised all the way and on into the list: the speed left over is the list's.
                val top = state.stops.lastOrNull()?.heightPx ?: return Velocity.Zero
                if (state.visibleHeight.value >= top - HALF_PIXEL) {
                    state.settleNow(0f)
                    return Velocity.Zero
                }
                state.settleNow(available.y)
                return available
            }

            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                state.nestedMoved = false
                return Velocity.Zero
            }
        }
    }
    val touchMinPx = with(density) { Weave.size.touchMin.roundToPx() }
    val sheetShape = Weave.shapes.sheet
    val dragState = rememberDraggableState { delta -> state.dragNow(state.visibleHeight.value - delta) }
    val panelModifier = modifier
        .widthIn(max = Weave.size.sheetMaxWidth)
        .fillMaxWidth()
        .keepTaps()
        .draggable(
            dragState,
            Orientation.Vertical,
            onDragStopped = { velocity ->
                state.nestedMoved = false
                state.settleNow(velocity)
            },
        )
        .nestedScroll(nestedConnection)
        .ignoreInputWhen(state.isVisible) { !state.isVisible }

    Layout(
        modifier = panelModifier,
        content = {
            WeaveSurface(
                shape = sheetShape,
                ground = Weave.colors.sheetGround,
                lift = WeaveLift.Overlay,
            ) {}
            Box(
                Modifier
                    .fillMaxWidth()
                    .drawWithCache {
                        // Round only the top corners and extend the clip far below the box, so scrolled content stays
                        // inside the sheet's corners while an outgoing page keeps its full height below.
                        val outline = sheetShape.createOutline(Size(size.width, size.height + SHEET_CONTENT_OPEN_BELOW), layoutDirection, this)
                        val clip = Path().apply { addOutline(outline) }
                        onDrawWithContent { clipPath(clip) { this@onDrawWithContent.drawContent() } }
                    },
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        // Not safeDrawing: that has the keyboard in it, also the one of a field underneath that is going away.
                        .windowInsetsPadding(insets),
                ) {
                    Box(Modifier.fillMaxWidth().height(Weave.space.space2 + Weave.space.space1))
                    WeaveVisible(title) { shownTitle ->
                        SheetHeader(
                            title = shownTitle,
                            onBack = onBack,
                            onClose = onClose,
                            action = action,
                        )
                    }
                    Column(
                        Modifier.padding(Weave.space.sheetInset),
                        verticalArrangement = Arrangement.spacedBy(Weave.space.space2),
                        content = content,
                    )
                }
                SheetHandle(
                    modifier = Modifier.align(Alignment.TopCenter),
                    canExpand = canExpand,
                    canCollapse = canCollapse,
                    onExpand = onExpand,
                    onCollapse = onCollapse,
                )
            }
        },
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val chosenDetents = detents.ifEmpty { setOf(WeaveSheetDetent.Content) }
        val canMeasureAtFull = WeaveSheetDetent.Content in chosenDetents || WeaveSheetDetent.Full in chosenDetents
        val contentLimit = if (canMeasureAtFull) fullHeightPx else halfHeightPx
        val minContent = minOf(touchMinPx, contentLimit)
        val naturalConstraints = Constraints(
            minWidth = width,
            maxWidth = width,
            minHeight = minContent,
            maxHeight = contentLimit.coerceAtLeast(minContent),
        )
        val contentPlaceable = measurables[1].measure(naturalConstraints)
        val naturalHeight = contentPlaceable.height
        if (state.lastReportedNatural != naturalHeight) {
            state.lastReportedNatural = naturalHeight
            onNaturalHeight(naturalHeight)
        }
        val measuredStops = computeSheetStops(detents, naturalHeight, halfHeightPx, fullHeightPx, gapPx)
        val currentStops = measuredStops.ifEmpty { stops }
        val chosen = when {
            state.activeDetent == null -> currentStops.first()
            else -> currentStops.firstOrNull { it.kind == state.activeDetent }
                ?: currentStops.minByOrNull { abs(it.heightPx - state.visibleHeight.value) }
                ?: currentStops.first()
        }
        val targetPanel = currentStops.last().heightPx.toFloat()
        val targetVisible = chosen.heightPx.toFloat()
        val panelValue = if (state.ready) state.panelHeight.value else targetPanel
        val visibleValue = if (state.ready) state.visibleHeight.value else targetVisible
        val panelHeight = panelValue.roundToInt().coerceAtLeast(1)
        val visibleHeight = visibleValue.roundToInt()
        val background = measurables[0].measure(Constraints.fixed(width, panelHeight))
        state.panelHeightPx = panelHeight
        state.offsetPx = panelHeight - visibleHeight
        layout(width, panelHeight) {
            background.placeRelative(0, 0)
            contentPlaceable.placeRelative(0, 0)
        }
    }
}

@Composable
private fun SheetHandle(
    modifier: Modifier = Modifier,
    canExpand: Boolean,
    canCollapse: Boolean,
    onExpand: () -> Unit,
    onCollapse: () -> Unit,
) {
    val pill: @Composable () -> Unit = {
        WeaveSurface(
            Modifier
                .padding(top = Weave.space.space2)
                .size(Weave.space.space8, Weave.space.space1),
            shape = Weave.shapes.pill,
            ground = Weave.colors.border,
        ) {}
    }
    if (!canExpand && !canCollapse) {
        Box(modifier, contentAlignment = Alignment.TopCenter) { pill() }
        return
    }
    val open = if (canCollapse) HANDLE_EXPANDED else HANDLE_COLLAPSED
    val source = remember { MutableInteractionSource() }
    Box(
        modifier
            .size(Weave.size.touchMin)
            .testTag(SHEET_HANDLE_TAG)
            .weaveInteractive(
                WeaveAction.Click(onClick = { if (canExpand) onExpand() else onCollapse() }),
                source,
            )
            .semantics {
                contentDescription = HANDLE_DESCRIPTION
                stateDescription = open
                if (canExpand) expand { onExpand(); true }
                if (canCollapse) collapse { onCollapse(); true }
            },
        contentAlignment = Alignment.TopCenter,
    ) {
        WeaveSurface(
            modifier = Modifier.size(Weave.size.touchMin, Weave.space.space4),
            shape = Weave.shapes.pill,
            ground = Color.Transparent,
            contentAlignment = Alignment.TopCenter,
            interaction = remember(source) { WeaveInteraction(source, WeaveIndication.NoRipple) },
        ) {
            pill()
        }
    }
}

@Composable
private fun SheetHeader(
    title: String,
    onBack: (() -> Unit)?,
    onClose: () -> Unit,
    action: (@Composable () -> Unit)?,
) {
    val motion = Weave.motion
    val gapPx = with(LocalDensity.current) { Weave.space.space1.roundToPx() }
    val touchMinPx = with(LocalDensity.current) { Weave.size.touchMin.roundToPx() }
    Layout(
        modifier = Modifier.fillMaxWidth().padding(horizontal = Weave.space.space2),
        content = {
            AnimatedContent(
                onBack,
                transitionSpec = { motion.fadeThrough() },
                label = "weave-sheet-lead",
            ) { back ->
                WeaveIconButton(
                    if (back != null) Weave.icons.back else Weave.icons.close,
                    if (back != null) BACK_DESCRIPTION else CLOSE_DESCRIPTION,
                    onClick = back ?: onClose,
                    ground = false,
                )
            }
            AnimatedContent(
                title,
                transitionSpec = { motion.fadeThrough() },
                contentAlignment = Alignment.Center,
                label = "weave-sheet-title",
            ) { shown ->
                WeaveText(
                    shown,
                    Modifier.fillMaxWidth().weaveHeading(),
                    style = Weave.type.titleSmall,
                    maxLines = 1,
                    textAlign = TextAlign.Center,
                )
            }
            Box {
                WeaveVisible(action) { it() }
            }
        },
    ) { measurables, constraints ->
        val width = constraints.maxWidth
        val lead = measurables[0].measure(Constraints())
        val leadWidth = lead.width
        val actionCap = ((width - leadWidth - leadWidth - gapPx - gapPx) / 2).coerceAtLeast(leadWidth)
        val actionPlaceable = measurables[2].measure(Constraints(maxWidth = actionCap))
        val actionWidth = actionPlaceable.width
        val reserve = maxOf(actionWidth, leadWidth) + gapPx
        val titleWidth = (width - reserve - reserve).coerceAtLeast(0)
        val title = measurables[1].measure(Constraints.fixedWidth(titleWidth))
        val rowHeight = maxOf(touchMinPx, lead.height, title.height, actionPlaceable.height)
        layout(width, rowHeight) {
            lead.placeRelative(0, (rowHeight - lead.height) / 2)
            if (titleWidth > 0) title.placeRelative(reserve, (rowHeight - title.height) / 2)
            actionPlaceable.placeRelative(width - actionWidth, (rowHeight - actionPlaceable.height) / 2)
        }
    }
}

@Preview
@Composable
private fun WeaveSheetPreview() {
    WeavePreview { WeaveSheet(visible = true, onDismiss = {}, title = "Sort by") { WeaveText("Sheet content") } }
}
