package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveBanner]. */
@Composable
internal fun WeaveBannerDemo() {
    WeaveBanner("You're offline.", tone = WeaveTone.Warning, onDismiss = {})
}
