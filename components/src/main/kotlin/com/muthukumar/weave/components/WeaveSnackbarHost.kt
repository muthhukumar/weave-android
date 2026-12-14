package com.muthukumar.weave.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAxis
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview
import kotlin.coroutines.resume
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull

/** What happened to a snackbar shown with [WeaveSnackbarHostState.show]. */
public enum class WeaveSnackbarResult { Dismissed, ActionPerformed }

/**
 * Shows one snackbar at a time in a [WeaveSnackbarHost]. Call [show] from a coroutine:
 * `if (state.show("Task deleted", "Undo") == WeaveSnackbarResult.ActionPerformed) restore()`.
 */
@Stable
public class WeaveSnackbarHostState {
    internal class Shown(val message: String, val actionLabel: String?, val continuation: CancellableContinuation<WeaveSnackbarResult>)

    internal var current: Shown? by mutableStateOf(null)
        private set

    /** Shows [message] (and an action) until it times out, is acted on, or the next one replaces it. */
    public suspend fun show(message: String, actionLabel: String? = null): WeaveSnackbarResult {
        current?.let { if (it.continuation.isActive) it.continuation.resume(WeaveSnackbarResult.Dismissed) }
        var mine: Shown? = null
        return try {
            withTimeoutOrNull(if (actionLabel == null) SNACK_MS else SNACK_ACTION_MS) {
                suspendCancellableCoroutine { cont -> current = Shown(message, actionLabel, cont).also { mine = it } }
            } ?: WeaveSnackbarResult.Dismissed
        } finally {
            // A replaced message ends after its successor is already showing: clear only our own.
            if (current === mine) current = null
        }
    }

    internal fun act() {
        current?.let { if (it.continuation.isActive) it.continuation.resume(WeaveSnackbarResult.ActionPerformed) }
    }
}

/** How long snackbars stay (reading time, not motion). */
private const val SNACK_MS = 4_000L
private const val SNACK_ACTION_MS = 8_000L

/**
 * Where snackbars appear, usually at the bottom of a [WeaveScaffold]. Each slides up and out.
 *
 * @param state the host state; show snackbars with `state.show(…)`.
 * @param modifier applied to the host.
 */
@WeaveComponent(WeaveCategory.Feedback, since = "0.1.0")
@Composable
public fun WeaveSnackbarHost(state: WeaveSnackbarHostState, modifier: Modifier = Modifier) {
    val motion = Weave.motion
    AnimatedContent(state.current, modifier, transitionSpec = { motion.sharedAxis(WeaveAxis.Y) }, label = "weave-snackbar") { shown ->
        shown?.let {
            WeaveSnackbar(it.message, Modifier.padding(Weave.space.space4), actionLabel = it.actionLabel, onAction = { state.act() })
        }
    }
}

@Preview
@Composable
private fun WeaveSnackbarHostPreview() {
    WeavePreview { WeaveSnackbarHost(remember { WeaveSnackbarHostState() }) }
}
