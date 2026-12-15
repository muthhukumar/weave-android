package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.WeaveRadioList

/** The catalog demo of [WeaveRadioList]: subtitles, a disabled option and a selected-but-disabled option. */
@Composable
internal fun WeaveRadioListDemo() {
    var pick by remember { mutableStateOf("Standard delivery") }
    DemoColumn {
        DemoSection("Delivery options") {
            WeaveRadioList(
                listOf("Standard delivery", "Express delivery", "Pickup at the store"),
                pick,
                { pick = it },
                { it },
                subtitle = {
                    when (it) {
                        "Standard delivery" -> "Arrives in 2–4 working days"
                        "Express delivery" -> "Tomorrow by 6 pm"
                        else -> "Unavailable at this store"
                    }
                },
                enabled = { it != "Pickup at the store" },
            )
        }
        DemoSection("Selected but unavailable") {
            WeaveRadioList(
                listOf("Light", "Dark", "System"),
                "System",
                {},
                { it },
                subtitle = { if (it == "System") "Follows the device" else null },
                enabled = { it != "System" },
            )
        }
    }
}
