package com.muthukumar.weave

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TwoWayConverter
import androidx.compose.animation.core.VectorConverter
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.MotionDurationScale
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.test.junit4.createComposeRule
import com.muthukumar.weave.preview.TemplateTheme
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import kotlin.math.sqrt
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * The three 0.2 motion additions: what each spec does to its value, what it becomes under reduce motion, and the
 * one behaviour a spec cannot carry (a countdown must not be skipped when the system turns animations off).
 */
@RunWith(RobolectricTestRunner::class)
class WeaveMotionTest {
    @get:Rule val compose = createComposeRule()

    private val tokens = TemplateTheme.definition.motion

    private fun motion(reduced: Boolean = false) = WeaveMotion(tokens, reduced, density = 1f)


    /** flip() drives a 0→1 progress on the theme's gentle spring: full travel, no bounce past the end. */
    @Test
    fun flipTravelsTheWholeProgressOnTheGentleSpring() {
        val spec = motion().flip()
        assertEquals(0f, sample(spec, 0f), 0.001f)
        // A turn that overshoots would show the back face before the card has finished moving.
        val frames = (0..20).map { sample(spec, it / 10f) }
        assertTrue("the turn never reaches the second face: ${frames.last()}", frames.last() > 0.999f)
        assertTrue("the turn overshoots the second face: ${frames.max()}", frames.max() <= 1.0001f)
        val halfway = sample(spec, 0.5f)
        assertTrue("halfway is $halfway", halfway > 0.5f && halfway < 1f)
        assertTrue(
            "the flip is a spring, not the instant fade (${durationMillis(spec)} ms)",
            durationMillis(spec) > tokens.instantMs,
        )
    }

    /** Under reduce motion the value is still animated: a cross-fade that is seen, not a one-frame cut. */
    @Test
    fun flipUnderReduceMotionFadesInsteadOfCutting() {
        val spec = motion(reduced = true).flip()
        assertEquals("the fade must last the theme's instant duration", tokens.instantMs.toDouble(), durationMillis(spec), 0.5)
        assertEquals(0f, sample(spec, 0f), 0.001f)
        assertEquals(1f, sample(spec, 1f), 0.001f)
        val halfway = sample(spec, 0.5f)
        assertTrue("the faces cut instead of fading: halfway is $halfway", halfway > 0.2f && halfway < 0.8f)
    }

    /** Isolated motion: a composed flip under reduce motion is still mid-fade after one frame, and done by its end. */
    @Test
    fun aComposedFlipUnderReduceMotionIsStillFadingAfterOneFrame() {
        val turn = Animatable(0f)
        val spec = motion(reduced = true).flip()
        compose.mainClock.autoAdvance = false
        compose.setContent {
            WeaveTheme(TemplateTheme.definition, reduceMotion = true) {
                LaunchedEffect(Unit) { turn.animateTo(1f, spec) }
            }
        }
        compose.mainClock.advanceTimeByFrame()
        assertTrue("the flip cut to its end in one frame", turn.value < 0.5f)
        compose.mainClock.advanceTimeBy(tokens.instantMs + 100L)
        assertEquals(1f, turn.value, 0.001f)
    }


    /** A one-second countdown is exact at 0, 25, 50 and 100%: a straight line, not an eased approximation. */
    @Test
    fun aOneSecondCountdownIsExactAtItsQuarterPoints() {
        assertCountdownIsLinear(motion().countdown(1_000), expectedMillis = 1_000)
    }

    /** The same for the 30 s a resend cooldown uses: the longer duration moves nothing off the line. */
    @Test
    fun aThirtySecondCountdownIsExactAtItsQuarterPoints() {
        assertCountdownIsLinear(motion().countdown(30_000), expectedMillis = 30_000)
    }

    /** A countdown says how long is left, so reduce motion leaves it running at its real length. */
    @Test
    fun countdownKeepsRunningUnderReduceMotion() {
        assertCountdownIsLinear(motion(reduced = true).countdown(1_000), expectedMillis = 1_000)
        assertCountdownIsLinear(motion(reduced = true).countdown(30_000), expectedMillis = 30_000)
    }

    /** A countdown of nothing, or of a negative span (a clock that already passed), finishes instead of throwing. */
    @Test
    fun aZeroOrNegativeCountdownCompletesInsteadOfCrashing() {
        for (millis in listOf(0L, -1L, -30_000L)) {
            val spec = motion().countdown(millis)
            assertEquals("$millis ms", 0L, durationMillis(spec).toLong())
            assertEquals("$millis ms", 1f, sample(spec, 1f), 0.001f)
        }
    }

    /**
     * The behaviour the KDoc promises: with the system animator duration scale at 0, Compose plays the whole
     * countdown in one frame. This is why a screen showing one supplies a real-time scale.
     */
    @Test
    fun atSystemScaleZeroComposeCompletesACountdownInOneFrame() {
        val remaining = Animatable(1f)
        val spec = motion().countdown(1_000)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            WeaveTheme(TemplateTheme.definition, reduceMotion = false) {
                LaunchedEffect(Unit) {
                    withContext(NoAnimationScale) { remaining.animateTo(0f, spec) }
                }
            }
        }
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeByFrame()
        assertEquals("the countdown was not skipped", 0f, remaining.value, 0.001f)
    }

    /** The remedy in the KDoc: WeaveRealTimeMotion keeps the countdown on its real length under a zero system scale. */
    @Test
    fun weaveRealTimeMotionKeepsTheCountdownRunningUnderAZeroSystemScale() {
        val remaining = Animatable(1f)
        val spec = motion().countdown(1_000)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            WeaveTheme(TemplateTheme.definition, reduceMotion = false) {
                LaunchedEffect(Unit) {
                    withContext(NoAnimationScale) {
                        withContext(WeaveRealTimeMotion) { remaining.animateTo(0f, spec) }
                    }
                }
            }
        }
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeBy(500L)
        assertEquals("halfway", 0.5f, remaining.value, 0.1f)
    }

    /** A composed countdown under reduce motion moves at real time: it is not snapped, and not sped up. */
    @Test
    fun aComposedCountdownUnderReduceMotionRunsAtRealTime() {
        val remaining = Animatable(1f)
        val spec = motion(reduced = true).countdown(1_000)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            WeaveTheme(TemplateTheme.definition, reduceMotion = true) {
                LaunchedEffect(Unit) { remaining.animateTo(0f, spec) }
            }
        }
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeBy(500L)
        assertEquals("halfway", 0.5f, remaining.value, 0.1f)
        compose.mainClock.advanceTimeBy(600L)
        assertEquals(0f, remaining.value, 0.001f)
    }


    /** sharedBounds() moves the container on the theme's spring: a slow lane for a card growing into its detail. */
    @Test
    fun sharedBoundsTravelsBetweenTheTwoBoundsOnTheGentleSpring() {
        val spec = motion().sharedBounds().createAnimationSpec(CARD, DETAIL)
        assertTrue("nothing to animate", durationMillis(spec, Rect.VectorConverter, CARD, DETAIL) > 0)
        val start = sample(spec, Rect.VectorConverter, CARD, DETAIL, 0f)
        val end = sample(spec, Rect.VectorConverter, CARD, DETAIL, 1f)
        assertEquals(CARD.left, start.left, 0.001f)
        assertEquals(CARD.bottom, start.bottom, 0.001f)
        assertEquals(DETAIL.left, end.left, 0.5f)
        assertEquals(DETAIL.bottom, end.bottom, 0.5f)
        // A spring crosses the gap early and settles; at least one frame in between must show a container part way.
        val between = (1..9).map { sample(spec, Rect.VectorConverter, CARD, DETAIL, it / 10f) }
        assertTrue("the bounds jumped straight to the detail: $between", between.any { it.left > CARD.left + 1f && it.left < DETAIL.left - 1f })
    }

    /** Under reduce motion nothing moves: the bounds jump to the detail, and the caller's cross-fade does the rest. */
    @Test
    fun sharedBoundsUnderReduceMotionDoesNotMoveTheBounds() {
        val spec = motion(reduced = true).sharedBounds().createAnimationSpec(CARD, DETAIL)
        assertEquals("the container still travels", 0.0, durationMillis(spec, Rect.VectorConverter, CARD, DETAIL), 0.001)
        assertEquals(DETAIL, sample(spec, Rect.VectorConverter, CARD, DETAIL, 0f))
    }


    /** bouncy() is the springy spatial spring: it passes its target a little and settles back on 1. */
    @Test
    fun bouncyOvershootsAndSettlesOnOne() {
        val spec = motion().bouncy<Float>()
        assertEquals(0f, sample(spec, 0f), 0.0001f)
        val frames = (0..40).map { sample(spec, it / 20f) }
        assertTrue("the bouncy spring never overshoots: ${frames.max()}", frames.max() > 1.01f)
        assertEquals(1f, frames.last(), 0.01f)
    }

    /** gentle() is the theme's plain SpringSpec, equal on every read so transitions keep it when interrupted. */
    @Test
    fun gentleIsThePlainThemeSpring() {
        val first = motion().gentle<Float>()
        val second = motion().gentle<Float>()
        assertEquals("gentle() returns unequal specs", first, second)
        assertTrue("gentle() is not a plain SpringSpec: ${first::class}", first is SpringSpec<*>)
        val spring = first as SpringSpec<*>
        assertEquals("gentle damping", tokens.gentle.damping, spring.dampingRatio, 0f)
        assertEquals("gentle stiffness", tokens.gentle.stiffness, spring.stiffness, 0f)
    }

    /** A drag speed handed to gentle() is capped towards the target, left alone away from it, and stopped at 0 distance. */
    @Test
    fun settleVelocityCapsTowardsTheTargetAndLeavesAwayOrAtRestSafe() {
        val m = motion()
        val limit = sqrt(tokens.gentle.stiffness)
        assertEquals("towards a higher target", limit, m.settleVelocity(1f, 1_000f), 0.001f)
        assertEquals("towards a lower target", -limit, m.settleVelocity(-1f, -1_000f), 0.001f)
        assertEquals("slower than the limit is unchanged", 5f, m.settleVelocity(1f, 5f), 0.001f)
        assertEquals("away from a higher target", -500f, m.settleVelocity(1f, -500f), 0.001f)
        assertEquals("away from a lower target", 500f, m.settleVelocity(-1f, 500f), 0.001f)
        assertEquals("distance 0, positive speed", 0f, m.settleVelocity(0f, 500f), 0f)
        assertEquals("distance 0, negative speed", 0f, m.settleVelocity(0f, -500f), 0f)
        assertEquals("distance scales the limit", limit * 2.5f, m.settleVelocity(2.5f, 1_000f), 0.001f)
    }

    /** drag() is the quickest spatial spring: it settles faster than gentle() and ends on 1. */
    @Test
    fun dragSettlesFasterThanGentle() {
        val drag = motion().drag<Float>()
        val gentle = motion().gentle<Float>()
        assertTrue(
            "drag ${durationMillis(drag)} ms vs gentle ${durationMillis(gentle)} ms",
            durationMillis(drag) < durationMillis(gentle),
        )
        assertEquals(1f, sample(drag, 1f), 0.01f)
    }

    /** Under reduce motion both new spatial springs snap, like snappy and gentle. */
    @Test
    fun bouncyAndDragSnapUnderReduceMotion() {
        for (spec in listOf(motion(reduced = true).bouncy<Float>(), motion(reduced = true).drag<Float>())) {
            assertEquals(0.0, durationMillis(spec), 0.5)
            assertEquals(1f, sample(spec, 1f), 0.0001f)
        }
    }

    /** The exit curve leaves slowly and speeds up, unlike enter, and stays a theme token for swaps that use it. */
    @Test
    fun exitEasingAcceleratesOut() {
        val exit = tokens.exitEasing
        assertEquals(0f, exit.transform(0f), 0.001f)
        assertEquals(1f, exit.transform(1f), 0.001f)
        assertTrue("exit mid-curve is ${exit.transform(0.5f)}", exit.transform(0.5f) < 0.35f)
        assertTrue("exit is not the enter curve", exit.transform(0.25f) < tokens.enterEasing.transform(0.25f))
    }

    /** screenPush keeps the z-order and changes no size; reduce motion still fades in and out. */
    @Test
    fun screenPushKeepsZIndexAndChangesNoSize() {
        val forward = motion().screenPush(forward = true)
        assertEquals(1f, forward.targetContentZIndex, 0f)
        assertNull(forward.sizeTransform)
        val back = motion().screenPush(forward = false)
        assertEquals(-1f, back.targetContentZIndex, 0f)
        assertNull(back.sizeTransform)
        assertTrue("reduce-motion forward push has no fade in", motion(reduced = true).screenPush(forward = true).targetContentEnter != androidx.compose.animation.EnterTransition.None)
        assertTrue("reduce-motion back push has no fade out", motion(reduced = true).screenPush(forward = false).initialContentExit != androidx.compose.animation.ExitTransition.None)
    }


    private fun assertCountdownIsLinear(spec: FiniteAnimationSpec<Float>, expectedMillis: Long) {
        assertEquals("$expectedMillis ms", expectedMillis.toDouble(), durationMillis(spec), 0.5)
        assertEquals("at 0%", 0f, sample(spec, 0f), 0.001f)
        assertEquals("at 25%", 0.25f, sample(spec, 0.25f), 0.001f)
        assertEquals("at 50%", 0.5f, sample(spec, 0.5f), 0.001f)
        assertEquals("at 100%", 1f, sample(spec, 1f), 0.001f)
    }

    private fun durationMillis(spec: FiniteAnimationSpec<Float>): Double =
        durationMillis(spec, Float.VectorConverter, 0f, 1f)

    private fun <T, V : AnimationVector> durationMillis(spec: FiniteAnimationSpec<T>, converter: TwoWayConverter<T, V>, from: T, to: T): Double {
        val vector = spec.vectorize(converter)
        val start = converter.convertToVector(from)
        return vector.getDurationNanos(start, converter.convertToVector(to), start) / 1_000_000.0
    }

    private fun sample(spec: FiniteAnimationSpec<Float>, fraction: Float): Float =
        sample(spec, Float.VectorConverter, 0f, 1f, fraction)

    private fun <T, V : AnimationVector> sample(spec: FiniteAnimationSpec<T>, converter: TwoWayConverter<T, V>, from: T, to: T, fraction: Float): T {
        val vector = spec.vectorize(converter)
        val start = converter.convertToVector(from)
        val end = converter.convertToVector(to)
        val duration = vector.getDurationNanos(start, end, start)
        return converter.convertFromVector(vector.getValueFromNanos((duration * fraction).toLong(), start, end, start))
    }

    /** The system "animations off": every Compose animation gets one frame. */
    private object NoAnimationScale : MotionDurationScale {
        override val scaleFactor: Float = 0f
    }

    private companion object {
        val CARD = Rect(0f, 0f, 120f, 72f)
        val DETAIL = Rect(40f, 40f, 360f, 440f)
    }

}
