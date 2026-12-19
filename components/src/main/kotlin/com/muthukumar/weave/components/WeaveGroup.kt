package com.muthukumar.weave.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveGroupLayout
import com.muthukumar.weave.WeaveGroupScope
import com.muthukumar.weave.WeaveGroupSeparator
import com.muthukumar.weave.WeavePreview

/**
 * A grouped stack of rows on the theme's surface: only the outer corners are rounded, and the rows are
 * separated by a hairline gap (each row its own card, iOS-style settings groups) or by dividers. Declare
 * each row with `item { }`; conditional items are fine. Rows inside know their position and draw square.
 * Under a Borders elevation theme the group draws one hairline outline: around the whole group for dividers, or
 * around each card for gaps.
 *
 * ```
 * WeaveGroup {
 *     item { WeaveListRow("Account", chevron = true, onClick = openAccount) }
 *     if (signedIn) item { WeaveListRow("Sign out", onClick = signOut) }
 * }
 * ```
 *
 * In a lazy list, use [weaveGroup] instead: it is the same picture, row by row, and composes only what is on screen.
 *
 * @param modifier applied to the group.
 * @param separator a gap between rows, or hairline dividers.
 * @param dividerInset start inset of dividers (to line up with text after leading icons); full width by default.
 * @param content the rows, each in `item { }`.
 */
@WeaveComponent(WeaveCategory.Layout, since = "0.1.0")
@Composable
public fun WeaveGroup(
    modifier: Modifier = Modifier,
    separator: WeaveGroupSeparator = WeaveGroupSeparator.Gap,
    dividerInset: Dp = Dp(0f),
    content: WeaveGroupScope.() -> Unit,
) {
    WeaveGroupLayout(modifier, separator, dividerInset, content)
}

@Preview
@Composable
private fun WeaveGroupPreview() {
    WeavePreview {
        WeaveGroup {
            item { WeaveListRow("Account", chevron = true) }
            item { WeaveListRow("Appearance", value = "System", chevron = true) }
        }
    }
}
