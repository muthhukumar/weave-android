package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.catalog.ScreenFrame
import com.muthukumar.weave.components.WeaveTab
import com.muthukumar.weave.components.WeaveTabScreens
import com.muthukumar.weave.components.WeaveTabs
import com.muthukumar.weave.components.WeaveText

/** The catalog demo of [WeaveTabScreens]: two tabs that keep their own state while the other is shown. */
@Composable
internal fun WeaveTabScreensDemo() {
    var selected by remember { mutableStateOf("Inbox") }
    DemoColumn {
        DemoSection("Tabs") {
            WeaveTabs(listOf("Inbox", "Search"), selected, { selected = it }, tab = { WeaveTab(it) })
            ScreenFrame(Weave.space.space18 * 3) {
                WeaveTabScreens(selected) { tab ->
                    WeaveText(
                        if (tab == "Inbox") "Inbox keeps its own scroll and text while Search is open."
                        else "Search keeps its own scroll and text while Inbox is open.",
                        Modifier.padding(Weave.space.space4),
                        style = Weave.type.body,
                    )
                }
            }
        }
    }
}
