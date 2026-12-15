package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveSnackbar]: its plain look, every tone, a countdown and long content. */
@Composable
internal fun WeaveSnackbarDemo() {
    DemoColumn {
        DemoSection("Variants") {
            WeaveSnackbar("Task deleted")
            WeaveSnackbar("Task deleted", actionLabel = "Undo")
            WeaveSnackbar("Moved to the archive", actionLabel = "Move back", icon = Weave.icons.archive)
        }
        DemoSection("Tones") {
            WeaveSnackbar("Upload finished", actionLabel = "Open", tone = WeaveTone.Neutral, icon = Weave.icons.info)
            WeaveSnackbar("Link copied", actionLabel = "Open", tone = WeaveTone.Accent, icon = Weave.icons.copy)
            WeaveSnackbar("Syncing in the background", tone = WeaveTone.Info, icon = Weave.icons.info)
            WeaveSnackbar("Backup finished", actionLabel = "Undo", tone = WeaveTone.Success, icon = Weave.icons.success)
            WeaveSnackbar("Working offline", actionLabel = "Retry", tone = WeaveTone.Warning, icon = Weave.icons.warning)
            WeaveSnackbar("Couldn't send", actionLabel = "Retry", tone = WeaveTone.Danger, icon = Weave.icons.error)
        }
        DemoSection("Countdown") {
            WeaveSnackbar(
                message = "Task deleted",
                actionLabel = "Undo",
                tone = WeaveTone.Success,
                icon = Weave.icons.success,
                countdownProgress = { 0.4f },
            )
        }
        DemoSection("Long content") {
            WeaveSnackbar(
                message = "The whole project was moved to the archive, and every task inside it went with it. " +
                    "You can put it back from the archive at any time.",
                actionLabel = "Undo",
            )
            WeaveSnackbar("Task deleted", actionLabel = "Restore every deleted task in this project")
        }
    }
}
