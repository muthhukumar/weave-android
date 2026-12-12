package com.muthukumar.weave.components

import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.SaverScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue

/**
 * The back stack of a [WeaveScreens]: the root screen first, the visible screen last. Create it with
 * [rememberWeaveScreensState]; [push] opens a screen, [pop] goes back,
 * [reset] starts over at another root.
 */
@Stable
public class WeaveScreensState<T : Any> internal constructor(initial: List<T>) {
    /** The screens, root first; the last is shown. */
    public var stack: List<T> by mutableStateOf(initial)
        private set

    /** The screen on top. */
    public val current: T get() = stack.last()

    /** Opens [screen] on top. */
    public fun push(screen: T) {
        stack = stack + screen
    }

    /** Closes the top screen; false (and nothing changes) at the root. */
    public fun pop(): Boolean {
        if (stack.size <= 1) return false
        stack = stack.dropLast(1)
        return true
    }

    /**
     * Starts over at [root]: signed in or out, another account, onboarding finished. Every open screen closes and
     * `WeaveScreens` dissolves to the new root, because there is nothing to go back to.
     */
    public fun reset(root: T) {
        stack = listOf(root)
    }
}

/**
 * Remembers a [WeaveScreensState] starting at [root] that survives rotation and process death when it can.
 *
 * - Routes Android can put in a Bundle (`@Parcelize` classes, `Serializable`, strings, numbers) are saved as
 *   they are.
 * - Any other route type (a plain `sealed interface`, a `data object`): pass a [saver] that turns a route into
 *   something Bundle-safe and back (`Saver(save = { it.id }, restore = { Route.from(it) })`).
 * - Without either, nothing crashes: the stack lives in memory only, resets to [root] when the activity is
 *   recreated, and a warning is logged once.
 *
 * @param root the first screen; it can't be popped.
 * @param saver turns one route into a Bundle-safe value and back; null saves routes as they are when possible.
 */
@Composable
public fun <T : Any> rememberWeaveScreensState(root: T, saver: Saver<T, out Any>? = null): WeaveScreensState<T> =
    rememberSaveable(saver = stackSaver(saver)) { WeaveScreensState(listOf(root)) }

@Suppress("UNCHECKED_CAST")
private fun <T : Any> stackSaver(route: Saver<T, out Any>?): Saver<WeaveScreensState<T>, Any> = Saver(
    save = { state ->
        val saved = state.stack.map { entry -> if (route == null) entry else with(route as Saver<T, Any>) { save(entry) } }
        if (saved.all { it != null && canBeSaved(it) }) {
            ArrayList(saved)
        } else {
            warnOnce(state.stack.first { e -> !canBeSavedRoute(e, route) }::class.java.name)
            null
        }
    },
    restore = { saved ->
        val entries = (saved as List<Any>).map { if (route == null) it as T else (route as Saver<T, Any>).restore(it) as T }
        WeaveScreensState(entries)
    },
)

private fun <T : Any> SaverScope.canBeSavedRoute(entry: T, route: Saver<T, out Any>?): Boolean {
    @Suppress("UNCHECKED_CAST")
    val saved = if (route == null) entry else with(route as Saver<T, Any>) { save(entry) }
    return saved != null && canBeSaved(saved)
}

private var warned = false

private fun warnOnce(type: String) {
    if (warned) return
    warned = true
    Log.w(
        "WeaveScreens",
        "Route $type can't be saved in a Bundle, so the screen stack resets to its root when the activity is recreated. " +
            "Make routes @Parcelize or Serializable, or pass saver = to rememberWeaveScreensState.",
    )
}
