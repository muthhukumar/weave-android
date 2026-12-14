package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.ScreenFrame
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveDrawer]. */
@Composable
internal fun WeaveDrawerDemo() {
    var open by remember { mutableStateOf(false) }
    ScreenFrame(Weave.space.space18 * 5) {
        WeaveDrawer(
            open,
            { open = it },
            {
                WeaveText("Projects", style = Weave.type.titleSmall, modifier = Modifier.padding(bottom = Weave.space.space2))
                WeaveListRow("Inbox", onClick = { open = false })
                WeaveListRow("Work", onClick = { open = false })
                WeaveListRow("Home", onClick = { open = false })
            },
        ) {
            Column(Modifier.fillMaxSize().background(Weave.colors.background).padding(Weave.space.space4), verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
                WeaveIconButton(Weave.icons.menu, "Open drawer", { open = true })
                WeaveText("Inbox", style = Weave.type.headline)
                WeaveText("Tap the menu button: the drawer slides in and pushes this screen aside.", color = Weave.colors.textSecondary)
            }
        }
    }
}
