package com.muthukumar.weave.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveMotion
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.components.internal.ignoreInputWhen

/**
 * An app's screens as a stack: shows the last entry of [stack] and moves between screens with the motion
 * that fits what happened to it:
 * - a screen was pushed, or popped: `Weave.motion.screenPush` (a few dp along the X axis with a fade; back is
 *   its exact reverse);
 * - the root changed, or the top was replaced by a sibling: `Weave.motion.crossDissolve` (nothing moves).
 *
 * Nothing zooms, and the page never empties between two screens.
 *
 * Every screen keeps its saved state while it is in the stack: its scroll position (`rememberLazyListState`,
 * `rememberScrollState`), text in fields, anything kept with `rememberSaveable`. Going back lands exactly
 * where the user left. A popped screen's state is dropped, so opening it again starts fresh. A screen for
 * which [keepState] is false starts fresh every time it is shown again (a form that should reset).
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
 * @param screen the content of one screen; give it an opaque ground (a [WeaveScaffold] does).
 */
@WeaveComponent(WeaveCategory.Navigation, since = "0.1.0")
@Composable
public fun <T : Any> WeaveScreens(
    stack: List<T>,
    modifier: Modifier = Modifier,
    onBack: (() -> Unit)? = null,
    keepState: (T) -> Boolean = { true },
    screen: @Composable (T) -> Unit,
) {
    val latest = rememberUpdatedState(stack)
    ScreenStack(stack, { latest.value }, modifier, onBack, keepState, screen)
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
    BackHandler(enabled = onBack != null && stack.size > 1) { onBack?.invoke() }
    val level = remember { ScreenLevel(stack) }
    level.follow(stack)
    // The ground behind the screens is the screens' own, so nothing but a screen is ever seen in the move.
    WeaveSurface(modifier, ground = Weave.colors.background) {
        AnimatedContent(
            stack,
            Modifier.fillMaxSize(),
            transitionSpec = { level.transition(motion) },
            contentKey = { it.size to it.lastOrNull() },
            label = "weave-screens",
        ) { s ->
            // A screen that was just covered is still there until the new one is opaque, but no longer takes taps:
            // a double tap on a row opens it once.
            WeaveSurface(Modifier.fillMaxSize().ignoreInputWhen(s) { live().let { s != it && s.size <= it.size } }, ground = Weave.colors.background) {
                s.lastOrNull()?.let { entry -> holder.SaveableStateProvider(screenKey(s.lastIndex, entry)) { screen(entry) } }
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
 * @param screen the content of one screen; give it an opaque ground (a [WeaveScaffold] does).
 */
@WeaveComponent(WeaveCategory.Navigation, since = "0.1.0")
@Composable
public fun <T : Any> WeaveScreens(
    state: WeaveScreensState<T>,
    modifier: Modifier = Modifier,
    keepState: (T) -> Boolean = { true },
    screen: @Composable (T) -> Unit,
) {
    ScreenStack(state.stack, { state.stack }, modifier, { state.pop() }, keepState, screen)
}

/** The saved-state key of the screen at [index]: the same entry at another depth is another screen. */
private fun screenKey(index: Int, entry: Any): String = "$index:${entry.hashCode()}:$entry"

@Preview
@Composable
private fun WeaveScreensPreview() {
    WeavePreview { WeaveScreens(listOf("Inbox", "Task")) { WeaveText(it) } }
}
