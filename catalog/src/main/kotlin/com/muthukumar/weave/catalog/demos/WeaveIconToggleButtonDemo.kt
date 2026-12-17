package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.DemoColumn
import com.muthukumar.weave.catalog.DemoSection
import com.muthukumar.weave.components.WeaveIconButtonSize
import com.muthukumar.weave.components.WeaveIconToggleButton

/** The catalog demo of [WeaveIconToggleButton]: the three favourites, both sizes, and the state kept while tapping. */
@Composable
internal fun WeaveIconToggleButtonDemo() {
    var favourite by remember { mutableStateOf(true) }
    var starred by remember { mutableStateOf(false) }
    var saved by remember { mutableStateOf(false) }
    DemoColumn {
        DemoSection("Off and on") {
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space3), verticalAlignment = Alignment.CenterVertically) {
                WeaveIconToggleButton(
                    Weave.icons.heart,
                    "Favourite",
                    favourite,
                    { favourite = it },
                    ground = true,
                    checkedIcon = Weave.icons.heartFilled,
                )
                WeaveIconToggleButton(
                    Weave.icons.star,
                    "Star",
                    starred,
                    { starred = it },
                    ground = true,
                    checkedIcon = Weave.icons.starFilled,
                )
                WeaveIconToggleButton(
                    Weave.icons.bookmark,
                    "Save for later",
                    saved,
                    { saved = it },
                    ground = true,
                    checkedIcon = Weave.icons.bookmarkFilled,
                )
            }
        }
        DemoSection("Sizes") {
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space3), verticalAlignment = Alignment.CenterVertically) {
                WeaveIconToggleButton(Weave.icons.heart, "Small favourite", false, {}, ground = true, size = WeaveIconButtonSize.Small)
                WeaveIconToggleButton(
                    Weave.icons.heart,
                    "Small favourite on",
                    true,
                    {},
                    ground = true,
                    size = WeaveIconButtonSize.Small,
                    checkedIcon = Weave.icons.heartFilled,
                )
                // Without a ground the filled icon alone carries the state.
                WeaveIconToggleButton(Weave.icons.bookmark, "Bookmark", false, {})
                WeaveIconToggleButton(
                    Weave.icons.bookmark,
                    "Bookmarked",
                    true,
                    {},
                    checkedIcon = Weave.icons.bookmarkFilled,
                )
            }
        }
        DemoSection("States") {
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space3), verticalAlignment = Alignment.CenterVertically) {
                WeaveIconToggleButton(Weave.icons.flag, "Flag", false, {}, ground = true, enabled = false)
                WeaveIconToggleButton(
                    Weave.icons.flag,
                    "Flagged",
                    true,
                    {},
                    ground = true,
                    enabled = false,
                )
                WeaveIconToggleButton(Weave.icons.heart, "Liked", true, {}, ground = true, checkedTint = Weave.colors.dangerText)
            }
        }
    }
}