package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.components.WeaveChip
import com.muthukumar.weave.components.WeaveComposer

/** The catalog demo of [WeaveComposer]. */
@Composable
internal fun WeaveComposerDemo() {
    var text by remember { mutableStateOf("") }
    var attached by remember { mutableStateOf(true) }
    var busy by remember { mutableStateOf(false) }
    DemoColumn {
        WeaveComposer(
            text = text,
            onTextChange = { text = it },
            onSend = { text = ""; busy = true },
            busy = busy,
            onStop = { busy = false },
            onVoice = {},
            onAdd = { attached = true },
            contextLabel = "design.pdf".takeIf { attached },
            onRemoveContext = { attached = false },
        )
        Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
            WeaveChip("Attachment", attached, { attached = !attached })
            WeaveChip("Busy", busy, { busy = !busy })
        }
    }
}
