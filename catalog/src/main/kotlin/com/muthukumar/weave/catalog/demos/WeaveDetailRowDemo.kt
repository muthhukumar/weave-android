package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveDetailRow]. */
@Composable
internal fun WeaveDetailRowDemo() {
    WeaveDetailRow("Expiry", "08/29", mono = true)
}
