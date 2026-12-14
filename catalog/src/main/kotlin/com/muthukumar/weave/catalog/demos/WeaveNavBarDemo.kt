package com.muthukumar.weave.catalog.demos

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.muthukumar.weave.Weave
import com.muthukumar.weave.catalog.ScreenFrame
import com.muthukumar.weave.components.*

/** The catalog demo of [WeaveNavBar]. */
@Composable
internal fun WeaveNavBarDemo() {
    var i by remember { mutableIntStateOf(0) }
    ScreenFrame(Weave.space.space18 + Weave.space.space4) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.BottomCenter) {
            WeaveNavBar(
                listOf(WeaveNavItem(Weave.icons.check, "Today"), WeaveNavItem(Weave.icons.calendar, "Upcoming", WeaveNavBadge.Count(3)), WeaveNavItem(Weave.icons.search, "Search")),
                i,
                { i = it },
            )
        }
    }
}
