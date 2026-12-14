package com.muthukumar.weave.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveCategory
import com.muthukumar.weave.WeaveComponent
import com.muthukumar.weave.WeavePreview
import com.muthukumar.weave.WeaveSurface
import com.muthukumar.weave.components.internal.ignoreInputWhen

/**
 * The screens behind a bottom nav bar: one per tab, switched in place. Each tab keeps its own state
 * (scroll position, search text) while another is shown, and draws on the page's `background`. Switching
 * fades the new tab in over the old one (`Weave.motion.tabSwitch()`), so the page never empties or flashes.
 *
 * ```
 * WeaveScaffold(bottomBar = { WeaveNavBar(items, tab.ordinal, { tab = Tab.entries[it] }) }) {
 *     WeaveTabScreens(tab) { t -> when (t) { Tab.Home -> HomeScreen(); Tab.Search -> SearchScreen() } }
 * }
 * ```
 *
 * @param selected the tab shown; its `toString()` keys its saved state, so tabs need distinct names
 *   (an enum is ideal).
 * @param modifier applied to the container.
 * @param screen the content of one tab.
 */
@WeaveComponent(WeaveCategory.Navigation, since = "0.1.0")
@Composable
public fun <T : Any> WeaveTabScreens(selected: T, modifier: Modifier = Modifier, screen: @Composable (T) -> Unit) {
    val motion = Weave.motion
    val holder = rememberSaveableStateHolder()
    val latest = rememberUpdatedState(selected)
    AnimatedContent(selected, modifier.fillMaxSize(), transitionSpec = { motion.tabSwitch() }, label = "weave-tab-screens") { tab ->
        // Opaque: the incoming tab covers the outgoing one as it fades in, so nothing shows through.
        // The outgoing tab no longer takes taps meant for the new one.
        WeaveSurface(Modifier.fillMaxSize().ignoreInputWhen(tab) { tab != latest.value }, ground = Weave.colors.background) {
            holder.SaveableStateProvider("weave-tab:$tab") { screen(tab) }
        }
    }
}

@Preview
@Composable
private fun WeaveTabScreensPreview() {
    WeavePreview { WeaveTabScreens("Inbox") { WeaveText(it) } }
}
