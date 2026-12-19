package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.WeaveAccordion
import com.muthukumar.weave.components.WeaveText

/** The catalog demo of [WeaveAccordion]: open with progress, closed with a subtitle and long copy. */
@Composable
internal fun WeaveAccordionDemo() {
    var week1 by remember { mutableStateOf(true) }
    var week2 by remember { mutableStateOf(false) }
    DemoColumn {
        DemoSection("Open and closed") {
            WeaveAccordion("Week 1", week1, { week1 = it }, subtitle = "Foundations", progress = 0.5f) {
                WeaveText("Read chapter 1")
            }
            WeaveAccordion(
                "Week 2",
                week2,
                { week2 = it },
                subtitle = "A longer subtitle that explains what the section contains",
            ) {
                WeaveText("Read chapter 2 and finish the exercises.")
            }
        }
    }
}
