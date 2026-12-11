package com.muthukumar.weave

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.key
import androidx.compose.runtime.remember

private class Shown<T>(val key: Any, var item: T, val state: MutableTransitionState<Boolean>)

/** What [WeaveForEach] keeps between compositions. */
private class ForEachState<T> {
    val shown = mutableListOf<Shown<T>>()

    /** False until the first composition: items present from the start are shown at once, not expanded in. */
    var started = false
}

/**
 * A `forEach` for non-lazy layouts (`Column`, `Row`, `FlowRow`) where children arrive and leave with
 * motion: a new item expands in, a removed one collapses out before it is dropped. Items already there
 * when it is first composed (a screen opening, a lazy-list item scrolling into view) appear at once:
 * only changes animate, so content never grows under the user's finger. Use it instead of
 * `items.forEach { }` in composables (lint flags plain loops, because their children pop in and out).
 *
 * ```
 * Column { WeaveForEach(options, key = { it.id }) { option -> OptionRow(option) } }
 * ```
 *
 * @param items the current items.
 * @param key a stable, unique id per item.
 * @param content one item's UI.
 */
@Composable
public fun <T> WeaveForEach(items: List<T>, key: (T) -> Any, content: @Composable (T) -> Unit) {
    val motion = Weave.motion
    // A plain list: it changes only here, and the transition states it holds drive recomposition.
    val holder = remember { ForEachState<T>() }
    val shown = holder.shown
    reconcile(shown, items, key, animateNew = holder.started)
    holder.started = true
    for (entry in shown.toList()) {
        key(entry.key) {
            val reveal = motion.expandCollapse()
            AnimatedVisibility(entry.state, enter = reveal.enter, exit = reveal.exit) { content(entry.item) }
        }
        // Drop an item once its exit has finished.
        if (!entry.state.targetState && entry.state.isIdle && !entry.state.currentState) shown.remove(entry)
    }
}

/**
 * Brings [shown] in line with [items]: current items in their order (new ones start hidden and animate
 * in when [animateNew], else start shown), removed ones kept where they were, animating out.
 */
private fun <T> reconcile(shown: MutableList<Shown<T>>, items: List<T>, key: (T) -> Any, animateNew: Boolean) {
    val byKey = shown.associateBy { it.key }
    val keys = items.map(key)
    val next = items.mapIndexed { i, item ->
        byKey[keys[i]]?.also { it.item = item; it.state.targetState = true }
            ?: Shown(keys[i], item, MutableTransitionState(!animateNew).apply { targetState = true })
    }.toMutableList()
    val current = keys.toSet()
    shown.forEachIndexed { i, old ->
        if (old.key !in current) {
            old.state.targetState = false
            next.add(minOf(i, next.size), old)
        }
    }
    if (next.map { it.key } != shown.map { it.key }) {
        shown.clear()
        shown.addAll(next)
    }
}
