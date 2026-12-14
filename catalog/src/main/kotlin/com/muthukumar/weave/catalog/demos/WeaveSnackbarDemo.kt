package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveSnackbar]. */
@Composable
internal fun WeaveSnackbarDemo() {
    WeaveSnackbar("Task deleted", actionLabel = "Undo")
}
