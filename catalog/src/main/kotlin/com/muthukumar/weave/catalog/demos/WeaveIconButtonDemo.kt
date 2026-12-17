package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveBadgeValue
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.WeaveIconButton
import com.muthukumar.weave.components.WeaveIconButtonSize

/** The catalog demo of [WeaveIconButton]: both sizes, with and without a ground, every state, and its badges. */
@Composable
internal fun WeaveIconButtonDemo() {
    DemoColumn {
        DemoSection("Sizes") {
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space3), verticalAlignment = Alignment.CenterVertically) {
                WeaveIconButton(Weave.icons.close, "Close", {}, ground = true)
                WeaveIconButton(Weave.icons.close, "Close small", {}, ground = true, size = WeaveIconButtonSize.Small)
            }
        }
        DemoSection("Ground and tint") {
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space3), verticalAlignment = Alignment.CenterVertically) {
                WeaveIconButton(Weave.icons.more, "More", {}, ground = true)
                WeaveIconButton(Weave.icons.more, "More without a ground", {})
                WeaveIconButton(Weave.icons.pin, "Pin", {}, ground = true, tint = Weave.colors.accentText)
                WeaveIconButton(Weave.icons.pin, "Pin small", {}, ground = true, tint = Weave.colors.accentText, size = WeaveIconButtonSize.Small)
            }
        }
        DemoSection("States") {
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space3), verticalAlignment = Alignment.CenterVertically) {
                WeaveIconButton(Weave.icons.delete, "Delete", {}, ground = true)
                WeaveIconButton(Weave.icons.delete, "Delete unavailable", {}, enabled = false, ground = true)
                // A button doing work of unknown length: same ground, same size, a spinner in the icon's place.
                WeaveIconButton(Weave.icons.refresh, "Sync", {}, loading = true, ground = true)
                WeaveIconButton(Weave.icons.refresh, "Sync small", {}, loading = true, ground = true, size = WeaveIconButtonSize.Small)
            }
        }
        DemoSection("Badges") {
            // Two per row at a generous gap: a badge hangs past its button, and at a large font scale it must not
            // touch the next one.
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space10), verticalAlignment = Alignment.CenterVertically) {
                WeaveIconButton(Weave.icons.inbox, "Inbox", {}, ground = true, badge = WeaveBadgeValue.Dot)
                WeaveIconButton(Weave.icons.inbox, "Inbox with three new", {}, ground = true, badge = WeaveBadgeValue.Count(3))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space10), verticalAlignment = Alignment.CenterVertically) {
                WeaveIconButton(
                    Weave.icons.mail,
                    "Mail",
                    {},
                    ground = true,
                    size = WeaveIconButtonSize.Small,
                    badge = WeaveBadgeValue.Count(128),
                )
                // Loading hides the badge until the work is done.
                WeaveIconButton(Weave.icons.refresh, "Refreshing inbox", {}, loading = true, ground = true, badge = WeaveBadgeValue.Count(3))
            }
        }
    }
}