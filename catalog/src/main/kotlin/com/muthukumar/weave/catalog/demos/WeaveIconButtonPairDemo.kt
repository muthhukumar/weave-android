package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import com.muthukumar.weave.Weave
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveIconButtonPair]. */
@Composable
internal fun WeaveIconButtonPairDemo() {
    WeaveIconButtonPair(WeaveIconAction(Weave.icons.thumbsUp, "Good") {}, WeaveIconAction(Weave.icons.thumbsDown, "Bad") {})
}
