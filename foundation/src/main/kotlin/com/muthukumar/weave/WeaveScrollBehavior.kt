package com.muthukumar.weave

import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.animate
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/**
 * What the scrolling content tells a top bar, a bottom bar or a FAB about its scroll: how far a large title
 * has collapsed, whether the content is away from its top, and how far a hide-on-scroll bar has slid away.
 *
 * Apps attach it once to the scrolling content and pass the same instance to the bars:
 *
 * ```kotlin
 * val listState = rememberLazyListState()
 * val scroll = rememberWeaveScrollBehavior(collapsible = true, atTop = { !listState.canScrollBackward })
 * Column(Modifier.nestedScroll(scroll.nestedScrollConnection)) {
 *     WeaveTopBar("Inbox", largeTitle = true, scrollBehavior = scroll)   // reads collapsedFraction
 *     LazyColumn(state = listState, modifier = Modifier.weight(1f)) { … }
 * }
 * ```
 *
 * **Reading.** Read [collapsedFraction] and [hiddenFraction] while laying out or drawing (`Modifier.layout`,
 * `Modifier.graphicsLayer`, `drawBehind`): they change with every scroll pixel, and reading them in composition
 * would recompose the bar for each one. [scrolledUnder] flips once when the content leaves or reaches its top and
 * is a plain state read.
 *
 * **How it moves.** Compose reports a scroll delta that is negative when the content moves forward (the finger
 * goes up, the list scrolls down) and positive when it comes back.
 *
 * - A collapsing title *consumes*: scrolling down, the title takes the first [collapseDistance] pixels and then
 *   the content moves; scrolling up, the content moves first and the part the list could not use (it is already at
 *   its top) expands the title. The fraction follows the finger every pixel, and it comes back only at the top.
 * - A hiding bar *consumes nothing*: it floats over the content, so the fraction follows the finger in both
 *   directions, and a leftover upward scroll reveals it too — a list that got shorter can never leave it hidden.
 *   Content that cannot scroll never moves it.
 * - [scrolledUnder] is true while the content is away from its top, and false the moment a leftover upward scroll
 *   says it is back there, whatever the sum of the deltas was.
 * - With [rememberWeaveScrollBehavior]'s `atTop` the content can also return to its top without a scroll (a tap on
 *   the selected tab, a screen reader, `scrollToItem(0)`, a list that got shorter). When it turns from false to
 *   true with no finger on the screen, the title expands on `Weave.motion.gentle()` and [scrolledUnder] turns false;
 *   a scroll that starts at the top is a finger's and does not expand anything.
 * - A drag or a fling that stops with a fraction half way settles it to the nearer end on `Weave.motion.gentle()`
 *   (at once under reduce motion); a new drag stops the settling immediately. The spec is read when it settles, so
 *   a theme change, reduce motion or a new density while the screen is open is used.
 *
 * **The distances** are pixels. A bar following this behaviour sets [collapseDistance] (its large title's travel)
 * and [hideDistance] (its own height) from its layout; until it does, both default to `Weave.size.controlLg`.
 *
 * The state survives recomposition and rotation; the distances are measured again by the bar afterwards.
 */
@Stable
public class WeaveScrollBehavior internal constructor(
    private val collapsible: Boolean,
    private val hideOnScroll: Boolean,
    private val scope: kotlinx.coroutines.CoroutineScope,
    motion: WeaveMotion,
    defaultDistancePx: Float,
) {
    /** How far, in pixels, the content scrolls before a large title is fully collapsed. Set by the bar that follows it. */
    public var collapseDistance: Float = defaultDistancePx

    /** How far, in pixels, the content scrolls down before a hide-on-scroll bar is fully hidden. Set by that bar. */
    public var hideDistance: Float = defaultDistancePx

    /** The theme's motion, replaced whenever the theme, reduce motion or the density changes under the screen. */
    private var motion: WeaveMotion = motion

    /** How much of the collapse the finger has taken, in pixels; what [collapsedFraction] is made of. */
    private var taken: Float by mutableFloatStateOf(0f)

    /** How far the content is from its top, in pixels; 0 at the top, never negative. */
    private var scrolled: Float by mutableFloatStateOf(0f)

    private var hidden: Float by mutableFloatStateOf(0f)
    private var under: Boolean by mutableStateOf(false)

    /**
     * True once the content has taken a scroll itself. Until then the title must not take the first delta: a
     * screen whose content cannot scroll would collapse its title and leave it there. The first delta the title
     * passes on tells it which kind of content this is (see [nestedScrollConnection]).
     */
    private var contentScrolls: Boolean = false
    private var settling: Job? = null

    /** True while a finger owns the scroll: a return to the top during a drag is the finger's, not a jump's. */
    private var touching: Boolean = false

    /** Where the content asks whether it is at its top, when the app passed one; null without it. */
    private var atTop: (() -> Boolean)? = null

    /** 0 while a large title is fully shown, 1 when the compact bar is all that is left. Read while drawing. */
    public val collapsedFraction: Float
        get() = if (collapsible) (taken / collapseDistance.coerceAtLeast(ONE_PIXEL)).coerceIn(0f, 1f) else 0f

    /** True while the content is away from its top; the bar's ground changes on it. */
    public val scrolledUnder: Boolean get() = under

    /** 0 while a hide-on-scroll bar is shown, 1 when it is fully away. Read while laying out or drawing. */
    public val hiddenFraction: Float get() = if (hideOnScroll) hidden else 0f

    /**
     * Attach to the scrolling content with `Modifier.nestedScroll(behavior.nestedScrollConnection)`. One instance per
     * screen, shared by every bar that follows the scroll.
     */
    public val nestedScrollConnection: NestedScrollConnection = object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
            // Any new drag owns the fractions again: whatever was settling stops here.
            stopSettling()
            if (source == NestedScrollSource.UserInput) touching = true
            // A title scrolls with the finger only on content already known to scroll; otherwise this delta goes
            // to the content and onPostScroll tells us whether it took it.
            if (!collapsible || !contentScrolls || available.y >= 0f) return Offset.Zero
            val room = (collapseDistance.coerceAtLeast(ONE_PIXEL) - taken).coerceAtLeast(0f)
            if (room <= 0f) return Offset.Zero
            val take = minOf(-available.y, room)
            taken += take
            return Offset(0f, -take)
        }

        override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
            stopSettling()
            if (source == NestedScrollSource.UserInput) touching = true
            // Compose's signs: a negative delta is the content moving forward (finger up, scrolling down).
            if (consumed.y != 0f) {
                val firstScroll = !contentScrolls
                contentScrolls = true
                if (firstScroll && collapsible && consumed.y < 0f) {
                    // The content proved it can scroll by taking this delta: the title takes it instead, so a
                    // screen that cannot scroll never collapses its title and a real one moves the two together.
                    val room = (collapseDistance.coerceAtLeast(ONE_PIXEL) - taken).coerceAtLeast(0f)
                    taken += minOf(-consumed.y, room)
                } else {
                    scrolled = (scrolled - consumed.y).coerceAtLeast(0f)
                    if (hideOnScroll) {
                        hidden = (hidden - consumed.y / hideDistance.coerceAtLeast(ONE_PIXEL)).coerceIn(0f, 1f)
                    }
                }
            }
            if (available.y > 0f) {
                // Left over: the content is already at its top and the finger still pulls back. Reveal and expand.
                scrolled = 0f
                under = false
                if (hideOnScroll) {
                    hidden = (hidden - available.y / hideDistance.coerceAtLeast(ONE_PIXEL)).coerceIn(0f, 1f)
                }
                if (collapsible) taken = (taken - available.y).coerceAtLeast(0f)
            }
            under = scrolled > 0f
            return Offset.Zero
        }

        override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
            // Compose calls this when the finger leaves, with or without a fling. Never sooner: a finger that rests on
            // the screen still owns the bars. In this behaviour's own job, so a new drag can stop it.
            touching = false
            requestSettle()
            return Velocity.Zero
        }
    }

    private fun requestSettle() {
        // A gesture that ends with the content back at its top expands the title, wherever it stopped.
        if (atTop?.invoke() == true) {
            expandFromTop()
            return
        }
        if (!partWay()) return
        stopSettling()
        settling = scope.launch { settle() }
    }

    /**
     * The content is back at its top without a scroll of its own (a jump from code, a list that got shorter, a
     * gesture that ended there): expand the title and reveal a hiding bar on the theme's gentle spring, at once
     * under reduce motion. Nothing moves when there is nothing to expand.
     */
    internal fun expandFromTop() {
        under = false
        scrolled = 0f
        stopSettling()
        val expandTitle = collapsible && taken > 0f
        val revealBar = hideOnScroll && hidden > 0f
        if (!expandTitle && !revealBar) return
        settling = scope.launch {
            coroutineScope {
                if (expandTitle) launch { animate(taken, 0f, animationSpec = motion.gentle()) { value, _ -> taken = value } }
                if (revealBar) launch { animate(hidden, 0f, animationSpec = motion.gentle()) { value, _ -> hidden = value } }
            }
        }
    }

    /** True while a finger owns the scroll; a return to the top then is the finger's own and expands nothing. */
    internal val fingerDown: Boolean get() = touching

    /** Where the app says the content is at its top, for the return-to-top that sends no scroll. */
    internal fun observeAtTop(read: () -> Boolean) {
        atTop = read
    }

    private fun stopSettling() {
        settling?.cancel()
        settling = null
    }

    /** True while one of the fractions is between its ends, i.e. while there is something to settle. */
    private fun partWay(): Boolean {
        val collapsing = collapsible && taken > 0f && taken < collapseDistance.coerceAtLeast(ONE_PIXEL)
        val hiding = hideOnScroll && hidden > 0f && hidden < 1f
        return collapsing || hiding
    }

    /** Both fractions go to their nearer end on the theme's gentle spring — at once when motion is reduced. */
    private suspend fun settle() {
        val spec: FiniteAnimationSpec<Float> = motion.gentle()
        coroutineScope {
            if (collapsible) {
                val distance = collapseDistance.coerceAtLeast(ONE_PIXEL)
                if (taken > 0f && taken < distance) {
                    val target = if (taken >= distance / 2f) distance else 0f
                    launch { animate(taken, target, animationSpec = spec) { value, _ -> taken = value } }
                }
            }
            if (hideOnScroll && hidden > 0f && hidden < 1f) {
                val target = if (hidden >= 0.5f) 1f else 0f
                launch { animate(hidden, target, animationSpec = spec) { value, _ -> hidden = value } }
            }
        }
    }

    /** Called on every composition with the theme's current motion: the next settle uses it, not the first one. */
    internal fun useMotion(motion: WeaveMotion) {
        this.motion = motion
    }

    /** The four values, for [scrollBehaviorSaver]; the distances a bar reports are measured again after a rotation. */
    internal fun saveState(): List<Float> = listOf(taken, scrolled, hidden, if (under) 1f else 0f)

    internal fun restoreState(saved: List<Float>) {
        taken = saved[0]
        scrolled = saved[1]
        hidden = saved[2]
        under = saved[3] > 0f
    }

    private companion object {
        /** A distance is never zero: a bar that has not measured itself yet still works. */
        const val ONE_PIXEL: Float = 1f
    }
}

/**
 * Remembers a [WeaveScrollBehavior] across recomposition and rotation, and keeps it wired to the theme.
 *
 * @param collapsible true when a large title follows the scroll (0 = large title shown, 1 = collapsed).
 * @param hideOnScroll true when a bar or FAB slides away as the content scrolls down (0 = shown, 1 = hidden).
 * @param atTop where the content says whether it is at its top, read when it may have returned there without a
 *   scroll: `{ !listState.canScrollBackward }` for a [androidx.compose.foundation.lazy.LazyListState]. When it turns
 *   from false to true with no finger on the screen, the title expands and [WeaveScrollBehavior.scrolledUnder]
 *   turns false. Null (the default) leaves only the scroll's own word.
 */
@Composable
public fun rememberWeaveScrollBehavior(
    collapsible: Boolean = true,
    hideOnScroll: Boolean = false,
    atTop: (() -> Boolean)? = null,
): WeaveScrollBehavior {
    val motion = Weave.motion
    val distance = with(LocalDensity.current) { Weave.size.controlLg.toPx() }
    val scope = rememberCoroutineScope()
    val saver = remember(collapsible, hideOnScroll, motion, distance, scope) {
        scrollBehaviorSaver(collapsible, hideOnScroll, motion, distance, scope)
    }
    val behavior = rememberSaveable(collapsible, hideOnScroll, saver = saver) {
        WeaveScrollBehavior(collapsible, hideOnScroll, scope, motion, distance)
    }
    // A theme, reduce-motion or density change after this point must reach the next settle.
    SideEffect { behavior.useMotion(motion) }
    // A return to the top from code sends no nested scroll: watch where the content says it is, and expand when it
    // arrives without a finger (a finger's own return expands with its leftover scroll). The first value is only
    // remembered: a bar that starts at the top has nothing to expand.
    val latestAtTop by rememberUpdatedState(atTop)
    LaunchedEffect(behavior) {
        val read = latestAtTop ?: return@LaunchedEffect
        behavior.observeAtTop(read)
        var wasAtTop = read()
        snapshotFlow { read() }.distinctUntilChanged().collect { atTopNow ->
            if (atTopNow && !wasAtTop && !behavior.fingerDown) behavior.expandFromTop()
            wasAtTop = atTopNow
        }
    }
    return behavior
}

/**
 * Saves the four values and rebuilds the behaviour around the same flags, motion and scope: the distances a bar
 * reports are measured again on its next layout, so they do not need saving.
 */
internal fun scrollBehaviorSaver(
    collapsible: Boolean,
    hideOnScroll: Boolean,
    motion: WeaveMotion,
    distancePx: Float,
    scope: kotlinx.coroutines.CoroutineScope,
): Saver<WeaveScrollBehavior, Any> = listSaver(
    save = { it.saveState() },
    restore = { saved ->
        WeaveScrollBehavior(collapsible, hideOnScroll, scope, motion, distancePx).apply { restoreState(saved) }
    },
)
