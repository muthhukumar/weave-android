package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveBadgeValue
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.WeaveAvatar
import com.muthukumar.weave.components.WeaveAvatarSize
import com.muthukumar.weave.components.WeaveBadgedBox
import com.muthukumar.weave.components.WeaveButton
import com.muthukumar.weave.components.WeaveButtonKind
import com.muthukumar.weave.components.WeaveIcon
import com.muthukumar.weave.components.WeaveIconButton

/** The catalog demo of [WeaveBadgedBox]: every badge, on every kind of content. */
@Composable
internal fun WeaveBadgedBoxDemo() {
    val alerts = WeaveBadgeValue.Count(3)
    DemoColumn {
        DemoSection("Variants") {
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space6), verticalAlignment = Alignment.CenterVertically) {
                // The content names itself; the badge says how many, so the two never repeat it.
                WeaveBadgedBox(null) { WeaveIcon(Weave.icons.bell, "Alerts") }
                WeaveBadgedBox(WeaveBadgeValue.Dot) { WeaveIcon(Weave.icons.bell, "Alerts") }
                WeaveBadgedBox(WeaveBadgeValue.Count(1)) { WeaveIcon(Weave.icons.bell, "Alerts") }
                WeaveBadgedBox(alerts) { WeaveIcon(Weave.icons.bell, "Alerts") }
                WeaveBadgedBox(WeaveBadgeValue.Count(128)) { WeaveIcon(Weave.icons.bell, "Alerts") }
            }
        }
        DemoSection("Slots") {
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space6), verticalAlignment = Alignment.CenterVertically) {
                WeaveBadgedBox(alerts) { WeaveAvatar("Ada Lovelace") }
                WeaveBadgedBox(WeaveBadgeValue.Dot) { WeaveAvatar("Grace Hopper", size = WeaveAvatarSize.Lg) }
                WeaveBadgedBox(WeaveBadgeValue.Count(12)) { WeaveIconButton(Weave.icons.mail, "Inbox", {}) }
            }
        }
        DemoSection("States") {
            var count by remember { mutableIntStateOf(3) }
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space4), verticalAlignment = Alignment.CenterVertically) {
                // Zero draws nothing at all: the icon is bare and the screen reader says so.
                WeaveBadgedBox(WeaveBadgeValue.Count(0)) { WeaveIcon(Weave.icons.bookmark, "Saved") }
                WeaveBadgedBox(WeaveBadgeValue.Count(count)) { WeaveIcon(Weave.icons.mail, "Messages") }
                WeaveButton("Add one", { count++ }, kind = WeaveButtonKind.Secondary)
                WeaveButton("Clear", { count = 0 }, kind = WeaveButtonKind.Text)
            }
        }
    }
}
