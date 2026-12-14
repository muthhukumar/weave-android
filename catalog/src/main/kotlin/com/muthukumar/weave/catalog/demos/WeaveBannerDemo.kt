package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveBanner]: every tone, with a title, an action and a close button. */
@Composable
internal fun WeaveBannerDemo() {
    DemoColumn {
        DemoSection("Tones") {
            for (tone in WeaveTone.entries) {
                WeaveBanner("Changes are saved on this device.", tone = tone)
            }
        }
        DemoSection("Slots") {
            WeaveBanner("Changes sync as soon as you reconnect.", tone = WeaveTone.Warning, title = "You're offline")
            WeaveBanner(
                message = "Changes sync as soon as you reconnect.",
                tone = WeaveTone.Info,
                title = "You're offline",
                actionText = "Retry",
                onAction = {},
                onDismiss = {},
            )
            WeaveBanner("Backup finished", tone = WeaveTone.Success, title = "Backup finished", onDismiss = {})
        }
        DemoSection("Long text") {
            WeaveBanner(
                message = "Every task in this project was moved to the archive, and the reminders that were set " +
                    "for them went with it. Nothing is lost, and you can put the project back at any time.",
                tone = WeaveTone.Danger,
                title = "Couldn't save your changes",
                actionText = "Try again",
                onAction = {},
                onDismiss = {},
            )
        }
    }
}
