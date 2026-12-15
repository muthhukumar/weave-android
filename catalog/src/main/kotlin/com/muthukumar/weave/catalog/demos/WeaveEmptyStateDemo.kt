package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.WeaveEmptyState
import com.muthukumar.weave.components.WeaveIcon

/** The catalog demo of [WeaveEmptyState]: icons, a custom illustration and two actions. */
@Composable
internal fun WeaveEmptyStateDemo() {
    DemoColumn {
        DemoSection("Empty states") {
            WeaveEmptyState(
                title = "No tasks yet",
                message = "Tasks you add show up here.",
                icon = Weave.icons.check,
                actionText = "Add a task",
                onAction = {},
            )
            WeaveEmptyState(
                title = "No photos yet",
                message = "Photos you add to this album show up here.",
                icon = Weave.icons.image,
                illustration = {
                    WeaveSurface(
                        Modifier.size(Weave.space.space14),
                        shape = Weave.shapes.round,
                        ground = Weave.colors.accentSubtle,
                        contentAlignment = Alignment.Center,
                    ) {
                        WeaveIcon(Weave.icons.image, contentDescription = null, tint = Weave.colors.accentText, size = Weave.size.iconXl)
                    }
                },
                actionText = "Add photos",
                onAction = {},
                secondaryText = "Try a different account",
                onSecondary = {},
            )
        }
        DemoSection("Long and localized copy") {
            WeaveEmptyState(
                title = "No results for \"முருகன்\"",
                message = "Try a shorter search or check the spelling of the name.",
                icon = Weave.icons.search,
                actionText = "Clear search",
                onAction = {},
                secondaryText = "Try a different account",
                onSecondary = {},
            )
            WeaveEmptyState(
                title = "सूची खाली है",
                message = "यहाँ आपके द्वारा जोड़ी गई वस्तुएँ दिखाई देंगी।",
                icon = Weave.icons.inbox,
                actionText = "नया जोड़ें",
                onAction = {},
            )
        }
    }
}
