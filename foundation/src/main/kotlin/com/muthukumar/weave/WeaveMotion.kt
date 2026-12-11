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
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize

/**
 * Marks a public motion API. `name` must match an entry in tokens/motion.json whose status is
 * `named-in-spec` or `approved` (checked by the architecture tests). New motions are added only in Weave,
 * as `proposed`, and become public only after the user approves them from the catalog app's Motion screen.
 */
@Target(AnnotationTarget.FUNCTION, AnnotationTarget.PROPERTY)
@Retention(AnnotationRetention.BINARY)
public annotation class WeaveMotionApi(val name: String)

/** A spring from the theme's tokens. */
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
    val exitEasing: Easing,
    val snappy: WeaveSpringTokens,
    val gentle: WeaveSpringTokens,
    val bouncy: WeaveSpringTokens,
    val drag: WeaveSpringTokens,
    /** Scale of a pressed item (1.0 = no scale). */
    val pressScale: Float,
)

/** Size a screen settles from when it opens (just under full) and when back reveals it (just over). */
private const val IN_PLACE_SCALE_IN = 0.97f
private const val IN_PLACE_SCALE_BACK = 1.03f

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
 * Every animation in a Weave app comes from here: `Weave.motion.enter()`, `Weave.motion.fadeThrough()`…
 * Values come from the current theme. When reduce motion is on (system "remove animations" or the app's
 * override on its theme), movement snaps to its end and transitions become short fades; no caller checks
 * the setting itself. Never use tween/spring/keyframes or a millisecond literal outside Weave.
 */
@Stable
public class WeaveMotion internal constructor(
    private val t: WeaveMotionTokens,
    /** True when reduce motion is on. Read-only information; specs already account for it. */
    public val reduced: Boolean,
) {
    // region specs

    /** Things arriving: decelerates into place. Also what leaves and reverts use: there is no separate exit spec. */
    @WeaveMotionApi("enter")
    public fun <T> enter(): FiniteAnimationSpec<T> = if (reduced) snap() else tween(t.baseMs, easing = t.enterEasing)

    /** Small state changes: toggles, checks, selection, press. */
    @WeaveMotionApi("snappy")
    public fun <T> snappy(): FiniteAnimationSpec<T> =
        if (reduced) snap() else spring(t.snappy.damping, t.snappy.stiffness)

    /** Larger layout or position changes. */
    @WeaveMotionApi("gentle")
    public fun <T> gentle(): FiniteAnimationSpec<T> =
        if (reduced) snap() else spring(t.gentle.damping, t.gentle.stiffness)

    /** A playful settle with a small overshoot. Use sparingly. */
    @WeaveMotionApi("bouncy")
    public fun <T> bouncy(): FiniteAnimationSpec<T> =
        if (reduced) snap() else spring(t.bouncy.damping, t.bouncy.stiffness)

    /**
     * Following a finger, and settling on release. Stays a spring under reduce motion because the user
     * is moving the thing directly.
     */
    @WeaveMotionApi("drag")
    public fun <T> drag(): FiniteAnimationSpec<T> = spring(t.drag.damping, t.drag.stiffness)

    /** Colour and theme cross-fades. */
    @WeaveMotionApi("color")
    public fun <T> color(): FiniteAnimationSpec<T> = if (reduced) snap() else tween(t.slowMs, easing = t.standardEasing)

    // endregion
    // region loops (for rememberInfiniteTransition; under reduce motion they hold still at the start value)

    /** A loop whose value never leaves its start: what every loop becomes under reduce motion. */
    private fun <T> still(): InfiniteRepeatableSpec<T> = infiniteRepeatable(tween(t.deliberateMs, easing = { 0f }))

    /** Slow continuous loop for custom drawing (Tide's swell, Northstar's star): there and back. */
    @WeaveMotionApi("ambientLoop")
    public fun <T> ambientLoop(): InfiniteRepeatableSpec<T> =
        if (reduced) still() else infiniteRepeatable(tween(t.deliberateMs * 8, easing = t.standardEasing), RepeatMode.Reverse)

    /** Attention loop: a slow, even breath there and back (loading glyphs, a live dot). */
    @WeaveMotionApi("pulse")
    public fun <T> pulse(): InfiniteRepeatableSpec<T> =
        if (reduced) still() else infiniteRepeatable(tween(t.deliberateMs * 4, easing = t.standardEasing), RepeatMode.Reverse)

    /** Steady rotation, 0 → 1 turn, for spinners and indeterminate rings. */
    @WeaveMotionApi("spin")
    public fun <T> spin(): InfiniteRepeatableSpec<T> =
        if (reduced) still() else infiniteRepeatable(tween(t.deliberateMs * 3, easing = LinearEasing))

    /** A highlight sweeping across loading placeholders, start → end, then again. */
    @WeaveMotionApi("shimmer")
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
    @WeaveMotionApi("fadeThrough")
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

    /** Revealing a section: grows and fades in. For `AnimatedVisibility(enter = …)`. */
    @WeaveMotionApi("expand")
    public fun expand(): EnterTransition =
        if (reduced) quickFadeIn() else expandVertically(gentle<IntSize>()) + fadeIn(enter())

    /** Hiding a section: shrinks and fades away together on the gentle spring. For `AnimatedVisibility(exit = …)`. */
    @WeaveMotionApi("collapse")
    public fun collapse(): ExitTransition =
        if (reduced) quickFadeOut() else shrinkVertically(gentle<IntSize>()) + fadeOut(gentle())

    /**
     * Opening or leaving a screen without moving it across the display: the old screen drops away in a
     * blink and the new one fades in where it is, settling from a very slightly different size (opening:
     * a little smaller; `forward = false`: a little larger, so back is the counterpart, not a rewind).
     * The old screen clears fast enough that the two never show together as a double exposure, and a
     * ground of the screens' own colour stays behind them (see `WeaveScreens`), so no other background
     * flashes. Nothing slides or changes size. Use through `WeaveScreens`, or in
     * `AnimatedContent(transitionSpec = { Weave.motion.inPlace(forward) })`.
     */
    @WeaveMotionApi("inPlace")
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
     * Moving between related screens: X for siblings (forward = next), Y for stacked steps, Z for
     * going into / out of detail. `forward = false` plays it backwards.
     */
    @WeaveMotionApi("sharedAxis")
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

    /** List insert, remove and move. Use through `Modifier.animateWeaveItem(this, Weave.motion)`. */
    @WeaveMotionApi("listItemPlacement")
    public fun listItemPlacement(): WeaveListItemMotion =
        if (reduced) {
            WeaveListItemMotion(fadeIn = tween(t.instantMs), placement = null, fadeOut = tween(t.instantMs))
        } else {
            WeaveListItemMotion(fadeIn = enter(), placement = gentle(), fadeOut = gentle())
        }

    /** A bottom sheet or dialog sliding up over a fading scrim. */
    @WeaveMotionApi("sheet")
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
    @WeaveMotionApi("numberRoll")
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

    /** Scale of a pressed item; used by [pressFeedback]. */
    internal val pressScale: Float get() = if (reduced) 1f else t.pressScale

    // endregion
}
