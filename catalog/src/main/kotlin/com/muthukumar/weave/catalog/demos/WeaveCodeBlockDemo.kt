package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveCodeBlock]. */
@Composable
internal fun WeaveCodeBlockDemo() {
    WeaveCodeBlock("fun main() = println(\"hi\")", language = "kotlin")
}
