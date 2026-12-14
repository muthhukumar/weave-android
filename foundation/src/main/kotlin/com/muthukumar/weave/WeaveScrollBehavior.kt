package com.muthukumar.weave

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.animate
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Velocity

/**
 * What the scrolling content tells a top bar, a bottom bar or a FAB about its scroll: how far the large title
 * has collapsed, whether the content is under the bar, and how far a hide-on-scroll bar has slid away.
 *
 * Apps attach it once to the scrolling content and pass the same instance to the bars:
 *
 * ```kotlin
 * val scroll = rememberWeaveScrollBehavior(collapsible = true, hideOnScroll = true)
 * Column(Modifier.nestedScroll(scroll.nestedScrollConnection)) {
 *     WeaveTopBar("Inbox", largeTitle = true, scrollBehavior = scroll)   // reads collapsedFraction
 *     LazyColumn(Modifier.weight(1f)) { … }
 * }
 * ```
 *
 * **Read the fractions while laying out or drawing**, in `Modifier.layout`, `Modifier.graphicsLayer` or a
 * `drawBehind` block: they change with every scroll pixel, and reading them in composition would recompose the
 * bar for each one. [scrolledUnder] is the exception — it flips once when the content starts or stops passing
 * under the bar — and is a plain state read.
 *
 * **What it takes from the scroll.** While a hidden bar is sliding back in, the scroll that brings it back is
 * consumed, so the content does not also move: the connection consumes exactly what moves the bar and never
 * more than it was offered. Everything else is passed on untouched, and the scroll offset it keeps is only ever
 * used for the fractions, never to move content.
 *
 * **When it settles.** A fling that ends while a hide-on-scroll bar is half hidden settles to the nearer end
 * (shown or hidden) on `Weave.motion.gentle()`, or at once under reduce motion. The collapsed fraction is a
 * position, not a state: it follows the content and stays where the content is.
 *
 * **When it expands.** The collapsed title comes back only when the content reaches the very top, the way a
 * pinned large title behaves: scrolling up with content still above the top does not half-open it.
 *
 * The state survives recomposition and rotation.
 */
@Stable
public class WeaveScrollBehavior internal constructor(
    private val collapsible: Boolean,
    private val hideOnScroll: Boolean,
    private val settleSpec: FiniteAnimationSpec<Float>,
    defaultDistancePx: Float,
) {
    /** How far the content scrolls from the top before a large title is fully collapsed, in pixels. */
    internal var collapseDistance: Float = defaultDistancePx

    /** How far the content scrolls down before a hide-on-scroll bar is fully hidden, in pixels. */
    internal var hideDistance: Float = defaultDistancePx

    /** The content scrolled down from the top, in pixels; never negative, so the top is 0. */
    private var offset: Float by mutableFloatStateOf(0f)
    private var hidden: Float by mutableFloatStateOf(0f)
    private var collapsed: Float by mutableFloatStateOf(0f)
    private var under: Boolean by mutableStateOf(false)

    /** 0 while a large title is fully shown, 1 when the compact bar is all that is left. Read while drawing. */
    public val collapsedFraction: Float get() = if (collapsible) collapsed else 0f

    /** True while content is scrolled under the top bar; the bar's ground changes on it. */
    public val scrolledUnder: Boolean get() = under

    /** 0 while a hide-on-scroll bar is shown, 1 when it is fully away. Read while laying out or drawing. */
    public val hiddenFraction: Float get() = if (hideOnScroll) hidden else 0f

    /**
     * Attach to the scrolling content with `Modifier.nestedScroll(behavior.nestedScrollConnection)`. One instance
     * per screen, shared by every bar that follows the scroll.
     */
    public val nestedScrollConnection: NestedScrollConnection = object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            // Scrolling up with a hidden bar: the bar comes back first, then the content moves.
            if (!hideOnScroll || available.y >= 0f || hidden <= 0f) return Offset.Zero
            val reveal = minOf(-available.y, hidden * hideDistance)
            hidden = (hidden - reveal / hideDistance).coerceIn(0f, 1f)
            return Offset(0f, -reveal)
        }

        override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
            record(consumed.y)
            return Offset.Zero
        }

        override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
            settle()
            return Velocity.Zero
        }
    }

    /** One step of content scroll: [delta] is what the content moved, positive when scrolling down. */
    private fun record(delta: Float) {
        if (delta == 0f) return
        offset = (offset + delta).coerceAtLeast(0f)
        under = offset > 0f
        if (collapsible) {
            val reach = (offset / collapseDistance.coerceAtLeast(1f)).coerceIn(0f, 1f)
            collapsed = when {
                reach > collapsed -> reach
                // A pinned large title reopens only when the content is back at the top.
                offset <= 0f -> 0f
                else -> collapsed
            }
        }
        if (hideOnScroll && delta > 0f) {
            hidden = (hidden + delta / hideDistance.coerceAtLeast(1f)).coerceIn(0f, 1f)
        }
    }

    /** A fling that stopped with the bar half hidden goes to the nearer end on the theme's gentle spring. */
    private suspend fun settle() {
        if (!hideOnScroll) return
        val from = hidden
        if (from <= 0f || from >= 1f) return
        val target = if (from >= 0.5f) 1f else 0f
        animate(from, target, animationSpec = settleSpec) { value, _ -> hidden = value }
    }

    /** The three fractions, for [WeaveScrollBehaviorSaver]; the code that reports the distances is not saved. */
    internal fun saveState(): List<Float> = listOf(offset, hidden, collapsed)

    internal fun restoreState(saved: List<Float>) {
        offset = saved[0]
        hidden = saved[1]
        collapsed = saved[2]
        under = offset > 0f
    }
}

/**
 * Remembers a [WeaveScrollBehavior] across recomposition and rotation, and wires settling and reduce motion from
 * the theme.
 *
 * @param collapsible true when a large title follows the scroll (0 = large title shown, 1 = collapsed).
 * @param hideOnScroll true when a bar or FAB slides away as the content scrolls down (0 = shown, 1 = hidden).
 */
@Composable
public fun rememberWeaveScrollBehavior(
    collapsible: Boolean = true,
    hideOnScroll: Boolean = false,
): WeaveScrollBehavior {
    val settle = Weave.motion.gentle<Float>()
    val distance = with(LocalDensity.current) { Weave.size.controlLg.toPx() }
    val saver = remember(collapsible, hideOnScroll, settle, distance) {
        scrollBehaviorSaver(collapsible, hideOnScroll, settle, distance)
    }
    return rememberSaveable(collapsible, hideOnScroll, saver = saver) {
        WeaveScrollBehavior(collapsible, hideOnScroll, settle, distance)
    }
}

/**
 * Saves the three fractions and rebuilds the behaviour around the same flags and motion: the distances a bar
 * reports are measured again on its next layout, so they do not need saving.
 */
internal fun scrollBehaviorSaver(
    collapsible: Boolean,
    hideOnScroll: Boolean,
    settleSpec: FiniteAnimationSpec<Float>,
    distancePx: Float,
): Saver<WeaveScrollBehavior, Any> = listSaver(
    save = { it.saveState() },
    restore = { saved ->
        WeaveScrollBehavior(collapsible, hideOnScroll, settleSpec, distancePx).apply { restoreState(saved) }
    },
)
