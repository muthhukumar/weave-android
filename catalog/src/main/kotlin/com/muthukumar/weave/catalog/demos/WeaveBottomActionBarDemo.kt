package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.catalog.ScreenFrame
import com.muthukumar.weave.components.WeaveAmountText
import com.muthukumar.weave.components.WeaveBottomActionBar
import com.muthukumar.weave.components.WeaveButton
import com.muthukumar.weave.components.WeaveButtonKind
import com.muthukumar.weave.components.WeaveListRow
import com.muthukumar.weave.components.WeaveText

/** The catalog demo of [WeaveBottomActionBar]: a checkout, detail actions, no leading, states and a sticky bar. */
@Composable
internal fun WeaveBottomActionBarDemo() {
    DemoColumn {
        DemoSection("Checkout") {
            WeaveBottomActionBar(
                leading = { Total() },
                actions = { WeaveButton("Pay", {}) },
            )
        }
        DemoSection("Detail actions") {
            WeaveBottomActionBar(
                leading = { WeaveText("Published 12 December", style = Weave.type.callout, color = Weave.colors.textSecondary) },
                actions = {
                    WeaveButton("Edit", {}, kind = WeaveButtonKind.Secondary)
                    WeaveButton("Share", {})
                },
            )
        }
        DemoSection("Without leading") {
            WeaveBottomActionBar(actions = { WeaveButton("Save changes", {}) })
        }
        DemoSection("Divider off") {
            WeaveBottomActionBar(
                divider = false,
                leading = { WeaveText("மொத்தம் ₹1,299", style = Weave.type.bodyStrong) },
                actions = { WeaveButton("Payment", {}) },
            )
        }
        DemoSection("States") {
            Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
                WeaveBottomActionBar(
                    leading = { Total() },
                    actions = { WeaveButton("Paying", {}, loading = true) },
                )
                WeaveBottomActionBar(
                    leading = { Total() },
                    actions = { WeaveButton("Pay", {}, enabled = false) },
                )
                WeaveBottomActionBar(
                    leading = { WeaveText("Free delivery on orders over ₹499", style = Weave.type.callout, color = Weave.colors.textSecondary) },
                    actions = { WeaveButton("Checkout", {}) },
                )
            }
        }
        DemoSection("Sticky in a screen") {
            StickyScreen()
        }
    }
}

@Composable
private fun Total() {
    Column {
        WeaveText("Total", style = Weave.type.caption, color = Weave.colors.textSecondary)
        WeaveAmountText(1_299_00, "INR")
    }
}

/** A short screen whose list scrolls above the bar: the bar stays at the bottom edge. */
@Composable
private fun StickyScreen() {
    ScreenFrame(Weave.space.space18 * 4) {
        Column(Modifier.fillMaxSize()) {
            Column(Modifier.weight(1f).fillMaxWidth().padding(horizontal = Weave.space.screenGutter)) {
                WeaveListRow("Garden chairs", subtitle = "Two, teak", value = "₹8,400")
                WeaveListRow("Delivery", subtitle = "Thursday", value = "₹0")
                WeaveListRow("Gift wrap", subtitle = "Optional", value = "₹99")
            }
            WeaveBottomActionBar(
                modifier = Modifier.fillMaxWidth(),
                leading = { Total() },
                actions = { WeaveButton("Pay", {}) },
            )
        }
    }
}
