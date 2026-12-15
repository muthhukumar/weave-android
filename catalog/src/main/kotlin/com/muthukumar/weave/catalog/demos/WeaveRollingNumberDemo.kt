package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import com.muthukumar.weave.Weave
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveRollingNumber]. */
@Composable
internal fun WeaveRollingNumberDemo() {
    var count by remember { mutableIntStateOf(1198) }
    Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space3), verticalAlignment = Alignment.CenterVertically) {
        WeaveRollingNumber("%,d".format(count))
        WeaveButton("Add 3", { count += 3 }, kind = WeaveButtonKind.Secondary)
    }
}
