package com.muthukumar.weave

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.InfiniteRepeatableSpec
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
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
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize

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
    /** Spatial: small controls. */
    val snappy: WeaveSpringTokens,
    /** Spatial: larger layout changes. */
    val gentle: WeaveSpringTokens,
    /** Effects: opacity of arriving and departing things. Damping 1.0. */
    val enter: WeaveSpringTokens,
    /** Effects: colour, border and theme cross-fades. Damping 1.0. */
    val color: WeaveSpringTokens,
    /** Scale of a pressed item (1.0 = no scale). */
    val pressScale: Float,
)

/** Size a screen settles from when it opens (just under full) and when back reveals it (just over). */
private const val IN_PLACE_SCALE_IN = 0.97f
private const val IN_PLACE_SCALE_BACK = 1.03f

/** Size a popover grows from and shrinks back to. */
private const val POPOVER_START_SCALE = 0.8f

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

/** Enter/exit for a sheet or dialog and its scrim. */
@Immutable
public data class WeaveSheetMotion(
    val enter: EnterTransition,
    val exit: ExitTransition,
    val scrimEnter: EnterTransition,
    val scrimExit: ExitTransition,
)

/**
 * Weave's closed motion vocabulary. Every animation in a Weave app comes from here; values are tuned per
 * theme. Never use tween/spring/keyframes or a millisecond literal outside Weave.
 *
 * - Spatial springs, for movement, size and scale: [snappy] (small controls), [gentle] (larger layout).
 * - Effects springs, for opacity and colour, never overshoot: [enter] (arriving and leaving: there is no
 *   exit curve), [color].
 * - Loops, for `rememberInfiniteTransition`: [pulse], [spin], [shimmer], [ambientLoop].
 * - Transitions: [inPlace] (screens), [sheet], [popover], [fadeThrough], [expandCollapse], [numberRoll],
 *   and [sharedAxis] for paging between siblings inside one container.
 *
 * Reduce motion (the system "Remove animations" setting or the app's override on its theme) is handled
 * here, so no caller checks it: spatial springs snap (zero travel), effects become a short `instant` fade
 * (never a cut), loops hold still at their start value, and transitions become short fades.
 */
@Stable
public class WeaveMotion internal constructor(
    private val t: WeaveMotionTokens,
    /** True when reduce motion is on. Read-only information; specs already account for it. */
    public val reduced: Boolean,
) {
    // region specs

    /** Spatial: small controls (switches, checkboxes, press scale, the segmented pill). */
    public fun <T> snappy(): FiniteAnimationSpec<T> =
        if (reduced) snap() else spring(t.snappy.damping, t.snappy.stiffness)

    /** Spatial: larger layout changes (sheets, accordions, screen settle, list reorder). */
    public fun <T> gentle(): FiniteAnimationSpec<T> =
        if (reduced) snap() else spring(t.gentle.damping, t.gentle.stiffness)

    /**
     * Effects: opacity of things arriving and departing (overlays, revealed content). A spring with no
     * overshoot. Leaving and reverting use it too: there is no exit curve.
     */
    public fun <T> enter(): FiniteAnimationSpec<T> = if (reduced) shortFade() else spring(1f, t.enter.stiffness)

    /** Effects: colour, border and theme cross-fades. A spring with no overshoot. */
    public fun <T> color(): FiniteAnimationSpec<T> = if (reduced) shortFade() else spring(1f, t.color.stiffness)

    /** What effects become under reduce motion: a short fade, never an instant cut. */
    private fun <T> shortFade(): FiniteAnimationSpec<T> = tween(t.instantMs)

    // endregion
    // region loops (for rememberInfiniteTransition; under reduce motion they hold still at the start value)

    /** A loop whose value never leaves its start: what every loop becomes under reduce motion. */
    private fun <T> still(): InfiniteRepeatableSpec<T> = infiniteRepeatable(tween(t.deliberateMs, easing = { 0f }))

    /** Slow continuous loop for custom drawing (Tide's swell, Northstar's star): there and back. */
    public fun <T> ambientLoop(): InfiniteRepeatableSpec<T> =
        if (reduced) still() else infiniteRepeatable(tween(t.deliberateMs * 8, easing = t.standardEasing), RepeatMode.Reverse)

    /** Attention loop: a slow, even breath there and back (loading glyphs, a live dot). */
    public fun <T> pulse(): InfiniteRepeatableSpec<T> =
        if (reduced) still() else infiniteRepeatable(tween(t.deliberateMs * 4, easing = t.standardEasing), RepeatMode.Reverse)

    /** Steady rotation, 0 → 1 turn, for spinners and indeterminate rings. */
    public fun <T> spin(): InfiniteRepeatableSpec<T> =
        if (reduced) still() else infiniteRepeatable(tween(t.deliberateMs * 3, easing = LinearEasing))

    /** A highlight sweeping across loading placeholders, start → end, then again. */
    public fun <T> shimmer(): InfiniteRepeatableSpec<T> =
        if (reduced) still() else infiniteRepeatable(tween(t.deliberateMs * 4, easing = t.standardEasing))

    // endregion
    // region transitions

    private fun quickFadeIn(): EnterTransition = fadeIn(tween(t.instantMs))
    private fun quickFadeOut(): ExitTransition = fadeOut(tween(t.instantMs))
    private fun <T> enterTween(ms: Int, delay: Int = 0): FiniteAnimationSpec<T> = tween(ms, delayMillis = delay, easing = t.enterEasing)
    private fun sizeTransform(): SizeTransform = SizeTransform(clip = false) { _, _ -> gentle() }

    /** Enter + exit with Weave's size transform (never Compose's default spring). */
    private fun transform(enter: EnterTransition, exit: ExitTransition): ContentTransform =
        ContentTransform(targetContentEnter = enter, initialContentExit = exit, targetContentZIndex = 0f, sizeTransform = sizeTransform())

    /**
     * Swapping whole content (tabs, loading → list): the old content leaves first, then the new arrives,
     * so two half-transparent layouts never overlap. For `AnimatedContent(transitionSpec = { Weave… })`.
     */
    public fun fadeThrough(): ContentTransform =
        if (reduced) {
            transform(quickFadeIn(), quickFadeOut())
        } else {
            val out = t.baseMs * 3 / 10
            transform(
                fadeIn(enterTween(t.baseMs - out, delay = out)),
                fadeOut(tween(out, easing = t.enterEasing)),
            )
        }

    /**
     * Switching whole screens in place (bottom-nav tabs; `WeaveTabScreens` uses it): the new screen fades in
     * over the old one, which stays fully drawn until the new one is opaque. The page never empties, so
     * nothing flashes; give each screen an opaque ground. For small swaps inside a screen use [fadeThrough].
     */
    public fun tabSwitch(): ContentTransform {
        val ms = if (reduced) t.instantMs else t.baseMs * 7 / 10
        return ContentTransform(
            targetContentEnter = if (reduced) quickFadeIn() else fadeIn(enterTween(ms)),
            // The old screen stays fully drawn until the new one is opaque, then leaves in one frame unseen.
            // (An alpha 1 → 1 "hold" would be dropped at once as already finished: a blank frame.)
            initialContentExit = fadeOut(tween(durationMillis = 1, delayMillis = ms)),
            targetContentZIndex = 1f,
            sizeTransform = null,
        )
    }

    /**
     * Revealing and hiding a section (accordions, form sections): it grows and fades in, then shrinks and
     * fades away, on the gentle spring with an `enter` fade.
     * `val (enter, exit) = Weave.motion.expandCollapse()`, then `AnimatedVisibility(open, enter = enter, exit = exit)`.
     */
    public fun expandCollapse(): WeaveVisibilityMotion =
        if (reduced) {
            WeaveVisibilityMotion(quickFadeIn(), quickFadeOut())
        } else {
            WeaveVisibilityMotion(
                expandVertically(gentle<IntSize>()) + fadeIn(enter()),
                shrinkVertically(gentle<IntSize>()) + fadeOut(enter()),
            )
        }

    /**
     * An anchored menu or tooltip: it grows out of [origin] (the corner or edge touching its trigger) and
     * shrinks back into it, scale and fade together on the `enter` spring, so it never grows past full size.
     */
    public fun popover(origin: TransformOrigin): WeaveVisibilityMotion =
        if (reduced) {
            WeaveVisibilityMotion(quickFadeIn(), quickFadeOut())
        } else {
            WeaveVisibilityMotion(
                scaleIn(enter(), POPOVER_START_SCALE, origin) + fadeIn(enter()),
                scaleOut(enter(), POPOVER_START_SCALE, origin) + fadeOut(enter()),
            )
        }

    /**
     * Opening or leaving a screen without moving it across the display: the old screen drops away in a
     * blink and the new one fades in where it is, settling from a very slightly different size (opening:
     * a little smaller; `forward = false`: a little larger, so back is the counterpart, not a rewind).
     * The old screen clears fast enough that the two never show together as a double exposure, and a
     * ground of the screens' own colour stays behind them (see `WeaveScreens`), so no other background
     * flashes. Nothing slides or changes size. Use through `WeaveScreens`, or in
     * `AnimatedContent(transitionSpec = { Weave.motion.inPlace(forward) })`.
     */
    public fun inPlace(forward: Boolean): ContentTransform {
        if (reduced) return ContentTransform(quickFadeIn(), quickFadeOut(), 0f, sizeTransform = null)
        val from = if (forward) IN_PLACE_SCALE_IN else IN_PLACE_SCALE_BACK
        return ContentTransform(
            fadeIn(tween(t.baseMs, easing = t.standardEasing)) + scaleIn(gentle(), initialScale = from),
            fadeOut(tween(t.instantMs, easing = t.enterEasing)),
            targetContentZIndex = 0f,
            sizeTransform = null,
        )
    }

    /**
     * Paging between siblings inside one container: sheet pages, calendar months, wizard steps, a
     * changing label. X for siblings (forward = next), Y for stacked steps, Z for into / out of detail;
     * `forward = false` plays it backwards. Never for full-screen navigation: screens use [inPlace].
     */
    public fun sharedAxis(axis: WeaveAxis, forward: Boolean = true): ContentTransform {
        if (reduced) return transform(quickFadeIn(), quickFadeOut())
        val dir = if (forward) 1 else -1
        val enterFade = fadeIn(enterTween(t.baseMs, delay = t.baseMs / 4))
        val exitFade = fadeOut(tween(t.baseMs / 3, easing = t.enterEasing))
        return when (axis) {
            WeaveAxis.X -> transform(
                slideInHorizontally(tween(t.slowMs, easing = t.standardEasing)) { dir * it / 8 } + enterFade,
                slideOutHorizontally(tween(t.slowMs, easing = t.standardEasing)) { -dir * it / 8 } + exitFade,
            )
            WeaveAxis.Y -> transform(
                slideInVertically(tween(t.slowMs, easing = t.standardEasing)) { dir * it / 8 } + enterFade,
                slideOutVertically(tween(t.slowMs, easing = t.standardEasing)) { -dir * it / 8 } + exitFade,
            )
            WeaveAxis.Z -> transform(
                scaleIn(tween(t.slowMs, easing = t.standardEasing), initialScale = if (forward) 0.92f else 1.08f) + enterFade,
                scaleOut(tween(t.slowMs, easing = t.standardEasing), targetScale = if (forward) 1.08f else 0.92f) + exitFade,
            )
        }
    }

    /**
     * Insert, remove and move in a list whose items change while it is on screen. Use through the opt-in
     * `Modifier.animateWeaveItem(this, Weave.motion)`; plain scrolling lists need nothing.
     */
    public fun listItemPlacement(): WeaveListItemMotion =
        if (reduced) {
            WeaveListItemMotion(fadeIn = tween(t.instantMs), placement = null, fadeOut = tween(t.instantMs))
        } else {
            WeaveListItemMotion(fadeIn = enter(), placement = gentle(), fadeOut = gentle())
        }

    /** A bottom sheet or dialog sliding up over a fading scrim. */
    public fun sheet(): WeaveSheetMotion =
        if (reduced) {
            WeaveSheetMotion(quickFadeIn(), quickFadeOut(), quickFadeIn(), quickFadeOut())
        } else {
            WeaveSheetMotion(
                enter = slideInVertically(enterTween(t.slowMs)) { it },
                exit = slideOutVertically(enterTween(t.slowMs)) { it },
                scrimEnter = fadeIn(enterTween(t.slowMs)),
                scrimExit = fadeOut(enterTween(t.slowMs)),
            )
        }

    /**
     * One digit rolling when a number changes: the old digit moves out (up when the number grew, down when
     * it shrank) as the new one moves in from the other side, clipped to the digit's box. [place] is the
     * digit's position from the right (0 = units): higher places start a beat later, so digits roll one
     * after another. For `AnimatedContent(digit, transitionSpec = { Weave.motion.numberRoll(up, place) })`;
     * `WeaveNumber` does this per digit.
     */
    public fun numberRoll(increasing: Boolean, place: Int = 0): ContentTransform {
        if (reduced) return ContentTransform(quickFadeIn(), quickFadeOut(), 0f, SizeTransform(clip = true))
        val d = if (increasing) 1 else -1
        val delay = place.coerceIn(0, 6) * t.fastMs / 3
        val roll = tween<IntOffset>(t.slowMs, delayMillis = delay, easing = t.standardEasing)
        return ContentTransform(
            slideInVertically(roll) { d * it } + fadeIn(tween(t.slowMs, delayMillis = delay, easing = t.standardEasing)),
            slideOutVertically(roll) { -d * it } + fadeOut(tween(t.slowMs, delayMillis = delay, easing = t.standardEasing)),
            0f,
            SizeTransform(clip = true) { _, _ -> snap() },
        )
    }

    /** Scale of a pressed item (1 under reduced motion). */
    internal val pressScale: Float get() = if (reduced) 1f else t.pressScale

    // endregion
}
