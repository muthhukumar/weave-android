package com.muthukumar.weave.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterExitState
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveDurationStyle
import com.muthukumar.weave.WeaveFormat
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.weaveHidden
import com.muthukumar.weave.weaveLiveRegion
import kotlinx.coroutines.delay
import java.time.Duration
import java.time.Instant

/**
 * The clock [WeaveCountdownText] reads; null uses the device clock. Tests pin it so the countdown never depends
 * on when the test runs.
 */
internal val LocalWeaveCountdownNow = staticCompositionLocalOf<(() -> Instant)?> { null }

/**
 * A countdown that shows the time left until [until] and then swaps to [finished] (a "Resend code" text button).
 *
 * Every value comes from until minus the current time, so after the app spends time in the background it
 * resumes with the right value at once rather than catching up tick by tick. It ticks on the second's edge,
 * rounds up (a fresh 30 seconds starts at "0:30"), and shows [finished] exactly when the time is over. An until
 * already in the past shows finished from the first frame with no animation. While finished is shown nothing
 * ticks; a new until starts the countdown over, with a fade through.
 *
 * The running text is ordinary text and is not announced each second; when finished arrives it is a polite live
 * region, announced once. Under reduce motion the swap is a short fade and size change snaps.
 *
 * @param until the instant the countdown ends.
 * @param modifier applied to the content that swaps between the countdown and finished.
 * @param format how the time left is written; the duration is rounded up to whole seconds. Defaults to
 *   "Resend in 0:30".
 * @param finished the content shown once the time is over.
 */
@WeaveComponent(
    WeaveCategory.Text,
    since = "0.2.0",
    keywords = ["countdown", "timer", "resend code", "otp", "cooldown", "time left"],
)
@Composable
public fun WeaveCountdownText(
    until: Instant,
    modifier: Modifier = Modifier,
    format: (Duration) -> String = { "Resend in ${WeaveFormat.duration(it, WeaveDurationStyle.Clock)}" },
    finished: @Composable () -> Unit,
) {
    val localClock = LocalWeaveCountdownNow.current
    val clock by rememberUpdatedState(localClock)
    var now by remember(until) { mutableStateOf(nowFrom(clock)) }
    val startedRunning = remember(until) { Duration.between(now, until).isPositive }
    val owner = LocalLifecycleOwner.current
    var inFront by remember(owner) {
        mutableStateOf(owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }
    DisposableEffect(owner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> inFront = true
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> inFront = false
                else -> Unit
            }
        }
        owner.lifecycle.addObserver(observer)
        inFront = owner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(until, inFront) {
        if (!inFront) return@LaunchedEffect
        while (inFront) {
            val current = nowFrom(clock)
            now = current
            val remaining = Duration.between(current, until)
            if (!remaining.isPositive) break
            delay(millisUntilNextSecond(remaining))
        }
    }
    val remaining = Duration.between(now, until)
    val isFinished = !remaining.isPositive
    val shown = if (isFinished) Duration.ZERO else roundUpToSeconds(remaining)
    val announce = isFinished && startedRunning
    val motion = Weave.motion
    AnimatedContent(
        targetState = isFinished,
        modifier = modifier,
        transitionSpec = { motion.fadeThrough() },
        contentAlignment = Alignment.TopStart,
        label = "weave-countdown",
    ) { done ->
        val leaving = transition.targetState == EnterExitState.PostExit
        if (done) {
            Box(
                Modifier
                    .weaveHidden(leaving)
                    .then(if (announce) Modifier.weaveLiveRegion() else Modifier),
            ) {
                finished()
            }
        } else {
            WeaveText(
                format(shown),
                Modifier.weaveHidden(leaving),
                style = Weave.type.body.withTabularFigures(),
            )
        }
    }
}

private fun nowFrom(clock: (() -> Instant)?): Instant = clock?.invoke() ?: Instant.now()

/** Rounds a positive duration up to the next whole second: 29.2 s reads "0:30", 30.0 s reads "0:30". */
private fun roundUpToSeconds(duration: Duration): Duration {
    val seconds = duration.seconds
    return Duration.ofSeconds(if (duration.nano > 0) seconds + 1 else seconds)
}

/**
 * How long until the shown whole second changes: the sub-second part of the remaining time, or one whole second
 * when it sits exactly on a second edge. Never zero, so the loop always makes progress.
 */
private fun millisUntilNextSecond(remaining: Duration): Long {
    val nanos = if (remaining.nano == 0) NANOS_PER_SECOND else remaining.nano.toLong()
    return ((nanos + NANOS_PER_MILLI - 1) / NANOS_PER_MILLI).coerceAtLeast(1L)
}

private const val NANOS_PER_SECOND = 1_000_000_000L
private const val NANOS_PER_MILLI = 1_000_000L

@Preview
@Composable
private fun WeaveCountdownTextPreview() {
    WeavePreview {
        WeaveCountdownText(
            until = Instant.now().plusSeconds(30),
            finished = { WeaveButton("Resend code", {}, kind = WeaveButtonKind.Text) },
        )
    }
}
