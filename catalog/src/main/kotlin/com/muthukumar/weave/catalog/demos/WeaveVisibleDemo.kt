package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.WeaveButton
import com.muthukumar.weave.components.WeaveButtonKind
import com.muthukumar.weave.components.WeaveText
import com.muthukumar.weave.components.WeaveVisible

/** The catalog demo of [WeaveVisible]: shown, then hidden and back with its theme motion. */
@Composable
internal fun WeaveVisibleDemo() {
    var shown by remember { mutableStateOf(true) }
    DemoColumn {
        DemoSection("Show and hide") {
            Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                WeaveVisible("Shown while the value is set".takeIf { shown }) { text -> WeaveText(text) }
                WeaveText(
                    if (shown) "The value is set" else "The value is cleared",
                    style = Weave.type.caption,
                    color = Weave.colors.textSecondary,
                )
                WeaveButton(if (shown) "Hide it" else "Show it", { shown = !shown }, kind = WeaveButtonKind.Secondary)
            }
        }
    }
}
