package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveStatus
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.WeaveStatusDot

/** The catalog demo of [WeaveStatusDot]: every status, with and without its word, and the palette dots. */
@Composable
internal fun WeaveStatusDotDemo() {
    DemoColumn {
        DemoSection("Every status") {
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space6)) {
                for (group in WeaveStatus.entries.chunked(4)) {
                    Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                        for (status in group) WeaveStatusDot(status)
                    }
                }
            }
        }
        DemoSection("Without a label") {
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space4)) {
                for (status in WeaveStatus.entries) WeaveStatusDot(status, label = null)
            }
        }
        DemoSection("Pulse") {
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space4), verticalAlignment = Alignment.CenterVertically) {
                // Running pulses by default; a live sync and a finished one should not look alike.
                WeaveStatusDot(WeaveStatus.Running, label = "Syncing")
                WeaveStatusDot(WeaveStatus.Running, label = "Indexing notes", pulse = false)
                WeaveStatusDot(WeaveStatus.Success, label = "Backed up")
            }
        }
        DemoSection("Colours") {
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space4), verticalAlignment = Alignment.CenterVertically) {
                val projects = listOf("Design", "Research", "Personal")
                for (index in projects.indices) {
                    WeaveStatusDot(Weave.colors.paletteColor(index), label = projects[index])
                }
                // A colour dot with no word is decoration only: the meaning has to be somewhere else.
                WeaveStatusDot(Weave.colors.paletteColor(3))
            }
        }
        DemoSection("A long label") {
            WeaveStatusDot(WeaveStatus.Pending, label = "Waiting for the finance team to approve the payment")
        }
    }
}
