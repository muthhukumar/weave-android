package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.ScreenFrame
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveCanvas]. */
@Composable
internal fun WeaveCanvasDemo() {
    // The panel sits on the app's background, under a screen's header.
    ScreenFrame(Weave.space.space18 * 3) {
        Column(Modifier.fillMaxSize().padding(top = Weave.space.space8)) {
            WeaveCanvas(Modifier.fillMaxSize()) {
                Column(Modifier.padding(Weave.space.space4), verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                    WeaveText("Panel content", style = Weave.type.titleSmall)
                    WeaveText("Scrolls inside the rounded panel.", style = Weave.type.callout, color = Weave.colors.textSecondary)
                }
            }
        }
    }
}
