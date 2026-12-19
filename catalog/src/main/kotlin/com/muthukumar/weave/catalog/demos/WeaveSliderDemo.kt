package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.WeaveSlider
import com.muthukumar.weave.components.WeaveText
import kotlin.math.roundToInt

/** The catalog demo of [WeaveSlider]: continuous, stepped with ticks, and disabled. */
@Composable
internal fun WeaveSliderDemo() {
    var continuous by remember { mutableFloatStateOf(0.4f) }
    var stepped by remember { mutableFloatStateOf(0.5f) }
    DemoColumn {
        DemoSection("Continuous") {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
                WeaveSlider(continuous, { continuous = it }, Modifier.weight(1f))
                WeaveText("${(continuous * 100).roundToInt()}%", style = Weave.type.caption, color = Weave.colors.textSecondary)
            }
        }
        DemoSection("Stepped") {
            WeaveSlider(stepped, { stepped = it }, steps = 3)
        }
        DemoSection("Disabled") {
            WeaveSlider(0.65f, {}, enabled = false)
        }
    }
}
