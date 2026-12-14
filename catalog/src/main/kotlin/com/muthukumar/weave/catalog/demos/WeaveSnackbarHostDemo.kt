package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.*
import kotlinx.coroutines.launch

/** The catalog demo of [WeaveSnackbarHost]: every message it can show, and how each one ends. */
@Composable
internal fun WeaveSnackbarHostDemo() {
    val state = remember { WeaveSnackbarHostState() }
    val scope = rememberCoroutineScope()
    val errorIcon = Weave.icons.error
    val successIcon = Weave.icons.success
    DemoColumn {
        DemoSection("Messages") {
            WeaveButton("Plain message", { scope.launch { state.show("Task saved") } })
            WeaveButton("With an action", { scope.launch { state.show("Task deleted", "Undo") } })
            WeaveButton(
                "Tone and icon",
                { scope.launch { state.show("Couldn't send the message", "Retry", tone = WeaveTone.Danger, icon = errorIcon) } },
                kind = WeaveButtonKind.Secondary,
            )
        }
        DemoSection("Time") {
            WeaveButton(
                "Countdown",
                { scope.launch { state.show("Task deleted", "Undo", tone = WeaveTone.Success, icon = successIcon, countdown = true) } },
                kind = WeaveButtonKind.Secondary,
            )
            WeaveButton(
                "Indefinite",
                { scope.launch { state.show("Recording", "Stop", duration = WeaveSnackbarDuration.Indefinite) } },
                kind = WeaveButtonKind.Secondary,
            )
            WeaveButton(
                "Long message",
                {
                    scope.launch {
                        state.show(
                            "The whole project was moved to the archive, and every task inside it went with it.",
                            "Undo",
                            countdown = true,
                        )
                    }
                },
                kind = WeaveButtonKind.Secondary,
            )
        }
        WeaveSnackbarHost(state)
    }
}
