package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveIconAction
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.WeaveIconButtonPair

/** The catalog demo of [WeaveIconButtonPair]: both halves live, one half off. */
@Composable
internal fun WeaveIconButtonPairDemo() {
    DemoColumn {
        DemoSection("States") {
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space4), verticalAlignment = Alignment.CenterVertically) {
                WeaveIconButtonPair(
                    WeaveIconAction(Weave.icons.thumbsUp, "Good", onClick = {}),
                    WeaveIconAction(Weave.icons.thumbsDown, "Bad", onClick = {}),
                )
                // Undo is available, redo is not: the pair keeps its width and the second half stays in place, greyed.
                WeaveIconButtonPair(
                    WeaveIconAction(Weave.icons.undo, "Undo", onClick = {}),
                    WeaveIconAction(Weave.icons.redo, "Redo", onClick = {}, enabled = false),
                )
            }
        }
    }
}
