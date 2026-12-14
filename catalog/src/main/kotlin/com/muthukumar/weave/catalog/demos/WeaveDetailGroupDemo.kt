package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveDetailGroup]. */
@Composable
internal fun WeaveDetailGroupDemo() {
    WeaveDetailGroup {
        row("Issuer", "HDFC Bank")
        row("Account number", "•••• 9012", mono = true)
        row("IFSC", "HDFC0000123", mono = true)
    }
}
