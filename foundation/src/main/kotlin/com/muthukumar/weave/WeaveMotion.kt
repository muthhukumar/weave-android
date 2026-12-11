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

    /** Things arriving: decelerates into place. */
    @WeaveMotionApi("enter")
    public fun <T> enter(): FiniteAnimationSpec<T> = if (reduced) snap() else tween(t.baseMs, easing = t.enterEasing)

    /** Things leaving: accelerates away, shorter than enter. */
    @WeaveMotionApi("exit")
    public fun <T> exit(): FiniteAnimationSpec<T> = if (reduced) snap() else tween(t.fastMs, easing = t.exitEasing)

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

    /** Attention loop: loading glyphs, thinking dots. There and back. */
    @WeaveMotionApi("pulse")
    public fun <T> pulse(): InfiniteRepeatableSpec<T> =
        if (reduced) still() else infiniteRepeatable(tween(t.deliberateMs * 2, easing = t.standardEasing), RepeatMode.Reverse)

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
                fadeIn(tween(t.baseMs - out, delayMillis = out, easing = t.enterEasing)),
                fadeOut(tween(out, easing = t.exitEasing)),
            )
        }

    /** Revealing a section: grows and fades in. For `AnimatedVisibility(enter = …)`. */
    @WeaveMotionApi("expand")
    public fun expand(): EnterTransition =
        if (reduced) quickFadeIn() else expandVertically(gentle<IntSize>()) + fadeIn(enter())

    /** Hiding a section: shrinks and fades out. For `AnimatedVisibility(exit = …)`. */
    @WeaveMotionApi("collapse")
    public fun collapse(): ExitTransition =
        if (reduced) quickFadeOut() else shrinkVertically(gentle<IntSize>()) + fadeOut(exit())

    /**
     * Moving between related screens: X for siblings (forward = next), Y for stacked steps, Z for
     * going into / out of detail. `forward = false` plays it backwards.
     */
    @WeaveMotionApi("sharedAxis")
    public fun sharedAxis(axis: WeaveAxis, forward: Boolean = true): ContentTransform {
        if (reduced) return transform(quickFadeIn(), quickFadeOut())
        val dir = if (forward) 1 else -1
        val enterFade = fadeIn(tween(t.baseMs, delayMillis = t.baseMs / 4, easing = t.enterEasing))
        val exitFade = fadeOut(tween(t.baseMs / 3, easing = t.exitEasing))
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
            WeaveListItemMotion(fadeIn = enter(), placement = gentle(), fadeOut = exit())
        }

    /** A bottom sheet or dialog sliding up over a fading scrim. */
    @WeaveMotionApi("sheet")
    public fun sheet(): WeaveSheetMotion =
        if (reduced) {
            WeaveSheetMotion(quickFadeIn(), quickFadeOut(), quickFadeIn(), quickFadeOut())
        } else {
            WeaveSheetMotion(
                enter = slideInVertically(tween(t.slowMs, easing = t.enterEasing)) { it },
                exit = slideOutVertically(tween(t.baseMs, easing = t.exitEasing)) { it },
                scrimEnter = fadeIn(tween(t.slowMs, easing = t.standardEasing)),
                scrimExit = fadeOut(tween(t.baseMs, easing = t.exitEasing)),
            )
        }

    /**
     * Digits rolling when a number changes: up when it grew, down when it shrank.
     * For `AnimatedContent(targetState = n, transitionSpec = { Weave.motion.numberRoll(targetState > initialState) })`.
     */
    @WeaveMotionApi("numberRoll")
    public fun numberRoll(increasing: Boolean): ContentTransform {
        if (reduced) return transform(quickFadeIn(), quickFadeOut())
        val d = if (increasing) 1 else -1
        return transform(
            slideInVertically(tween(t.baseMs, easing = t.enterEasing)) { d * it } + fadeIn(tween(t.baseMs, easing = t.enterEasing)),
            slideOutVertically(tween(t.baseMs, easing = t.exitEasing)) { -d * it } + fadeOut(tween(t.fastMs, easing = t.exitEasing)),
        )
    }

    /** Scale of a pressed item; used by [pressFeedback]. */
    internal val pressScale: Float get() = if (reduced) 1f else t.pressScale

    // endregion
}
