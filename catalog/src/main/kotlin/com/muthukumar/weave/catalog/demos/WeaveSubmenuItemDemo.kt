package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.muthukumar.weave.Weave
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveSubmenuItem]: a menu with a submenu and a submenu inside it. */
@Composable
internal fun WeaveSubmenuItemDemo() {
    var open by remember { mutableStateOf(false) }
    Box {
        WeaveButton("Open menu", { open = true }, kind = WeaveButtonKind.Secondary)
        WeaveMenu(open, { open = false }) {
            WeaveMenuItem("Rename", { open = false }, icon = Weave.icons.edit)
            WeaveSubmenuItem("Sort by", icon = Weave.icons.sort) {
                WeaveMenuItem("Newest first", { open = false }, selected = true)
                WeaveMenuItem("Oldest first", { open = false })
            }
            WeaveSubmenuItem("Share", icon = Weave.icons.share) {
                WeaveMenuItem("Copy link", { open = false })
                WeaveSubmenuItem("Send to", icon = Weave.icons.send) {
                    WeaveMenuItem("Maya", { open = false })
                    WeaveMenuItem("Arjun", { open = false })
                }
            }
        }
    }
}
