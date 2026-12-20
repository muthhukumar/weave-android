package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.WeaveCopyButton

/** The catalog demo of [WeaveCopyButton]: the default label and a longer custom one. */
@Composable
internal fun WeaveCopyButtonDemo() {
    DemoColumn {
        DemoSection("Labels") {
            WeaveCopyButton("npm install")
            WeaveCopyButton("npx weave-cli generate --template onboarding --strict", label = "Copy command", copiedLabel = "Copied")
        }
    }
}
