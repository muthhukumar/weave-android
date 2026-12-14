package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveSnackbarHost]. */
@Composable
internal fun WeaveSnackbarHostDemo() {
    WeaveSnackbarHost(remember { WeaveSnackbarHostState() })
}
