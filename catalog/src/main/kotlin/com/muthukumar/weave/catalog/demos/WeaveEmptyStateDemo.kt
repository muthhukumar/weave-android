package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import com.muthukumar.weave.Weave
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveEmptyState]. */
@Composable
internal fun WeaveEmptyStateDemo() {
    WeaveEmptyState("No tasks yet", message = "Tasks you add show up here.", icon = Weave.icons.check)
}
