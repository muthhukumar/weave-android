package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.WeaveRadio
import com.muthukumar.weave.components.WeaveText
import com.muthukumar.weave.weaveHidden

/** The catalog demo of [WeaveRadio]: selected, unselected and disabled, each beside its own label. */
@Composable
internal fun WeaveRadioDemo() {
    var picked by remember { mutableStateOf("Standard delivery") }
    DemoColumn {
        DemoSection("Radios") {
            RadioLine("Standard delivery", picked == "Standard delivery", true) { picked = "Standard delivery" }
            RadioLine("Express delivery", picked == "Express delivery", true) { picked = "Express delivery" }
            RadioLine("Pickup at the store", picked == "Pickup at the store", true) { picked = "Pickup at the store" }
        }
        DemoSection("Disabled") {
            RadioLine("Same-day delivery", false, false) {}
            RadioLine("Store pickup (selected)", true, false) {}
        }
    }
}

@Composable
private fun RadioLine(label: String, selected: Boolean, enabled: Boolean, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Weave.space.space1),
    ) {
        WeaveRadio(
            selected,
            onClick,
            Modifier.semantics { contentDescription = label },
            enabled = enabled,
        )
        WeaveText(label, Modifier.weaveHidden())
    }
}
