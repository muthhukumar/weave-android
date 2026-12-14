package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.ScreenFrame
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveTopBar]. */
@Composable
internal fun WeaveTopBarDemo() {
    ScreenFrame(Weave.space.space18 * 2) {
        WeaveTopBar("Inbox", subtitle = "12 tasks", onBack = {}, actions = { WeaveIconButton(Weave.icons.more, "More", {}) })
    }
}
