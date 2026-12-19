package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import com.muthukumar.weave.Weave
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveCodeBlock]. */
@Composable
internal fun WeaveCodeBlockDemo() {
    Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
        WeaveCodeBlock(
            "fun main() = println(\"a long line that keeps going past the edge of the block so the fade shows the rest\")",
            language = "kotlin",
        )
        WeaveCodeBlock("val note = \"no language, compact form\"")
    }
}
