package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface

/**
 * A screen's frame: top bar, content, bottom bar, a floating action at the bottom end and snackbars at
 * the bottom. Tab screens pass a [WeaveNavBar] as [bottomBar]; detail screens a [WeaveTopBar] with back.
 *
 * @param modifier applied to the screen.
 * @param topBar the top bar.
 * @param bottomBar the bottom bar.
 * @param floatingAction a [WeaveFab].
 * @param snackbarHostState where snackbars show; null for none.
 * @param content the screen's content.
 */
@WeaveComponent(WeaveCategory.Navigation, since = "0.1.0")
@Composable
public fun WeaveScaffold(
    modifier: Modifier = Modifier,
    topBar: @Composable () -> Unit = {},
    bottomBar: @Composable () -> Unit = {},
    floatingAction: @Composable () -> Unit = {},
    snackbarHostState: WeaveSnackbarHostState? = null,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    var barHeight by remember { mutableIntStateOf(0) }
    // The part of the navigation-bar inset the bottom bar does not already cover (all of it with no bar).
    val navInset = WindowInsets.navigationBars.getBottom(density)
    val lift = with(density) { (navInset - barHeight).coerceAtLeast(0).toDp() }
    WeaveSurface(modifier.fillMaxSize(), ground = Weave.colors.background) {
    Column(Modifier.fillMaxSize()) {
        topBar()
        Box(Modifier.weight(1f).fillMaxWidth()) {
            content()
            // The FAB sits above the snackbar; the host expands and collapses, so the FAB glides up and back.
            Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(bottom = lift), horizontalAlignment = Alignment.End) {
                Box(Modifier.padding(Weave.space.space4)) { floatingAction() }
                WeaveVisible(snackbarHostState, Modifier.fillMaxWidth()) { WeaveSnackbarHost(it) }
            }
        }
        Box(Modifier.onSizeChanged { barHeight = it.height }) { bottomBar() }
    }
    }
}

@Preview
@Composable
private fun WeaveScaffoldPreview() {
    WeavePreview { WeaveScaffold(topBar = { WeaveTopBar("Today") }) { WeaveText("Content") } }
}
