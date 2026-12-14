package com.muthukumar.weave.catalog.demos

import androidx.compose.runtime.Composable
import com.muthukumar.weave.WeaveGroupSeparator
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.WeaveGroup
import com.muthukumar.weave.components.WeaveListRow

/** The catalog demo of [WeaveGroup]: the corners of one, two and three rows, in both separators. */
@Composable
internal fun WeaveGroupDemo() {
    DemoColumn {
        DemoSection("One, two and three rows") {
            WeaveGroup {
                item { WeaveListRow("One row, rounded at both ends", value = "1", onClick = {}) }
            }
            WeaveGroup {
                item { WeaveListRow("First of two", value = "2", onClick = {}) }
                item { WeaveListRow("Last of two", value = "2", onClick = {}) }
            }
            WeaveGroup {
                item { WeaveListRow("First of three", value = "3", onClick = {}) }
                item { WeaveListRow("Middle of three", value = "3", onClick = {}) }
                item { WeaveListRow("Last of three", value = "3", onClick = {}) }
            }
        }
        DemoSection("Dividers") {
            WeaveGroup(separator = WeaveGroupSeparator.Divider) {
                item { WeaveListRow("Account", chevron = true, onClick = {}) }
                item { WeaveListRow("Appearance", value = "System", onClick = {}) }
                item { WeaveListRow("Sign out", onClick = {}) }
            }
        }
    }
}
