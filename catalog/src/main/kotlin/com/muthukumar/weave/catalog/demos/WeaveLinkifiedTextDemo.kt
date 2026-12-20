package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.WeaveFootnote
import com.muthukumar.weave.components.WeaveLinkifiedText
import com.muthukumar.weave.components.WeaveTextLink

/** The catalog demo of [WeaveLinkifiedText]: a post with all five kinds, each one shouting back what it got. */
@Composable
internal fun WeaveLinkifiedTextDemo() {
    var opened by remember { mutableStateOf("Nothing opened yet") }
    val onLink: (WeaveTextLink) -> Unit = { opened = "${it.kind} ${it.value}" }
    DemoColumn {
        DemoSection("A post") {
            WeaveLinkifiedText(
                "Flat swap! See example.com/flat-west for photos, mail priya@example.com or call +91 98765 43210. " +
                    "Ask for @priya, and follow #movingsale for the rest.",
                onLink = onLink,
            )
            WeaveFootnote(opened)
        }
        DemoSection("One kind at a time") {
            WeaveLinkifiedText("Read the notes at example.com/notes before Monday.", onLink = onLink)
            WeaveLinkifiedText("Write to support@example.com with the reference number.", onLink = onLink)
            WeaveLinkifiedText("Call 555-1234 between nine and five.", onLink = onLink)
            WeaveLinkifiedText("Thanks @arun and @priya_2 for the help.", onLink = onLink)
            WeaveLinkifiedText("Tags: #balcony #மொழி", onLink = onLink)
        }
        DemoSection("Nothing to open") {
            WeaveLinkifiedText("Plain words only: no address, no handle, no tag.", onLink = onLink)
            WeaveLinkifiedText("Versions like 1.2.3, dates like 2026-12-14 and codes like INV-2026-0042 stay plain.", onLink = onLink)
        }
    }
}
