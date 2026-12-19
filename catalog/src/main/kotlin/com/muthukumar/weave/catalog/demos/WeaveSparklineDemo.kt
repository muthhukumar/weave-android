package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.muthukumar.weave.Weave
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveSparkline]. */
@Composable
internal fun WeaveSparklineDemo() {
    WeaveSparkline(
        listOf(1f, 3f, 2f, 5f, 4f, 7f, 6f, 9f),
        Modifier.fillMaxWidth().height(Weave.space.space10),
        contentDescription = "Weekly trend, rising from 1 to 9",
    )
}
