package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.WeaveButton
import com.muthukumar.weave.components.WeaveButtonKind
import com.muthukumar.weave.components.WeaveCountdownText
import java.time.Instant

/** The catalog demo of [WeaveCountdownText]: a 10-second resend timer that starts over when "Resend code" is tapped. */
@Composable
internal fun WeaveCountdownTextDemo() {
    var until by remember { mutableStateOf(Instant.now().plusSeconds(10)) }
    DemoColumn {
        DemoSection("Resend code") {
            WeaveCountdownText(
                until = until,
                finished = {
                    WeaveButton(
                        "Resend code",
                        { until = Instant.now().plusSeconds(10) },
                        kind = WeaveButtonKind.Text,
                    )
                },
            )
        }
    }
}
