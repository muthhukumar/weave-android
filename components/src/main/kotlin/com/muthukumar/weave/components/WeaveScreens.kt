package com.muthukumar.weave.components

import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.SeekableTransitionState
import androidx.compose.animation.core.TargetBasedAnimation
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.rememberTransition
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.ProvidableCompositionLocal
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveMotion
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.components.internal.ignoreInputWhen
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * The [SharedTransitionScope] of the nearest [WeaveScreens], for shared bounds between its screens:
 * `with(LocalWeaveSharedTransitionScope.current!!) { Modifier.sharedBounds(rememberSharedContentState("card"), LocalWeaveAnimatedVisibilityScope.current!!) }`.
 * Null outside [WeaveScreens]; nested stacks see the inner one. A screen works without reading it.
 */
public val LocalWeaveSharedTransitionScope: ProvidableCompositionLocal<SharedTransitionScope?> =
    staticCompositionLocalOf { null }

/**
 * The [AnimatedVisibilityScope] of the screen being shown by the nearest [WeaveScreens], which
 * `Modifier.sharedBounds` needs beside [LocalWeaveSharedTransitionScope]. Null outside [WeaveScreens];
 * nested stacks see the inner one. A screen works without reading it.
 */
public val LocalWeaveAnimatedVisibilityScope: ProvidableCompositionLocal<AnimatedVisibilityScope?> =
    staticCompositionLocalOf { null }

/**
 * An app's screens as a stack: shows the last entry of [stack] and moves between screens with the motion
 * that fits what happened to it:
 * - a screen was pushed, or popped: `Weave.motion.screenPush` (both screens slide the full width together on
 *   one fixed eased curve, opaque; back is its exact reverse);
 * - the root changed, or the top was replaced by a sibling: `Weave.motion.crossDissolve` (nothing moves).
 *
 * Nothing zooms, and the page never empties between two screens.
 *
 * Every screen keeps its saved state while it is in the stack: its scroll position (`rememberLazyListState`,
 * `rememberScrollState`), text in fields, anything kept with `rememberSaveable`. Going back lands exactly
 * where the user left. A popped screen's state is dropped, so opening it again starts fresh. A screen for
 * which [keepState] is false starts fresh every time it is shown again (a form that should reset).
 *
 * With [predictiveBack] the system back gesture previews the pop under the finger: the previous screen lies
 * beneath with its own saved state, and both screens follow the reverse of `screenPush` (the top screen
 * sliding out to the end edge, the one below sliding in from the start edge), ignoring taps. Releasing completes
 * the pop from where the finger left it (one motion, no second run); cancelling springs back. On Android without
 * the gesture (3-button navigation) Back behaves as it always did. On `predictiveBack = false` it does too.
 *
 * Screens can read [LocalWeaveSharedTransitionScope] and [LocalWeaveAnimatedVisibilityScope] for shared
 * bounds; both are null outside, and a nested [WeaveScreens] gives its own screens the inner scopes.
 *
 * ```
 * var stack by rememberSaveable { mutableStateOf(listOf<Screen>(Screen.List)) }
 * WeaveScreens(stack, onBack = { stack = stack.dropLast(1) }) { screen ->
 *     when (screen) { Screen.List -> ListScreen(open = { stack = stack + Screen.Detail(it) }) … }
 * }
 * ```
 *
 * @param stack the screens, root first; its last entry is shown. Entries must be stable values (data classes, ids).
 * @param modifier applied to the area the screens fill.
 * @param onBack called on system back while more than one screen is open (pop the stack there).
 * @param keepState whether a screen keeps its state while it is covered; true for every screen by default.
 * @param predictiveBack true previews the pop during the system back gesture; false is the plain Back.
 * @param screen the content of one screen; give it an opaque ground (a [WeaveScaffold] does).
 */
@WeaveComponent(WeaveCategory.Navigation, since = "0.1.0")
@Composable
public fun <T : Any> WeaveScreens(
    stack: List<T>,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    keepState: (T) -> Boolean = { true },
    predictiveBack: Boolean = true,
    screen: @Composable (T) -> Unit,
) {
    val latest = rememberUpdatedState(stack)
    ScreenStack(stack, { latest.value }, modifier, onBack, keepState, predictiveBack, screen)
}

/**
 * Both [WeaveScreens]. [live] is the stack at the moment it is called, which a touch asks for: a second tap can come
 * before the push of the first one has been composed.
 */
@Composable
private fun <T : Any> ScreenStack(
    stack: List<T>,
    live: () -> List<T>,
    modifier: Modifier,
    onBack: (() -> Unit)?,
    keepState: (T) -> Boolean,
    predictiveBack: Boolean,
    screen: @Composable (T) -> Unit,
) {
    val motion = Weave.motion
    val holder = rememberSaveableStateHolder()
    // Popped screens forget their state; covered screens that should not keep it forget it too.
    val previous = remember { mutableListOf<T>().apply { addAll(stack) } }
    val keep by rememberUpdatedState(keepState)
    SideEffect {
        previous.forEachIndexed { i, entry ->
            val popped = i >= stack.size || stack[i] != entry
            val covered = !popped && i < stack.lastIndex && !keep(entry)
            if (popped || covered) holder.removeState(screenKey(i, entry))
        }
        previous.clear()
        previous.addAll(stack)
    }
    val level = remember { ScreenLevel(stack) }
    level.follow(stack)
    // The ground behind the screens is the screens' own, so nothing but a screen is ever seen in the move.
    WeaveSurface(modifier, ground = Weave.colors.background) {
        SharedTransitionLayout(Modifier.fillMaxSize()) {
            val shared = this
            if (predictiveBack) {
                val seekable = remember { SeekableTransitionState(stack) }
                val transition = rememberTransition(seekable, "weave-screens")
                val scope = rememberCoroutineScope()
                val stackNow by rememberUpdatedState(stack)
                val onBackNow by rememberUpdatedState(onBack)
                // The stack a gesture is previewing, until it is popped or the top screen is back.
                var preview by remember { mutableStateOf<List<T>?>(null) }
                var gestureActive by remember { mutableStateOf(false) }
                // A gesture whose stack was changed from outside stops listening at once.
                var gestureToken by remember { mutableIntStateOf(0) }
                // Bumped whenever a new preview animation starts or is interrupted, so an old frame loop stops seeking.
                val previewAnimation = remember { PreviewAnimation() }

                // Seeks the transition directly: the finger's progress is applied as it arrives, with no extra
                // stage queued behind it. A gesture's first frame waits for composition inside seekTo; later frames
                // only move the fraction. Returns false if another gesture or stack took over meanwhile.
                suspend fun animatePreview(to: Float, target: List<T>): Boolean {
                    val version = previewAnimation.next()
                    val from = seekable.fraction
                    if (from == to) {
                        seekable.seekTo(to, target)
                        return true
                    }
                    val animation = TargetBasedAnimation(
                        motion.snappy<Float>(),
                        Float.VectorConverter,
                        from,
                        to,
                        Float.VectorConverter.convertToVector(0f),
                    )
                    val startNanos = withFrameNanos { it }
                    var elapsed = 0L
                    while (true) {
                        val now = withFrameNanos { it }
                        elapsed = (now - startNanos).coerceIn(0L, animation.durationNanos)
                        if (previewAnimation.version != version) return false
                        seekable.seekTo(animation.getValueFromNanos(elapsed).coerceIn(0f, 1f), target)
                        if (elapsed >= animation.durationNanos) break
                    }
                    return previewAnimation.version == version
                }

                // Back to the top screen; then the covered one leaves, so that nothing of it runs on or takes the next Back.
                // A new gesture or a new stack stops this half way and goes on from there.
                suspend fun settleBack() {
                    val target = preview ?: return
                    if (!animatePreview(0f, target)) return
                    preview = null
                    seekable.snapTo(stackNow)
                }

                var rest by remember { mutableStateOf(stack) }
                LaunchedEffect(stack) {
                    val target = preview
                    val before = rest
                    rest = stack
                    when {
                        target == null -> seekable.animateTo(stack)
                        stack == target -> {
                            // The pop arrived, now or late: finish the picture the finger left...
                            if (animatePreview(1f, target)) {
                                // ...and snap the transition there, which lets the popped screen leave.
                                preview = null
                                seekable.snapTo(stack)
                            }
                        }
                        else -> {
                            // A push or a new root while a gesture was previewing: drop the preview and move to the new stack from rest.
                            previewAnimation.next()
                            gestureToken++
                            gestureActive = false
                            preview = null
                            seekable.snapTo(before)
                            seekable.animateTo(stack)
                        }
                    }
                }

                PredictiveBackHandler(enabled = onBack != null && stack.size > 1) { events ->
                    val token = gestureToken
                    val start = live()
                    // A gesture after an unfinished one starts from the stack at rest, not from the old picture.
                    val next = start.dropLast(1)
                    previewAnimation.next()
                    if (preview != null && preview != next) {
                        seekable.snapTo(start)
                        preview = null
                    }
                    gestureActive = true
                    var sawProgress = false
                    try {
                        events.collect { event ->
                            if (token != gestureToken) return@collect
                            if (!sawProgress) {
                                sawProgress = true
                                // The preview is the stack below the top, exactly the picture screenPush(forward = false) draws.
                                preview = next
                            }
                            seekable.seekTo(event.progress, next)
                        }
                        gestureActive = false
                        if (token != gestureToken) return@PredictiveBackHandler
                        onBackNow?.invoke()
                        if (sawProgress) {
                            scope.launch {
                                // The caller may pop late; give it the time the pop motion itself would take.
                                val changed = withTimeoutOrNull(springMillis(motion.gentle())) {
                                    snapshotFlow { stackNow }.first { it != start }
                                }
                                // Refused or never answered: the top screen comes back. An accepted pop is finished by
                                // the stack change itself, so the picture never jumps back to the start.
                                if (changed == null && preview != null) settleBack()
                            }
                        }
                    } catch (e: CancellationException) {
                        gestureActive = false
                        if (sawProgress && token == gestureToken) scope.launch { settleBack() }
                        throw e
                    }
                }

                transition.AnimatedContent(
                    Modifier.fillMaxSize(),
                    transitionSpec = {
                        val back = targetState.size < initialState.size && targetState.firstOrNull() == initialState.firstOrNull()
                        val forward = targetState.size > initialState.size && targetState.firstOrNull() == initialState.firstOrNull()
                        val jump = !back && !forward
                        val transform = when {
                            jump -> motion.crossDissolve()
                            forward -> motion.screenPush(forward = true)
                            else -> motion.screenPush(forward = false)
                        }
                        // The moving screen stays on top: the opened one above, the closing one above the revealed one.
                        transform.apply { targetContentZIndex = level.depth + if (back) -1f else 1f }
                    },
                    contentKey = { it.size to it.lastOrNull() },
                ) { s ->
                    val visibility = this
                    WeaveSurface(
                        Modifier.fillMaxSize()
                            .ignoreInputWhen(gestureActive) { gestureActive }
                            .ignoreInputWhen(s) { live().let { s != it && s.size <= it.size } },
                        ground = Weave.colors.background,
                    ) {
                        CompositionLocalProvider(
                            LocalWeaveSharedTransitionScope provides shared,
                            LocalWeaveAnimatedVisibilityScope provides visibility,
                        ) {
                            s.lastOrNull()?.let { entry ->
                                holder.SaveableStateProvider(screenKey(s.lastIndex, entry)) { screen(entry) }
                            }
                        }
                    }
                }
            } else {
                BackHandler(enabled = onBack != null && stack.size > 1) { onBack?.invoke() }
                AnimatedContent(
                    stack,
                    Modifier.fillMaxSize(),
                    transitionSpec = { level.transition(motion) },
                    contentKey = { it.size to it.lastOrNull() },
                    label = "weave-screens",
                ) { s ->
                    val visibility = this
                    WeaveSurface(
                        Modifier.fillMaxSize()
                            .ignoreInputWhen(s) { live().let { s != it && s.size <= it.size } },
                        ground = Weave.colors.background,
                    ) {
                        CompositionLocalProvider(
                            LocalWeaveSharedTransitionScope provides shared,
                            LocalWeaveAnimatedVisibilityScope provides visibility,
                        ) {
                            s.lastOrNull()?.let { entry ->
                                holder.SaveableStateProvider(screenKey(s.lastIndex, entry)) { screen(entry) }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * What the last change of a [WeaveScreens] stack was, and how high the shown screen lies. An opened screen is
 * drawn one level above the screen it covers and a revealed one a level below the screen it comes out from
 * under, so the moving screen is always on top.
 */
private class ScreenLevel(private var shown: List<Any>) {
    private enum class Move { Push, Pop, Jump }

    private var move = Move.Push
    private var z = 0f

    /** The level the shown screen lies at. A preview pop goes one below it. */
    val depth: Float get() = z

    /** Call on every composition, before the transition reads [transition]. */
    fun follow(next: List<Any>) {
        if (next.size == shown.size && next.lastOrNull() == shown.lastOrNull()) return
        move = when {
            next.firstOrNull() != shown.firstOrNull() || next.size == shown.size -> Move.Jump
            next.size > shown.size -> Move.Push
            else -> Move.Pop
        }
        z += if (move == Move.Pop) -1f else 1f
        shown = next
    }

    fun transition(motion: WeaveMotion): ContentTransform = when (move) {
        Move.Push -> motion.screenPush(forward = true)
        Move.Pop -> motion.screenPush(forward = false)
        Move.Jump -> motion.crossDissolve()
    }.apply { targetContentZIndex = z }
}

/** The version of the preview's frame loop; a new version stops an older loop from seeking. */
private class PreviewAnimation {
    var version: Int = 0

    fun next(): Int {
        version++
        return version
    }
}

/** How long a spring takes to settle from 0 to 1, in milliseconds: the wait a late pop gets. */
private fun springMillis(spec: FiniteAnimationSpec<Float>): Long {
    val zero = Float.VectorConverter.convertToVector(0f)
    val one = Float.VectorConverter.convertToVector(1f)
    return (spec.vectorize(Float.VectorConverter).getDurationNanos(zero, one, zero) / 1_000_000L).coerceAtLeast(0L)
}

/**
 * [WeaveScreens] driven by a [WeaveScreensState]: system back pops it, and the stack survives rotation when
 * its routes can be saved (see [rememberWeaveScreensState]).
 *
 * ```
 * val screens = rememberWeaveScreensState<Screen>(Screen.List)
 * WeaveScreens(screens) { screen ->
 *     when (screen) { Screen.List -> ListScreen(open = { screens.push(Screen.Detail(it)) }) … }
 * }
 * ```
 *
 * @param state the back stack.
 * @param modifier applied to the area the screens fill.
 * @param keepState whether a screen keeps its state while it is covered; true for every screen by default.
 * @param predictiveBack true previews the pop during the system back gesture; false is the plain Back.
 * @param screen the content of one screen; give it an opaque ground (a [WeaveScaffold] does).
 */
@WeaveComponent(WeaveCategory.Navigation, since = "0.1.0")
@Composable
public fun <T : Any> WeaveScreens(
    state: WeaveScreensState<T>,
    modifier: Modifier = Modifier,
    keepState: (T) -> Boolean = { true },
    predictiveBack: Boolean = true,
    screen: @Composable (T) -> Unit,
) {
    ScreenStack(state.stack, { state.stack }, modifier, { state.pop() }, keepState, predictiveBack, screen)
}

/** The saved-state key of the screen at [index]: the same entry at another depth is another screen. */
private fun screenKey(index: Int, entry: Any): String = "$index:${entry.hashCode()}:$entry"

@Preview
@Composable
private fun WeaveScreensPreview() {
    WeavePreview { WeaveScreens(listOf("Inbox", "Task")) { WeaveText(it) } }
}
