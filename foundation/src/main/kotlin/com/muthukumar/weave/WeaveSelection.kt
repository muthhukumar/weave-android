package com.muthukumar.weave

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.graphics.Color

/**
 * Single-owner selection for a one-of-many set (radio list, segmented control, tabs, nav bar, menu, a
 * single-choice chip row): exactly one item is selected, and while the selection moves the old item clears
 * before the new one lights, so two items never look selected at once.
 *
 * One progress `p` runs 0 → 1 on `Weave.motion.color()`. The old item's share falls 1 → 0 over
 * `p ∈ [0, 0.4]`; the new item's rises 0 → 1 over `p ∈ [0.35, 1]`. Both are under 0.13 in the short
 * overlap. Switching again mid-move (A → B → C) continues from what is on screen: the item that is more
 * visible fades out from where it is, the other (under 0.13 by construction) clears, and only C ends
 * selected.
 *
 * A selection that arrives in the first two frames after creation (items that register themselves when a menu
 * opens) appears at once: there is nothing on screen to hand over from. Colours read from it are already
 * animated, so draw them inside `LocalWeaveColorDriven provides true`.
 *
 * ```
 * val selection = rememberWeaveSelection(selectedTab)
 * tabs.forEach { tab -> WeaveText(tab.title, color = selection.color(tab, on = c.accentText, off = c.textSecondary)) }
 * ```
 */
@Stable
public class WeaveSelection<K> internal constructor(initial: K?) {
    private var incoming by mutableStateOf(initial)
    private var outgoing by mutableStateOf<K?>(null)
    private val progress = Animatable(1f)

    /** False for the first frames after creation: a selection registered then (a menu opening) appears at once. */
    internal var settled = false

    /** The selected key (the one becoming or being selected). */
    public val selected: K? get() = incoming

    /** How selected [key] looks right now, 0..1. */
    public fun fraction(key: K): Float {
        val p = progress.value
        return when (key) {
            incoming -> incomingShare(p)
            outgoing -> outgoingShare(p)
            else -> 0f
        }
    }

    /** [key]'s colour: [off] → [on] by its [fraction], with the alpha-0 rule (a transparent [off] fades [on]'s alpha). */
    public fun color(key: K, on: Color, off: Color): Color = lerpWeaveColor(off, on, fraction(key))

    /** Moves the selection to [key] on [spec], continuing from what is on screen if a move is under way. */
    internal suspend fun moveTo(key: K?, spec: FiniteAnimationSpec<Float>) {
        if (key == incoming) return
        if (!settled) {
            outgoing = null
            incoming = key
            progress.snapTo(1f)
            return
        }
        val shares = listOfNotNull(incoming, outgoing).distinct().filter { it != key }.associateWith { fraction(it) }
        val leaving = shares.maxByOrNull { it.value }
        val stayingShare = if (key == null) 0f else fraction(key)
        // Start where the leaving item keeps its share and the arriving one keeps its own (never a jump up).
        val fromLeaving = OUT_END * (1f - (leaving?.value ?: 0f))
        val fromArriving = if (stayingShare > 0f) IN_START + (1f - IN_START) * stayingShare else 0f
        outgoing = leaving?.key
        incoming = key
        progress.snapTo(maxOf(fromLeaving, fromArriving).coerceIn(0f, 1f))
        progress.animateTo(1f, spec)
        outgoing = null
    }

    internal companion object {
        const val OUT_END = 0.4f
        const val IN_START = 0.35f

        fun outgoingShare(p: Float): Float = (1f - p / OUT_END).coerceIn(0f, 1f)
        fun incomingShare(p: Float): Float = ((p - IN_START) / (1f - IN_START)).coerceIn(0f, 1f)
    }
}

/**
 * Remembers the single-owner selection of a one-of-many set; pass the selected key on every composition
 * (null for none). See [WeaveSelection].
 */
@Composable
public fun <K> rememberWeaveSelection(selected: K?): WeaveSelection<K> {
    val selection = remember { WeaveSelection(selected) }
    val spec = Weave.motion.color<Float>()
    LaunchedEffect(selection) {
        withFrameNanos { }
        withFrameNanos { }
        selection.settled = true
    }
    LaunchedEffect(selected) { selection.moveTo(selected, spec) }
    return selection
}
