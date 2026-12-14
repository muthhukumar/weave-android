package com.muthukumar.weave

import androidx.compose.runtime.Immutable

/**
 * Reading pauses, in milliseconds: how long a snackbar, a "Copied" label, a tooltip or an undo stays. Read
 * them as `Weave.timing`. Motion durations are `Weave.motion`; these are time a person needs, not animation.
 */
@Immutable
public data class WeaveTiming(
    /** How long a snackbar without an action stays. */
    val snackbarShort: Long = 4_000L,
    /** How long a snackbar with an action stays: long enough to reach the action. */
    val snackbarLong: Long = 8_000L,
    /** How long "Copied" stays before the button flips back. */
    val confirmHold: Long = 1_800L,
    /** How long a tooltip stays on screen. */
    val tooltipHold: Long = 1_500L,
    /** How long an undo offer lasts, and the countdown that shows it. */
    val undoWindow: Long = 8_000L,
    /** How long typing must pause before a search runs. */
    val searchDebounce: Long = 250L,
    /** How long a revealed secret (a password, a key) stays visible. */
    val secretAutoHide: Long = 30_000L,
    /** How long a "Resend" action waits before it is offered again. */
    val resendCooldown: Long = 30_000L,
) {
    public companion object {
        /** The one set of reading pauses: every theme shares them. */
        internal val Default = WeaveTiming()
    }
}
