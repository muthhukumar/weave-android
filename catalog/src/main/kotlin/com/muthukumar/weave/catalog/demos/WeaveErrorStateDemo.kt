package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.WeaveErrorState

/** The catalog demo of [WeaveErrorState]: details with retry, a short error and a secondary-only error. */
@Composable
internal fun WeaveErrorStateDemo() {
    DemoColumn {
        DemoSection("Error states") {
            WeaveErrorState(
                title = "Couldn't load your tasks",
                message = "Check your connection and try again.",
                details = "java.net.UnknownHostException: api.example.com",
                retryText = "Try again",
                onRetry = {},
                secondaryText = "Work offline",
                onSecondary = {},
            )
            WeaveErrorState(
                title = "Payment failed",
                message = "Your card was declined. Try a different card.",
                retryText = "Try again",
                onRetry = {},
            )
        }
        DemoSection("Without retry") {
            WeaveErrorState(
                title = "Page not found",
                message = "The link may be old or broken.",
                secondaryText = "Go back",
                onSecondary = {},
            )
        }
    }
}
