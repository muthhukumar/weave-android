package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.WeaveInlineCode
import com.muthukumar.weave.components.WeaveText

/** The catalog demo of [WeaveInlineCode]: inside a sentence and at a longer width. */
@Composable
internal fun WeaveInlineCodeDemo() {
    DemoColumn {
        DemoSection("Inline code") {
            WeaveText("Run the checks before merging.")
            WeaveInlineCode("weaveCheck")
            WeaveInlineCode("com.muthukumar.weave.components.WeaveInlineCode")
            WeaveText("Long identifiers wrap with the sentence around them.")
        }
    }
}
