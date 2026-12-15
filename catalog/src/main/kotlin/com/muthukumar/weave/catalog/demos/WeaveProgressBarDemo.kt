package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.WeaveButton
import com.muthukumar.weave.components.WeaveProgressBar

/** The catalog demo of [WeaveProgressBar]: known, buffered, unknown and recoloured bars. */
@Composable
internal fun WeaveProgressBarDemo() {
    var unknown by remember { mutableStateOf<Float?>(null) }
    DemoColumn {
        DemoSection("Progress") {
            Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
                WeaveProgressBar(0f, label = "Not started", showValue = true)
                WeaveProgressBar(0.4f, label = "Uploading photos", showValue = true)
                WeaveProgressBar(1f, label = "Upload complete", showValue = true)
            }
        }
        DemoSection("Buffered") {
            WeaveProgressBar(0.4f, buffer = 0.75f, label = "Downloading update", showValue = true)
        }
        DemoSection("Unknown length") {
            Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
                WeaveProgressBar(unknown, label = "Finding the size")
                WeaveButton(
                    if (unknown == null) "Size found: 40%" else "Size unknown again",
                    { unknown = if (unknown == null) 0.4f else null },
                )
            }
        }
        DemoSection("Colour") {
            WeaveProgressBar(0.6f, color = Weave.colors.success, label = "Backup finished", showValue = true)
        }
    }
}
