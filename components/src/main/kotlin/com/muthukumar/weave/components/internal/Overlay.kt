package com.muthukumar.weave.components.internal

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput

/** Keeps taps on a panel's empty areas in the panel: without it they reach the scrim underneath and close it. */
internal fun Modifier.keepTaps(): Modifier = pointerInput(Unit) { detectTapGestures { } }
