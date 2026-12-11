package com.muthukumar.weave.catalog

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Density
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveAxis
import com.muthukumar.weave.WeaveMode
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.WeaveThemeDefinition
import com.muthukumar.weave.components.WeaveNavBar
import com.muthukumar.weave.components.WeaveNavItem
import com.muthukumar.weave.components.WeaveScaffold
import com.muthukumar.weave.components.WeaveThemeReveal
import com.muthukumar.weave.components.WeaveThemeRevealState
import com.muthukumar.weave.components.rememberWeaveThemeRevealState
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import com.muthukumar.weave.theme.quill.QuillTheme
import com.muthukumar.weave.theme.tide.TideTheme
// weave:catalog-theme-imports (newTheme adds imports above this line)
import kotlinx.coroutines.launch

/** Every theme the catalog can show. */
internal val catalogThemes: List<WeaveThemeDefinition> = listOf(
    NorthstarTheme.definition,
    TideTheme.definition,
    QuillTheme.definition,
    // weave:catalog-theme-list (newTheme adds themes above this line)
)

/** What the catalog is showing in: theme, mode, font scale and reduce motion. */
@Stable
internal class CatalogSettings {
    var themeIndex by mutableIntStateOf(0)

    /** A mode key of the current theme, or null to follow the system. */
    var modeKey: String? by mutableStateOf(null)
    var fontScale by mutableFloatStateOf(1f)
    var reduceMotion by mutableStateOf(false)

    val theme: WeaveThemeDefinition get() = catalogThemes[themeIndex]
    val mode: WeaveMode? get() = theme.modes.firstOrNull { it.key == modeKey }
}

/** A page pushed over the tabs. Each draws its own top bar with a back button. */
internal sealed interface CatalogPage {
    data class Component(val entry: String) : CatalogPage
    data class Demo(val demo: String) : CatalogPage
}

/** The tabs of the catalog. */
internal enum class CatalogTab { Components, Motion, Patterns }

/** Back stack and tab; pages slide on the X axis. */
@Stable
internal class CatalogNavigation {
    var tab by mutableStateOf(CatalogTab.Components)
    var stack: List<CatalogPage> by mutableStateOf(emptyList())
    fun push(page: CatalogPage) {
        stack = stack + page
    }
    fun pop() {
        stack = stack.dropLast(1)
    }
}

/**
 * Theme changes go through [reveal]: the old look is captured and a circle of the new one grows from
 * [origin] (the settings button, top end).
 */
internal class CatalogChanger(private val reveal: WeaveThemeRevealState, private val scope: kotlinx.coroutines.CoroutineScope, private val origin: () -> Offset) {
    fun change(block: () -> Unit) {
        scope.launch { reveal.reveal(origin(), block) }
    }
}

@Composable
internal fun CatalogApp() {
    val settings = remember { CatalogSettings() }
    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density, settings.fontScale)) {
        WeaveTheme(settings.theme, settings.mode, reduceMotion = settings.reduceMotion) {
            val reveal = rememberWeaveThemeRevealState()
            val scope = rememberCoroutineScope()
            val window = LocalWindowInfo.current
            val changer = remember(reveal, scope) {
                CatalogChanger(reveal, scope) { Offset(window.containerSize.width.toFloat(), 0f) }
            }
            WeaveThemeReveal(reveal, Modifier.fillMaxSize()) { CatalogShell(settings, changer) }
        }
    }
}

@Composable
private fun CatalogShell(settings: CatalogSettings, changer: CatalogChanger) {
    val nav = remember { CatalogNavigation() }
    val motion = Weave.motion
    var settingsOpen by remember { mutableStateOf(false) }
    BackHandler(enabled = nav.stack.isNotEmpty()) { nav.pop() }
    AnimatedContent(
        nav.stack,
        Modifier.fillMaxSize(),
        transitionSpec = { motion.sharedAxis(WeaveAxis.X, forward = targetState.size >= initialState.size) },
        contentKey = { it.size to it.lastOrNull() },
        label = "catalog-pages",
    ) { stack ->
        when (val page = stack.lastOrNull()) {
            null -> CatalogTabs(nav, settings, onSettings = { settingsOpen = true })
            is CatalogPage.Component -> ComponentPage(page.entry, settings, onBack = nav::pop)
            is CatalogPage.Demo -> DemoPage(page.demo, onBack = nav::pop)
        }
    }
    SettingsSheet(settingsOpen, onDismiss = { settingsOpen = false }, settings, changer)
}

@Composable
private fun CatalogTabs(nav: CatalogNavigation, settings: CatalogSettings, onSettings: () -> Unit) {
    val motion = Weave.motion
    val items = listOf(
        WeaveNavItem(Weave.icons.menu, "Components"),
        WeaveNavItem(Weave.icons.refresh, "Motion"),
        WeaveNavItem(Weave.icons.file, "Patterns"),
    )
    WeaveScaffold(
        bottomBar = { WeaveNavBar(items, nav.tab.ordinal, { nav.tab = CatalogTab.entries[it] }) },
    ) {
        AnimatedContent(nav.tab, Modifier.fillMaxSize(), transitionSpec = { motion.fadeThrough() }, label = "catalog-tabs") { tab ->
            Box(Modifier.fillMaxSize()) {
                when (tab) {
                    CatalogTab.Components -> ComponentsScreen(onOpen = { nav.push(CatalogPage.Component(it)) }, onSettings = onSettings)
                    CatalogTab.Motion -> MotionScreen(settings, onSettings = onSettings)
                    CatalogTab.Patterns -> PatternsScreen(onOpen = { nav.push(CatalogPage.Demo(it)) }, onSettings = onSettings)
                }
            }
        }
    }
}
