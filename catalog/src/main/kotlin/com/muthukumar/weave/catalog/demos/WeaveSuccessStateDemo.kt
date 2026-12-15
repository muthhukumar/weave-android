package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.WeaveSuccessState

/** The catalog demo of [WeaveSuccessState]: with actions and once with celebration off. */
@Composable
internal fun WeaveSuccessStateDemo() {
    DemoColumn {
        DemoSection("Success states") {
            WeaveSuccessState(
                title = "Task created",
                message = "It's now in your Today list.",
                actionText = "View task",
                onAction = {},
                secondaryText = "Add another",
                onSecondary = {},
            )
            WeaveSuccessState(
                title = "Backup finished",
                message = "Everything is saved on this device.",
                celebrate = false,
            )
            WeaveSuccessState(
                title = "Invite sent",
                message = "We'll let you know when Priya accepts.",
            )
        }
    }
}
