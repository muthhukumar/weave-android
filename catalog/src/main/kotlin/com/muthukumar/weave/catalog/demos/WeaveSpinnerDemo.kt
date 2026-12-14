package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.WeaveSpinner
import com.muthukumar.weave.components.WeaveText

/** The catalog demo of [WeaveSpinner]: the sizes, and a recoloured one at work. */
@Composable
internal fun WeaveSpinnerDemo() {
    DemoColumn {
        DemoSection("Sizes") {
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space3), verticalAlignment = Alignment.CenterVertically) {
                WeaveSpinner(size = Weave.size.iconSm)
                WeaveSpinner()
                WeaveSpinner(size = Weave.size.iconLg)
                WeaveSpinner(size = Weave.size.iconXl)
            }
        }
        DemoSection("At work") {
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2), verticalAlignment = Alignment.CenterVertically) {
                WeaveSpinner(color = Weave.colors.danger)
                WeaveText("Saving")
            }
        }
    }
}
