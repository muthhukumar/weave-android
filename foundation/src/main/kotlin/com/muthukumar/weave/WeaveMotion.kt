package com.muthukumar.weave

import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.AnimationVector
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.InfiniteRepeatableSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.TwoWayConverter
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.VectorizedFiniteAnimationSpec
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.ui.Alignment
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sqrt

/** A spring from the theme's tokens. Effects springs (`enter`, `color`) always have damping 1.0. */
@Immutable
public data class WeaveSpringTokens(val damping: Float, val stiffness: Float)

/** A theme's motion values, generated from the `motion` section of its token JSON. */
@Immutable
public data class WeaveMotionTokens(
    val instantMs: Int,
    val fastMs: Int,
    val baseMs: Int,
    val slowMs: Int,
    val deliberateMs: Int,
    val standardEasing: Easing,
    val enterEasing: Easing,
    /** Easing of content leaving in a [WeaveMotion.fadeThrough]. */
    val exitEasing: Easing,
    /** Spatial: small, frequent controls; the quickest movement. */
    val snappy: WeaveSpringTokens,
    /** Spatial: layout changes and large surfaces (screens, sheets, dialogs). */
    val gentle: WeaveSpringTokens,
    /** Spatial: press feedback and small attention pops; slightly springy. */
    val bouncy: WeaveSpringTokens,
    /** Spatial: a dragged or swiped thing settling quickly off screen. */
    val drag: WeaveSpringTokens,
    /** Effects: opacity of arriving and departing things. Damping 1.0. */
    val enter: WeaveSpringTokens,
    /** Effects: colour, border and theme cross-fades. Damping 1.0. */
    val color: WeaveSpringTokens,
    /** Scale of a pressed item (1.0 = no scale). */
    val pressScale: Float,
)

/** A dialog grows from just under full size and leaves to just under it. */
private const val DIALOG_ENTER_SCALE = 0.92f
private const val DIALOG_EXIT_SCALE = 0.97f

/** A surface on its way out is done with: it leaves on a spring this much stiffer than the one it came in on. */
private const val EXIT_STIFFNESS = 1.3f

/** The quick fade, this much stiffer than `enter`: swapped content leaves before the new arrives. */
private const val QUICK_FADE_STIFFNESS = 2.4f

/** How long after a swap starts the new content begins to arrive, for [WeaveMotion.fadeThrough] and its peers. */
private const val SWAP_GAP_MS = 24

/** How far content travels in [WeaveMotion.sharedAxis]. */
private const val SHARED_AXIS_TRAVEL_DP = 32f

/** The longest a rolling digit waits behind the one to its right. */
private const val MAX_STAGGER_MS = 60

/** The theme reveal runs on `gentle` at this share of its stiffness: about 300 ms, the one slow motion in Weave. */
private const val HERO_STIFFNESS = 0.66f

/** Size a popover grows from and shrinks back to. */
private const val POPOVER_START_SCALE = 0.88f

/**
 * A matching enter and exit, for `AnimatedVisibility(visible, enter = m.enter, exit = m.exit)` or
 * `val (enter, exit) = Weave.motion.expandCollapse()`. Returned as a pair so the two always belong together.
 */
@Immutable
public data class WeaveVisibilityMotion(val enter: EnterTransition, val exit: ExitTransition)

/** Axis for [WeaveMotion.sharedAxis]. */
public enum class WeaveAxis { X, Y, Z }

/** The three specs `Modifier.animateItem` needs; see [animateWeaveItem]. */
@Immutable
public data class WeaveListItemMotion(
    val fadeIn: FiniteAnimationSpec<Float>?,
    val placement: FiniteAnimationSpec<IntOffset>?,
    val fadeOut: FiniteAnimationSpec<Float>?,
)

/** Enter/exit for a modal surface (sheet, full-screen sheet, dialog) and the scrim behind it. */
@Immutable
public data class WeaveOverlayMotion(
    val enter: EnterTransition,
    val exit: ExitTransition,
    val scrimEnter: EnterTransition,
    val scrimExit: ExitTransition,
)

/**
 * A spatial spring whose initial speed is capped so a critically damped float spring never crosses its target.
 * Only a [Float] animation arrives with a velocity here (a dragged overlay settling); all other converters pass through.
 */
private class CappedSpringSpec<T>(private val base: FiniteAnimationSpec<T>, private val stiffness: Float) : FiniteAnimationSpec<T> {
    override fun <V : AnimationVector> vectorize(converter: TwoWayConverter<T, V>): VectorizedFiniteAnimationSpec<V> {
        val vector = base.vectorize(converter)
        return object : VectorizedFiniteAnimationSpec<V> {
            @Suppress("UNCHECKED_CAST")
            private fun capped(initialValue: V, targetValue: V, initialVelocity: V): V {
                val from = initialValue as? AnimationVector1D ?: return initialVelocity
                val to = targetValue as? AnimationVector1D ?: return initialVelocity
                val velocity = initialVelocity as? AnimationVector1D ?: return initialVelocity
                val distance = to.value - from.value
                if (distance == 0f || velocity.value * distance <= 0f) return initialVelocity
                val limit = sqrt(stiffness) * abs(distance)
                val capped = velocity.value.coerceIn(-limit, limit)
                return if (capped == velocity.value) initialVelocity else AnimationVector1D(capped) as V
            }

            override fun getDurationNanos(initialValue: V, targetValue: V, initialVelocity: V): Long =
                vector.getDurationNanos(initialValue, targetValue, capped(initialValue, targetValue, initialVelocity))

            override fun getValueFromNanos(playTimeNanos: Long, initialValue: V, targetValue: V, initialVelocity: V): V =
                vector.getValueFromNanos(playTimeNanos, initialValue, targetValue, capped(initialValue, targetValue, initialVelocity))

            override fun getVelocityFromNanos(playTimeNanos: Long, initialValue: V, targetValue: V, initialVelocity: V): V =
                vector.getVelocityFromNanos(playTimeNanos, initialValue, targetValue, capped(initialValue, targetValue, initialVelocity))
        }
    }
}

/** [base] started [delayMs] later. Compose has no delayed spring; this keeps staggered motion on the theme's springs. */
private data class Delayed<T>(private val base: FiniteAnimationSpec<T>, private val delayMs: Int) : FiniteAnimationSpec<T> {
    override fun <V : AnimationVector> vectorize(converter: TwoWayConverter<T, V>): VectorizedFiniteAnimationSpec<V> {
        val spec = base.vectorize(converter)
        val delay = delayMs * 1_000_000L
        return object : VectorizedFiniteAnimationSpec<V> {
            override fun getDurationNanos(initialValue: V, targetValue: V, initialVelocity: V): Long =
                delay + spec.getDurationNanos(initialValue, targetValue, initialVelocity)

            override fun getValueFromNanos(playTimeNanos: Long, initialValue: V, targetValue: V, initialVelocity: V): V =
                if (playTimeNanos <= delay) initialValue else spec.getValueFromNanos(playTimeNanos - delay, initialValue, targetValue, initialVelocity)

            override fun getVelocityFromNanos(playTimeNanos: Long, initialValue: V, targetValue: V, initialVelocity: V): V =
                if (playTimeNanos <= delay) initialVelocity else spec.getVelocityFromNanos(playTimeNanos - delay, initialValue, targetValue, initialVelocity)
        }
    }
}

/**
 * Weave's closed motion vocabulary. Every animation in a Weave app comes from here; values are tuned per
 * theme. Speed follows what moves: the smaller and the more often used, the quicker. Never use
 * tween/spring/keyframes or a millisecond literal outside Weave.
 *
 * - Spatial springs, for movement, size and scale: [snappy] (small, frequent controls), [gentle] (layout,
 *   screens, sheets, dialogs), [bouncy] (press feedback and small attention pops) and [drag] (a dragged or
 *   swiped thing settling quickly off screen).
 * - Effects springs, for opacity and colour, never overshoot: [enter] (arriving and leaving), [color]; 80–150 ms.
 * - The fixed eased curve of [screenPush], where a spring would feel vague.
 * - One slow motion, about 300 ms, for a rare moment: [themeReveal].
 * - Loops, for `rememberInfiniteTransition`: [pulse], [spin], [shimmer], [ambientLoop].
 * - Transitions, picked by what the change means to the user:
 *
 * | Going… | Transition |
 * |---|---|
 * | between bottom-nav tabs | [tabSwitch] |
 * | from a parent into its detail, and back | [screenPush] |
 * | into a modal task (sheet, full-screen sheet) | [modalSheet] |
 * | to the next or previous step inside one container | [sharedAxis] |
 * | from a trigger to its menu or tooltip | [popover] |
 * | into an interruption (confirm, alert) | [dialog] |
 * | to a new root (sign-in, account switch) | [crossDissolve] |
 *
 * plus [fadeThrough] (loading → content), [expandCollapse], [numberRoll] and [listItemPlacement].
 *
 * Reduce motion (the system "Remove animations" setting or the app's override on its theme) is handled
 * here for every spec: spatial springs snap (zero travel), effects become a short `instant` fade
 * (never a cut), loops hold still at their start value, and transitions become short fades. A component
 * reads [reduced] only when it picks between two entirely different behaviours — for example, a fade with no
 * moving corners or no travel instead of a slide — never to shorten or replace a spec's own motion.
 */
@Stable
public class WeaveMotion internal constructor(
    private val t: WeaveMotionTokens,
    /** True when reduce motion is on. Read-only information; specs already account for it. */
    public val reduced: Boolean,
    /** Pixels per dp, for the transitions that travel a fixed distance. */
    private val density: Float,
) {

    /** Spatial: small, frequent controls (switches, press scale, the search pill; the segmented, tab and nav pills). */
    public fun <T> snappy(): FiniteAnimationSpec<T> =
        if (reduced) snap() else spring(t.snappy.damping, t.snappy.stiffness)

    /** Spatial: layout changes and large surfaces (accordions, drawers, list reorder). An initial velocity is capped so it never crosses its target. */
    public fun <T> gentle(): FiniteAnimationSpec<T> =
        if (reduced) snap() else CappedSpringSpec<T>(spring<T>(t.gentle.damping, t.gentle.stiffness), t.gentle.stiffness)

    /** Spatial: press feedback and small attention pops; the springy one. */
    public fun <T> bouncy(): FiniteAnimationSpec<T> =
        if (reduced) snap() else spring(t.bouncy.damping, t.bouncy.stiffness)

    /** Spatial: a dragged or swiped thing settling quickly off screen. */
    public fun <T> drag(): FiniteAnimationSpec<T> =
        if (reduced) snap() else spring(t.drag.damping, t.drag.stiffness)

    /**
     * Effects: opacity of things arriving and departing (overlays, revealed content). A spring with no
     * overshoot. Leaving and reverting use it too; [fadeThrough] uses the theme's exit easing.
     */
    public fun <T> enter(): FiniteAnimationSpec<T> = if (reduced) shortFade() else spring(1f, t.enter.stiffness)

    /** Effects: colour, border and theme cross-fades. A spring with no overshoot. */
    public fun <T> color(): FiniteAnimationSpec<T> = if (reduced) shortFade() else spring(1f, t.color.stiffness)

    /**
     * The circle that uncovers a new theme, and only that: the one motion that takes its time (about 300 ms), because
     * it is rare and asked for. Snaps under reduce motion. `WeaveThemeReveal` uses it.
     */
    public fun themeReveal(): FiniteAnimationSpec<Float> =
        if (reduced) snap() else spring(1f, t.gentle.stiffness * HERO_STIFFNESS)

    /** What effects become under reduce motion: a short fade, never an instant cut. */
    private fun <T> shortFade(delayMs: Int = 0): FiniteAnimationSpec<T> = tween(t.instantMs, delayMillis = delayMs)

    /**
     * A card turning to its other face. Animate one 0→1 progress value with it: the card turns
     * `progress * 180` on its Y axis, and the second face is the one drawn once the card passes 0.5.
     * The value is a progress and not an angle, so the same value can drive a cross-fade when rotation is off.
     *
     * Under reduce motion the value still travels 0→1, but over the theme's `instant` fade instead of the
     * spring: the card does not turn, and the same value cross-fades the two faces (the first face's alpha is
     * `1 - progress`, the second's `progress`), so the swap is seen rather than cut. Reading the value in a
     * `graphicsLayer` block keeps both off the composition.
     *
     * The second face is **pre-rotated only while the card turns**: the card's own 180 is what mirrors it, so
     * leaving its `rotationY` at 180 with the card still would draw it backwards. Give the camera a little more
     * distance than Compose's default, or the turn looks stretched on a phone.
     *
     * ```kotlin
     * val turn = remember { Animatable(0f) }
     * val reduced = Weave.motion.reduced
     * val flip = Weave.motion.flip()
     * // on tap: scope.launch { turn.animateTo(if (back) 0f else 1f, flip) }
     * Box(
     *     Modifier.graphicsLayer {
     *         rotationY = if (reduced) 0f else turn.value * 180f
     *         cameraDistance = 12f * density
     *     },
     * ) {
     *     Face(Modifier.graphicsLayer {
     *         alpha = if (reduced) 1f - turn.value else if (turn.value < 0.5f) 1f else 0f
     *     })
     *     Face(Modifier.graphicsLayer {
     *         if (!reduced) rotationY = 180f
     *         alpha = if (reduced) turn.value else if (turn.value < 0.5f) 0f else 1f
     *     })
     * }
     * ```
     *
     * Use it for a card with two faces: a term and its definition, a question and its answer. Don't use it to
     * move between screens — that is [screenPush].
     */
    public fun flip(): FiniteAnimationSpec<Float> = if (reduced) shortFade() else grow()

    /**
     * A countdown's progress: 0 → 1 over exactly [durationMillis], on a straight line, so a ring or bar that
     * reads it never lags the number beside it (at half the time the value is exactly 0.5). Pass a duration the
     * theme already has where one fits, such as [WeaveTiming.undoWindow]; a zero or negative duration completes at
     * once instead of throwing.
     *
     * It runs under reduce motion as it is. A countdown says something — how long is left — so it is never
     * replaced by a snap.
     *
     * A spec cannot keep a countdown going when the system animator duration scale is 0: Compose then gives every
     * animation a single frame (the frame's play time jumps to the end), so this value reaches 1 at once. A screen
     * that shows a countdown runs the animation in [WeaveRealTimeMotion].
     *
     * ```kotlin
     * val countdown = Weave.motion.countdown(seconds * 1_000L)
     * LaunchedEffect(restart) {
     *     remaining.snapTo(1f)
     *     withContext(WeaveRealTimeMotion) { remaining.animateTo(0f, countdown) }
     * }
     * ```
     */
    public fun countdown(durationMillis: Long): FiniteAnimationSpec<Float> =
        tween(durationMillis.coerceIn(0L, Int.MAX_VALUE.toLong()).toInt(), easing = LinearEasing)

    /**
     * A card growing into its detail, and back: the container transform of a `SharedTransitionLayout`, its bounds
     * travelling on the theme's gentle spring without the bounce. The fades are the `enter` and `exit` of the
     * `Modifier.sharedBounds` call itself, so when the content changes too, give the two surfaces the pair from
     * [crossDissolve] (`targetContentEnter` and `initialContentExit`).
     *
     * Under reduce motion the bounds jump straight to their target and nothing moves, leaving the cross-fade.
     *
     * ```kotlin
     * SharedTransitionLayout {
     *     AnimatedContent(open, transitionSpec = { Weave.motion.crossDissolve() }) { shown ->
     *         with(this@SharedTransitionLayout) {
     *             WeaveCard(Modifier.sharedBounds(rememberSharedContentState("card"), this@AnimatedContent, boundsTransform = Weave.motion.sharedBounds())) …
     *         }
     *     }
     * }
     * ```
     */
    public fun sharedBounds(): BoundsTransform =
        BoundsTransform { _, _ -> if (reduced) snap() else spring<Rect>(1f, t.gentle.stiffness) }


    /** A loop whose value never leaves its start: what every loop becomes under reduce motion. */
    private fun <T> still(): InfiniteRepeatableSpec<T> = infiniteRepeatable(tween(t.deliberateMs, easing = { 0f }))

    /** Slow continuous loop for custom drawing (a swell, Northstar's star), only while something is active: there and back. */
    public fun <T> ambientLoop(): InfiniteRepeatableSpec<T> =
        if (reduced) still() else infiniteRepeatable(tween(t.deliberateMs * 8, easing = t.standardEasing), RepeatMode.Reverse)

    /** Attention loop: a slow, even breath there and back (loading glyphs, a live dot). */
    public fun <T> pulse(): InfiniteRepeatableSpec<T> =
        if (reduced) still() else infiniteRepeatable(tween(t.deliberateMs * 4, easing = t.standardEasing), RepeatMode.Reverse)

    /** Steady rotation, 0 → 1 turn, for spinners and indeterminate rings. */
    public fun <T> spin(): InfiniteRepeatableSpec<T> =
        if (reduced) still() else infiniteRepeatable(tween(t.deliberateMs * 3, easing = LinearEasing))

    /** A highlight sweeping across loading placeholders, start → end, then again. Steady: easing would hold it out of sight between two sweeps. */
    public fun <T> shimmer(): InfiniteRepeatableSpec<T> =
        if (reduced) still() else infiniteRepeatable(tween(t.deliberateMs * 4, easing = LinearEasing))


    // Slides, sizes and scales stop when they are within a pixel (a percent) of the end: without a threshold
    // a spring keeps the transition, and the window it runs in, alive for imperceptible frames.

    /** The spring of large surfaces: [gentle], never bouncing. */
    private fun surface(): FiniteAnimationSpec<IntOffset> = spring(1f, t.gentle.stiffness, IntOffset.VisibilityThreshold)
    private fun surfaceExit(): FiniteAnimationSpec<IntOffset> =
        spring(1f, t.gentle.stiffness * EXIT_STIFFNESS, IntOffset.VisibilityThreshold)
    private fun grow(): FiniteAnimationSpec<Float> = spring(1f, t.gentle.stiffness)
    private fun resize(): FiniteAnimationSpec<IntSize> =
        if (reduced) snap() else spring(t.gentle.damping, t.gentle.stiffness, IntSize.VisibilityThreshold)
    private fun <T> quick(): FiniteAnimationSpec<T> = spring(1f, t.enter.stiffness * QUICK_FADE_STIFFNESS)
    private fun sheetExitFade(): FiniteAnimationSpec<Float> = spring(1f, t.gentle.stiffness * EXIT_STIFFNESS)
    private fun <T> after(ms: Int, spec: FiniteAnimationSpec<T>): FiniteAnimationSpec<T> = if (ms == 0) spec else Delayed(spec, ms)

    private fun quickFadeIn(delayMs: Int = 0): EnterTransition = fadeIn(shortFade(delayMs))
    private fun quickFadeOut(delayMs: Int = 0): ExitTransition = fadeOut(shortFade(delayMs))
    private val quickPair: WeaveVisibilityMotion get() = WeaveVisibilityMotion(quickFadeIn(), quickFadeOut())
    private fun sizeTransform(): SizeTransform = SizeTransform(clip = false) { _, _ -> resize() }

    /** Enter + exit with Weave's size transform (never Compose's default spring). */
    private fun transform(enter: EnterTransition, exit: ExitTransition): ContentTransform =
        ContentTransform(targetContentEnter = enter, initialContentExit = exit, targetContentZIndex = 0f, sizeTransform = sizeTransform())

    /** Keeps content fully drawn until whatever fades in over it on [cover] is opaque; then it leaves in one unseen frame. */
    private fun holdUntilCovered(cover: FiniteAnimationSpec<Float> = enter()): ExitTransition {
        val one = Float.VectorConverter.convertToVector(1f)
        val zero = Float.VectorConverter.convertToVector(0f)
        val nanos = cover.vectorize(Float.VectorConverter).getDurationNanos(zero, one, zero)
        return fadeOut(snap(delayMillis = (nanos / 1_000_000L).toInt() + 1))
    }

    /** The new content fades in over the old, which stays opaque underneath: the page never empties. Nothing moves. */
    private fun dissolve(cover: FiniteAnimationSpec<Float> = enter()): ContentTransform =
        ContentTransform(fadeIn(cover), holdUntilCovered(cover), targetContentZIndex = 1f, sizeTransform = null)

    /**
     * Swapping content in place (loading → list, a changing label): the old content leaves on the quick spring, and
     * the new arrives on `enter` [SWAP_GAP_MS] after the swap starts, so the two cross at about 22 % opacity: never
     * both above 25 % and never both below 15 %. Under reduce motion the same gap sits between the short fades. For
     * `AnimatedContent(transitionSpec = { Weave… })`.
     */
    public fun fadeThrough(): ContentTransform =
        if (reduced) {
            transform(quickFadeIn(SWAP_GAP_MS), quickFadeOut())
        } else {
            transform(fadeIn(after(SWAP_GAP_MS, enter())), fadeOut(quick()))
        }

    /**
     * Peer to peer: switching whole screens behind a bottom nav bar (`WeaveTabScreens` uses it). The new screen
     * fades in over the old one on the quick spring, which stays fully drawn until the new one is opaque. The page
     * never empties, so nothing flashes, and nothing slides: tabs are beside each other, not before and after. Give
     * each screen an opaque ground. For small swaps inside a screen use [fadeThrough].
     */
    public fun tabSwitch(): ContentTransform = if (reduced) dissolve() else dissolve(quick())

    /**
     * Root reset or context jump: signing in, switching account, finishing onboarding. A pure dissolve with no
     * movement and no scale, because the old place is gone and there is no direction back to it. `WeaveScreens`
     * plays it when the stack's root changes.
     */
    public fun crossDissolve(): ContentTransform = dissolve()

    /**
     * Parent to child and back: both screens slide the full width together, fully opaque, on one fixed eased
     * curve. Opening, the new screen enters from the end edge while the old one leaves past the start edge;
     * going back ([forward] = false) plays exactly the reverse. Nothing fades, scales or changes size, so there
     * is no flash and no zoom. Give each screen an opaque ground. Use through `WeaveScreens`.
     *
     * In `AnimatedContent` the moving screen must be drawn above the other: the z-index is 1 forward and -1
     * back; a deeper stack sets `targetContentZIndex` to the screen's depth, as `WeaveScreens` does.
     * Under reduce motion both screens stay still and use the short fade pair instead.
     */
    public fun screenPush(forward: Boolean): ContentTransform {
        val z = if (forward) 1f else -1f
        if (reduced) {
            return if (forward) ContentTransform(quickFadeIn(), holdUntilCovered(), z, sizeTransform = null)
            else ContentTransform(EnterTransition.None, quickFadeOut(), z, sizeTransform = null)
        }
        val curve = tween<IntOffset>(durationMillis = t.slowMs, easing = t.standardEasing)
        return if (forward) {
            ContentTransform(
                slideInHorizontally(curve) { it },
                slideOutHorizontally(curve) { -it },
                z,
                sizeTransform = null,
            )
        } else {
            ContentTransform(
                slideInHorizontally(curve) { -it },
                slideOutHorizontally(curve) { it },
                z,
                sizeTransform = null,
            )
        }
    }

    /**
     * Revealing and hiding a section (accordions, form sections): it grows down from its top and fades in, then
     * shrinks back towards its top and fades away, on the gentle spring with an `enter` fade, so the top of the
     * content stays still.
     * `val (enter, exit) = Weave.motion.expandCollapse()`, then `AnimatedVisibility(open, enter = enter, exit = exit)`.
     */
    public fun expandCollapse(): WeaveVisibilityMotion =
        if (reduced) {
            quickPair
        } else {
            WeaveVisibilityMotion(
                expandVertically(resize(), expandFrom = Alignment.Top) + fadeIn(enter()),
                shrinkVertically(resize(), shrinkTowards = Alignment.Top) + fadeOut(enter()),
            )
        }

    /**
     * Trigger to contextual surface: an anchored menu or tooltip. It grows out of [origin] (the corner or edge
     * touching its trigger) on the gentle spring without its bounce, so it never grows past full size, and shrinks back
     * into it on the quicker `enter` spring, with its fade.
     */
    public fun popover(origin: TransformOrigin): WeaveVisibilityMotion =
        if (reduced) {
            quickPair
        } else {
            WeaveVisibilityMotion(
                scaleIn(grow(), POPOVER_START_SCALE, origin) + fadeIn(enter()),
                scaleOut(enter(), POPOVER_START_SCALE, origin) + fadeOut(enter()),
            )
        }

    /**
     * Sequential steps inside one container: sheet pages, calendar months, onboarding and wizard steps, a
     * changing label. X for siblings (forward = next), Y for stacked steps, Z for into / out of detail;
     * `forward = false` plays it backwards. Never for full-screen navigation: screens use [screenPush].
     */
    public fun sharedAxis(axis: WeaveAxis, forward: Boolean = true): ContentTransform {
        if (reduced) return transform(quickFadeIn(SWAP_GAP_MS), quickFadeOut())
        val dir = if (forward) 1 else -1
        val travel = (SHARED_AXIS_TRAVEL_DP * density).roundToInt()
        val arrive = fadeIn(after(SWAP_GAP_MS, enter()))
        val leave = fadeOut(quick())
        return when (axis) {
            WeaveAxis.X -> transform(
                slideInHorizontally(after(SWAP_GAP_MS, surface())) { dir * travel } + arrive,
                slideOutHorizontally(surface()) { -dir * travel } + leave,
            )
            WeaveAxis.Y -> transform(
                slideInVertically(after(SWAP_GAP_MS, surface())) { dir * travel } + arrive,
                slideOutVertically(surface()) { -dir * travel } + leave,
            )
            WeaveAxis.Z -> transform(
                scaleIn(after(SWAP_GAP_MS, grow()), initialScale = if (forward) 0.92f else 1.08f) + arrive,
                scaleOut(enter(), targetScale = if (forward) 1.08f else 0.92f) + leave,
            )
        }
    }

    /**
     * Insert, remove and move in a list whose items change while it is on screen. Use through the opt-in
     * `Modifier.animateWeaveItem(this, Weave.motion)`; plain scrolling lists need nothing.
     */
    public fun listItemPlacement(): WeaveListItemMotion =
        if (reduced) {
            WeaveListItemMotion(fadeIn = shortFade(), placement = null, fadeOut = shortFade())
        } else {
            WeaveListItemMotion(
                fadeIn = enter(),
                placement = spring(t.gentle.damping, t.gentle.stiffness, IntOffset.VisibilityThreshold),
                fadeOut = enter(),
            )
        }

    /**
     * Parent to modal task: a bottom sheet or full-screen sheet rising from the bottom edge (a shared Y axis) over
     * a dimming scrim, and dropping back down the same way, a little quicker, when it is dismissed.
     */
    public fun modalSheet(): WeaveOverlayMotion =
        if (reduced) {
            WeaveOverlayMotion(quickFadeIn(), quickFadeOut(), quickFadeIn(), quickFadeOut())
        } else {
            WeaveOverlayMotion(
                enter = slideInVertically(surface()) { it },
                exit = slideOutVertically(surfaceExit()) { it },
                scrimEnter = fadeIn(grow()),
                scrimExit = fadeOut(sheetExitFade()),
            )
        }

    /**
     * Interruption: a centred dialog. It settles up from just under full size as it fades in over the scrim, and
     * leaves the same way, a little quicker. It never slides: it belongs to no edge.
     */
    public fun dialog(): WeaveOverlayMotion =
        if (reduced) {
            WeaveOverlayMotion(quickFadeIn(), quickFadeOut(), quickFadeIn(), quickFadeOut())
        } else {
            WeaveOverlayMotion(
                enter = scaleIn(grow(), DIALOG_ENTER_SCALE) + fadeIn(enter()),
                exit = scaleOut(enter(), DIALOG_EXIT_SCALE) + fadeOut(enter()),
                scrimEnter = fadeIn(enter()),
                scrimExit = fadeOut(enter()),
            )
        }

    /**
     * One digit rolling when a number changes: the old digit leaves on the quick spring (up when the number grew,
     * down when it shrank) and the new one arrives on `enter` 24 ms later from the other side, each travelling 40 %
     * of the digit height without clipping. [place] is the digit's position from the right (0 = units): higher
     * places start a beat later, so digits roll one after another. For
     * `AnimatedContent(digit, transitionSpec = { Weave.motion.numberRoll(up, place) })`; `WeaveRollingNumber` does
     * this per digit.
     */
    public fun numberRoll(increasing: Boolean, place: Int = 0): ContentTransform {
        if (reduced) {
            return ContentTransform(
                quickFadeIn(SWAP_GAP_MS),
                quickFadeOut(),
                0f,
                SizeTransform(clip = false) { _, _ -> snap() },
            )
        }
        val d = if (increasing) 1 else -1
        val delay = (place.coerceIn(0, 6) * t.fastMs / 3).coerceAtMost(MAX_STAGGER_MS)
        val travel = { height: Int -> d * (height * 0.4f).roundToInt() }
        val arriveDelay = delay + SWAP_GAP_MS
        val arriveSlide = after(arriveDelay, spring(1f, t.enter.stiffness, IntOffset.VisibilityThreshold))
        val leaveSlide = after(delay, spring(1f, t.enter.stiffness * QUICK_FADE_STIFFNESS, IntOffset.VisibilityThreshold))
        return ContentTransform(
            slideInVertically(arriveSlide) { travel(it) } +
                fadeIn(after(arriveDelay, enter())),
            slideOutVertically(leaveSlide) { -travel(it) } +
                fadeOut(after(delay, quick())),
            0f,
            SizeTransform(clip = false) { _, _ -> snap() },
        )
    }

    /**
     * A slow opacity wave for an indeterminate indicator that would otherwise sit frozen under reduce motion.
     * It is only for that reduced-motion presentation; an ordinary spinner uses [spin].
     */
    public fun calmFade(): InfiniteRepeatableSpec<Float> =
        infiniteRepeatable(tween(t.deliberateMs * 2, easing = t.standardEasing), RepeatMode.Reverse)

    /** Scale of a pressed item (1 under reduced motion). */
    internal val pressScale: Float get() = if (reduced) 1f else t.pressScale

}

/**
 * Real time for an animation whose length is the message: [WeaveMotion.countdown] and nothing else. Compose plays
 * every animation in a single frame when the system's animation scale is 0, which for a countdown would throw away
 * the only thing it says — how long is left. A screen that shows one runs it in this context:
 *
 * ```kotlin
 * val countdown = Weave.motion.countdown(Weave.timing.undoWindow)
 * LaunchedEffect(restart) { withContext(WeaveRealTimeMotion) { remaining.animateTo(0f, countdown) } }
 * ```
 *
 * Allowed only where the time itself is the information: an undo window, a resend cooldown, a timer, a deadline.
 * Not for decoration — a spinner, a reveal, a press ripple, a screen transition — where the system setting is the
 * person asking for no motion, and the answer is to stop.
 */
public object WeaveRealTimeMotion : MotionDurationScale {
    override val scaleFactor: Float get() = 1f
}
