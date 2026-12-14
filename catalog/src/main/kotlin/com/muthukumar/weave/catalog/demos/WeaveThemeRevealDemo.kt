package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveThemeReveal]. */
@Composable
internal fun WeaveThemeRevealDemo() {
    WeaveThemeReveal(rememberWeaveThemeRevealState()) { WeaveText("Theme switches grow from the tap") }
}
