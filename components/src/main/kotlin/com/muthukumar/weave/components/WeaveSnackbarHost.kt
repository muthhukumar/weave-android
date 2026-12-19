package com.muthukumar.weave.components

import android.os.Build
import android.view.accessibility.AccessibilityManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveA11yAction
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveChanged
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveRealTimeMotion
import com.muthukumar.weave.weaveA11yActions
import kotlin.coroutines.resume
import kotlin.math.abs
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

/** What happened to a snackbar shown with [WeaveSnackbarHostState.show]. */
public enum class WeaveSnackbarResult { Dismissed, ActionPerformed }

/**
 * How long a snackbar stays. [Auto] follows what the snackbar offers: a short stay on its own, long enough to reach
 * an action when there is one.
 */
public enum class WeaveSnackbarDuration {
    /** `Weave.timing.snackbarShort`, or `snackbarLong` when the snackbar has an action. */
    Auto,

    /** `Weave.timing.snackbarShort`: a glance is enough. */
    Short,

    /** `Weave.timing.snackbarLong`: there is something to read and answer. */
    Long,

    /** Until the action is tapped or the snackbar is swiped away. */
    Indefinite,
}

/**
 * Shows one snackbar at a time in a [WeaveSnackbarHost]. Call [show] from a coroutine:
 * `if (state.show("Task deleted", "Undo") == WeaveSnackbarResult.ActionPerformed) restore()`.
 *
 * [show] suspends until its snackbar ends and returns why; a newer snackbar replaces a showing one, whose caller
 * gets [WeaveSnackbarResult.Dismissed] at once, and a cancelled caller takes its own snackbar away. The host stops
 * the countdown while a finger is down on the snackbar or a control in it holds keyboard focus, and carries on with
 * the time that was left.
 */
@Stable
public class WeaveSnackbarHostState {
    /** One snackbar's request. Its fields never change once it is shown; only the continuation it ends with does. */
    @Stable
    internal class Shown(
        /** Distinguishes two snackbars with the same words, so each one is announced and animated as new. */
        val id: Long,
        val message: String,
        val actionLabel: String?,
        val tone: WeaveTone,
        val icon: ImageVector?,
        val duration: WeaveSnackbarDuration,
        val countdown: Boolean,
        val continuation: CancellableContinuation<WeaveSnackbarResult>,
    ) {
        /** How long this snackbar stays, or null when only the action or a swipe ends it. */
        fun totalMillis(accessibility: AccessibilityManager?): Long? {
            val base = when (duration) {
                WeaveSnackbarDuration.Auto ->
                    if (actionLabel == null) Weave.timing.snackbarShort else Weave.timing.snackbarLong
                WeaveSnackbarDuration.Short -> Weave.timing.snackbarShort
                WeaveSnackbarDuration.Long -> Weave.timing.snackbarLong
                WeaveSnackbarDuration.Indefinite -> return null
            }
            // Android knows how long this person needs to read or to act (their "time to take action" setting, or their
            // screen reader's): use its answer, so nobody is raced by the clock. Without either it is [base].
            if (accessibility == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return base
            val content = AccessibilityManager.FLAG_CONTENT_TEXT or (if (actionLabel != null) AccessibilityManager.FLAG_CONTENT_CONTROLS else 0)
            return accessibility.getRecommendedTimeoutMillis(base.toInt(), content).toLong()
        }
    }

    private var nextId = 0L

    /** How many hosts show this state: 0 while the screen with the host is away. */
    internal var hosts: Int by mutableIntStateOf(0)

    internal var current: Shown? by mutableStateOf(null)
        private set

    /**
     * Shows [message] (and an action) until it times out, is acted on, is swiped away, or the next one replaces it.
     *
     * @param message what just happened ("Task deleted").
     * @param actionLabel an optional action, shown with its own button.
     * @param tone the colour of the leading icon; [WeaveTone.Neutral] keeps the snackbar's own ink.
     * @param icon an optional leading icon from `Weave.icons`.
     * @param duration how long it stays; [WeaveSnackbarDuration.Auto] follows the action.
     * @param countdown true draws the hairline that shows the time left.
     */
    public suspend fun show(
        message: String,
        actionLabel: String? = null,
        tone: WeaveTone = WeaveTone.Neutral,
        icon: ImageVector? = null,
        duration: WeaveSnackbarDuration = WeaveSnackbarDuration.Auto,
        countdown: Boolean = false,
    ): WeaveSnackbarResult {
        current?.let { if (it.continuation.isActive) it.continuation.resume(WeaveSnackbarResult.Dismissed) }
        var mine: Shown? = null
        return try {
            coroutineScope {
                var unhosted: Job? = null
                val result = suspendCancellableCoroutine { continuation ->
                    val shown = Shown(nextId++, message, actionLabel, tone, icon, duration, countdown, continuation)
                    mine = shown
                    current = shown
                    // The host runs the clock, and can pause it. While no host is on the screen nobody does, and a
                    // caller waiting to delete for good would wait for ever: then the plain time runs here.
                    val plain = shown.totalMillis(null) ?: return@suspendCancellableCoroutine
                    unhosted = launch {
                        snapshotFlow { hosts > 0 }.collectLatest { hosted ->
                            if (!hosted) {
                                delay(plain)
                                dismiss(shown)
                            }
                        }
                    }
                }
                unhosted?.cancel()
                result
            }
        } finally {
            if (current === mine) current = null
        }
    }

    internal fun act(shown: Shown) {
        if (shown.continuation.isActive) shown.continuation.resume(WeaveSnackbarResult.ActionPerformed)
    }

    internal fun dismiss(shown: Shown) {
        if (shown.continuation.isActive) shown.continuation.resume(WeaveSnackbarResult.Dismissed)
    }
}

/**
 * Where snackbars appear, usually at the bottom of a [WeaveScaffold]. Each slides up and out, and the newest replaces
 * the one showing.
 *
 * A snackbar can be swiped sideways away (or dismissed from a screen reader's actions menu), and its time stops
 * while a finger rests on it or a control in it holds keyboard focus. `Indefinite` snackbars never time out.
 *
 * @param state the host state; show snackbars with `state.show(…)`.
 * @param modifier applied to the host.
 */
@WeaveComponent(WeaveCategory.Feedback, since = "0.1.0", keywords = ["snackbar", "toast", "host", "undo", "dismiss"])
@WeaveChanged("0.2.0", "Adds tone, icon, duration and countdown, a paused timer and a sideways swipe to dismiss")
@Composable
public fun WeaveSnackbarHost(state: WeaveSnackbarHostState, modifier: Modifier = Modifier) {
    val motion = Weave.motion
    DisposableEffect(state) {
        state.hosts++
        onDispose { state.hosts-- }
    }
    AnimatedContent(
        targetState = state.current,
        modifier = modifier,
        transitionSpec = { motion.fadeThrough() },
        label = "weave-snackbar",
    ) { shown ->
        if (shown != null) WeaveSnackbarSlot(state, shown)
    }
}

/**
 * One snackbar with the behaviour only a host can have: its countdown and its pause, and the sideways swipe that
 * ends it. Everything else is [WeaveSnackbar]'s.
 */
@Composable
private fun WeaveSnackbarSlot(state: WeaveSnackbarHostState, shown: WeaveSnackbarHostState.Shown) {
    val motion = Weave.motion
    val haptics = Weave.haptics
    val context = LocalContext.current
    val accessibility = remember(context) { context.getSystemService(AccessibilityManager::class.java) }
    val screenReader = accessibility?.isTouchExplorationEnabled == true
    val total = remember(shown, screenReader) { shown.totalMillis(accessibility) }
    // The remaining time, and the countdown line is this value over the whole, read while drawing, so the two can
    // never drift apart: pausing freezes both. The countdown runs in real time even with animations off.
    val remaining = remember(shown) { Animatable((total ?: 0L).toFloat()) }
    var held by remember(shown) { mutableStateOf(false) }
    var focused by remember(shown) { mutableStateOf(false) }
    val paused = held || focused
    val scope = rememberCoroutineScope()
    LaunchedEffect(shown, paused, total) {
        if (total == null || paused) return@LaunchedEffect
        val left = remaining.value
        if (left <= 0f) {
            state.dismiss(shown)
            return@LaunchedEffect
        }
        runSnackbarCountdown(remaining, motion.countdown(left.toLong()))
        state.dismiss(shown)
    }
    var width by remember(shown) { mutableIntStateOf(0) }
    val offset = remember(shown) { Animatable(0f) }
    val rise = remember(shown) { Animatable(if (motion.reduced) 0f else 1f) }
    LaunchedEffect(shown) {
        if (!motion.reduced) rise.animateTo(0f, motion.gentle())
    }
    val risePx = with(LocalDensity.current) { Weave.space.space4.toPx() }
    Box(Modifier.padding(Weave.space.space4)) {
        Box(
            Modifier
                .onSizeChanged { width = it.width }
                .graphicsLayer {
                    translationX = offset.value
                    // It rises 16dp as it arrives; the crossfade handles opacity.
                    translationY = rise.value * risePx
                    // It fades as it leaves the row, so a swipe reads as gone before it has travelled its width.
                    alpha = 1f - (abs(offset.value) / width.coerceAtLeast(1)).coerceIn(0f, 1f)
                }
                .pointerInput(shown) {
                    awaitPointerEventScope {
                        while (true) {
                            val down = awaitPointerEvent(PointerEventPass.Initial).changes.any { it.pressed }
                            if (down != held) held = down
                        }
                    }
                }
                .onFocusChanged { focused = it.hasFocus }
                .draggable(
                    state = rememberDraggableState { delta ->
                        // At once, not queued: a step running after the finger lifts would cancel the glide back.
                        scope.launch(start = CoroutineStart.UNDISPATCHED) { offset.snapTo(offset.value + delta) }
                    },
                    orientation = Orientation.Horizontal,
                    onDragStopped = { velocity ->
                        val dismissPx = width * Weave.metrics.sheetDismissDistance
                        // A fling decides, and only in the direction it was pulled: flung back, it stays.
                        val flung = abs(velocity) > dismissPx * 4
                        val away = velocity * offset.value > 0f
                        if (if (flung) away else abs(offset.value) > dismissPx) {
                            haptics.gestureEnd()
                            scope.launch {
                                val out = if (offset.value < 0f) -width.toFloat() else width.toFloat()
                                offset.animateTo(out, motion.gentle())
                                state.dismiss(shown)
                            }
                        } else {
                            scope.launch { offset.animateTo(0f, motion.snappy()) }
                        }
                    },
                ),
        ) {
            WeaveSnackbar(
                message = shown.message,
                modifier = Modifier
                    .weaveA11yActions(listOf(WeaveA11yAction("Dismiss") { state.dismiss(shown) })),
                actionLabel = shown.actionLabel,
                onAction = { state.act(shown) },
                tone = shown.tone,
                icon = shown.icon,
                countdownProgress = if (shown.countdown && total != null) {
                    { (remaining.value / total).coerceIn(0f, 1f) }
                } else {
                    null
                },
            )
        }
    }
}

/**
 * Plays a snackbar's countdown in real time, whatever the system's animation scale says. A snackbar's time is
 * information, not decoration: with animations switched off the line must still show the time that is left and the
 * snackbar must still stay its whole time, so the one countdown a message runs opts out through
 * [WeaveRealTimeMotion] (the foundation's own rule for a countdown).
 *
 * @param remaining the time left in milliseconds, counted down to zero.
 * @param spec the countdown's spec, from `Weave.motion.countdown`.
 */
internal suspend fun runSnackbarCountdown(remaining: Animatable<Float, AnimationVector1D>, spec: FiniteAnimationSpec<Float>) {
    withContext(WeaveRealTimeMotion) { remaining.animateTo(0f, spec) }
}

@Preview
@Composable
private fun WeaveSnackbarHostPreview() {
    WeavePreview { WeaveSnackbarHost(remember { WeaveSnackbarHostState() }) }
}
