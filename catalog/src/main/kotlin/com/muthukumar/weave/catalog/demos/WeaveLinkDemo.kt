package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.WeaveLink

/** The catalog demo of [WeaveLink]: an internal link, an external link and a long label. */
@Composable
internal fun WeaveLinkDemo() {
    DemoColumn {
        DemoSection("Links") {
            WeaveLink("Learn more", {}, external = true)
            WeaveLink("Open the full release notes for this version", {})
            WeaveLink("https://example.com/docs/getting-started/installation", {}, external = true)
        }
    }
}
