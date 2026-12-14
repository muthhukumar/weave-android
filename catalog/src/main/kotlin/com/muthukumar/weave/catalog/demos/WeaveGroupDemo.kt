package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveGroup]. */
@Composable
internal fun WeaveGroupDemo() {
    WeaveGroup { item { WeaveListRow("Account", chevron = true) }; item { WeaveListRow("Appearance", value = "System") } }
}
