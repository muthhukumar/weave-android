package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.WeaveHighlightedText

/** The catalog demo of [WeaveHighlightedText]: one term, several, accents and other scripts, and a cut that keeps a hit in view. */
@Composable
internal fun WeaveHighlightedTextDemo() {
    DemoColumn {
        DemoSection("Matches") {
            WeaveHighlightedText("Café on the corner, open until late", query = "cafe")
            WeaveHighlightedText("Flat to rent in Chennai, near the metro", query = "chennai flat")
            WeaveHighlightedText("Nothing in this line matches the search", query = "zebra")
        }
        DemoSection("Accents and scripts") {
            WeaveHighlightedText("Café, crème brûlée and a café au lait", query = "cafe")
            WeaveHighlightedText("தமிழ் மொழி, இனிய காலை வணக்கம்", query = "தமி")
            WeaveHighlightedText("हिन्दी में लिखा हुआ पाठ", query = "हिं")
        }
        DemoSection("A hit further down") {
            WeaveHighlightedText(
                "The flat is on the third floor of the building at the end of the street, with a balcony, " +
                    "a lift, covered parking and a view of the park",
                query = "parking",
                maxLines = 2,
            )
        }
        DemoSection("Every word of a query") {
            WeaveHighlightedText("Rent due on the first, rent receipt in the post", query = "rent post")
        }
    }
}
