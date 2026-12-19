package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveMarkdown]. */
@Composable
internal fun WeaveMarkdownDemo() {
    WeaveMarkdown(
        """
        Ship **wave 1** with `weaveCheck` green.

        ## Before you merge

        - run the checks
        - read the [review guide](https://example.com/guide) when a line wraps under its text
          - nested detail
        - tag only when asked

        ```kotlin
        fun main() = println("show the language and fade long lines")
        ```
        """.trimIndent(),
    )
}
