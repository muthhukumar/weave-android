package com.muthukumar.weave.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveChanged
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeaveGroupLayout
import com.muthukumar.weave.WeaveGroupScope
import com.muthukumar.weave.WeaveGroupSeparator
import com.muthukumar.weave.WeavePreview

/**
 * A grouped stack of rows on the theme's surface: divided by inset hairlines under a Borders theme and by gaps
 * otherwise. Declare each row with `item { }`; conditional items are fine. Under Borders a divider group draws
 * one outline around the whole group; an explicit gap draws each row as its own card with full corners and one
 * outline, `space2` apart.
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
 * @param separator a gap between rows, or hairline dividers; null uses the theme's (dividers under Borders,
 *   gaps otherwise).
 * @param dividerInset start inset of dividers, `space4` by default so the line starts under the text.
 * @param content the rows, each in `item { }`.
 */
@WeaveComponent(WeaveCategory.Layout, since = "0.1.0")
@WeaveChanged("0.5.0", "Default separator follows the theme (dividers under Borders), divider inset defaults to space4, and a gap draws separate cards at space2 apart with full corners.")
@Composable
public fun WeaveGroup(
    modifier: Modifier = Modifier,
    separator: WeaveGroupSeparator? = null,
    dividerInset: Dp = Weave.space.space4,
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
