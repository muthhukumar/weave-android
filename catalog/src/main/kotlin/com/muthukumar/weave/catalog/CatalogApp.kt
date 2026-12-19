package com.muthukumar.weave.catalog

import android.app.Activity
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.listSaver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.unit.Density
import androidx.core.view.WindowCompat
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveMode
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.WeaveThemeDefinition
import com.muthukumar.weave.components.WeaveNavBar
import com.muthukumar.weave.components.WeaveNavItem
import com.muthukumar.weave.components.WeaveScaffold
import com.muthukumar.weave.components.WeaveScreens
import com.muthukumar.weave.components.WeaveScreensState
import com.muthukumar.weave.components.WeaveTabScreens
import com.muthukumar.weave.components.WeaveThemeReveal
import com.muthukumar.weave.components.WeaveThemeRevealState
import com.muthukumar.weave.components.rememberWeaveScreensState
import com.muthukumar.weave.components.rememberWeaveThemeRevealState
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/** The theme the catalog shows. */
internal val catalogThemes: List<WeaveThemeDefinition> = listOf(NorthstarTheme.definition)

/** What the catalog is showing in: mode, font scale, reduce motion and haptics. Survives rotation ([Saver]). */
@Stable
internal class CatalogSettings {
    /** A mode key of the current theme, or null to follow the system. */
    var modeKey: String? by mutableStateOf(null)
    var fontScale by mutableFloatStateOf(1f)
    var reduceMotion by mutableStateOf(false)
    var haptics by mutableStateOf(true)

    val theme: WeaveThemeDefinition get() = catalogThemes.first()
    val mode: WeaveMode? get() = theme.modes.firstOrNull { it.key == modeKey }

    companion object {
        val Saver: Saver<CatalogSettings, Any> = listSaver(
            save = { listOf(it.modeKey ?: "", it.fontScale, it.reduceMotion, it.haptics) },
            restore = { v ->
                CatalogSettings().apply {
                    // Older builds saved the theme index first; ignore it if a saved state survives an update.
                    val base = if (v.first() is Int) 1 else 0
                    modeKey = (v[base] as String).ifEmpty { null }
                    fontScale = v[base + 1] as Float
                    reduceMotion = v[base + 2] as Boolean
                    haptics = v[base + 3] as Boolean
                }
            },
        )
    }
}

/** A page pushed over the tabs. Each draws its own top bar with a back button. */
internal sealed interface CatalogPage {
    /** The tabs: the root of the stack. */
    data object Home : CatalogPage
    data class Component(val entry: String) : CatalogPage
    data class Demo(val demo: String) : CatalogPage
    data class Template(val name: String) : CatalogPage
    data class Flow(val title: String) : CatalogPage

    companion object {
        /** Pages are saved as strings, so the open stack survives rotation and process death. */
        val Saver: Saver<CatalogPage, String> = Saver(
            save = {
                when (it) {
                    Home -> "home"
                    is Component -> "c:${it.entry}"
                    is Demo -> "d:${it.demo}"
                    is Template -> "t:${it.name}"
                    is Flow -> "f:${it.title}"
                }
            },
            restore = {
                when {
                    it.startsWith("c:") -> Component(it.removePrefix("c:"))
                    it.startsWith("d:") -> Demo(it.removePrefix("d:"))
                    it.startsWith("t:") -> Template(it.removePrefix("t:"))
                    it.startsWith("f:") -> Flow(it.removePrefix("f:"))
                    else -> Home
                }
            },
        )
    }
}

/** The tabs of the catalog, in nav-bar order: components, templates, flows, patterns, motion. */
internal enum class CatalogTab { Components, Templates, Flows, Patterns, Motion }

/** Back stack (root: the tabs) and the selected tab, both kept across rotation. [WeaveScreens] keeps every open page's state. */
@Stable
internal class CatalogNavigation(val screens: WeaveScreensState<CatalogPage>, tab: MutableState<CatalogTab>) {
    var tab by tab
    fun push(page: CatalogPage) = screens.push(page)
    fun pop() {
        screens.pop()
    }
}

/**
 * Mode changes go through [reveal]: the old look is captured and a circle of the new one grows from
 * [origin] (the settings button, top end).
 */
internal class CatalogChanger(
    private val reveal: WeaveThemeRevealState,
    private val scope: kotlinx.coroutines.CoroutineScope,
    private val window: WindowInfo,
    private val origin: () -> Offset,
) {
    /** [closeSheet] first: a sheet is a window above the app, so it would cover the circle. The app has focus once it is gone. */
    fun change(closeSheet: () -> Unit, block: () -> Unit) {
        scope.launch {
            closeSheet()
            withTimeoutOrNull(SHEET_GONE_MS) { snapshotFlow { window.isWindowFocused }.first { it } }
            reveal.reveal(origin(), block)
        }
    }

    private companion object {
        /** Changes the theme anyway if the app never gets focus back (another window is on top). */
        const val SHEET_GONE_MS = 1_000L
    }
}

@Composable
internal fun CatalogApp() {
    val settings = rememberSaveable(saver = CatalogSettings.Saver) { CatalogSettings() }
    val density = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(density.density, settings.fontScale)) {
        // Mode changes play the reveal circle: the colours switch at once under it, with no cross-fade.
        WeaveTheme(settings.theme, settings.mode, reduceMotion = settings.reduceMotion, hapticsEnabled = settings.haptics, animateColors = false) {
            SystemBarsFollowMode()
            val reveal = rememberWeaveThemeRevealState()
            val scope = rememberCoroutineScope()
            val window = LocalWindowInfo.current
            val changer = remember(reveal, scope) {
                CatalogChanger(reveal, scope, window) { Offset(window.containerSize.width.toFloat(), 0f) }
            }
            WeaveThemeReveal(reveal, Modifier.fillMaxSize()) { CatalogShell(settings, changer) }
        }
    }
}

/**
 * Status and navigation bar icons light on a dark mode and dark on a light one, whatever the system mode.
 * A nested theme (a demo forcing its own mode) calls it again: it applies its own polarity while shown and
 * puts back the one it found when it leaves.
 */
@Composable
internal fun SystemBarsFollowMode() {
    val dark = Weave.mode.isDark
    val view = LocalView.current
    if (view.isInEditMode) return
    DisposableEffect(dark) {
        val window = (view.context as? Activity)?.window
        val bars = window?.let { WindowCompat.getInsetsController(it, view) }
        val before = bars?.isAppearanceLightStatusBars
        bars?.isAppearanceLightStatusBars = !dark
        bars?.isAppearanceLightNavigationBars = !dark
        onDispose {
            if (bars != null && before != null) {
                bars.isAppearanceLightStatusBars = before
                bars.isAppearanceLightNavigationBars = before
            }
        }
    }
}

@Composable
private fun CatalogShell(settings: CatalogSettings, changer: CatalogChanger) {
    val screens = rememberWeaveScreensState<CatalogPage>(CatalogPage.Home, saver = CatalogPage.Saver)
    val tab = rememberSaveable { mutableStateOf(CatalogTab.Components) }
    val nav = remember(screens) { CatalogNavigation(screens, tab) }
    var settingsOpen by rememberSaveable { mutableStateOf(false) }
    // Pages open on the screen push (a few dp and a fade, back is the reverse) and every open page keeps its scroll position (WeaveScreens).
    WeaveScreens(screens, Modifier.fillMaxSize()) { page ->
        when (page) {
            CatalogPage.Home -> CatalogTabs(nav, settings, onSettings = { settingsOpen = true })
            is CatalogPage.Component -> ComponentPage(page.entry, settings, onBack = nav::pop)
            is CatalogPage.Demo -> DemoPage(page.demo, onBack = nav::pop)
            is CatalogPage.Template -> TemplatePage(page.name, settings, onBack = nav::pop)
            is CatalogPage.Flow -> FlowPage(page.title, settings, onBack = nav::pop)
        }
    }
    SettingsSheet(settingsOpen, onDismiss = { settingsOpen = false }, settings, changer)
}

@Composable
private fun CatalogTabs(nav: CatalogNavigation, settings: CatalogSettings, onSettings: () -> Unit) {
    val items = listOf(
        WeaveNavItem(CatalogTab.Components, "Parts", Weave.icons.grid),
        WeaveNavItem(CatalogTab.Templates, "Screens", Weave.icons.board),
        WeaveNavItem(CatalogTab.Flows, "Flows", Weave.icons.forward),
        WeaveNavItem(CatalogTab.Patterns, "Patterns", Weave.icons.sliders),
        WeaveNavItem(CatalogTab.Motion, "Motion", Weave.icons.sparkles),
    )
    WeaveScaffold(
        bottomBar = { WeaveNavBar(items, nav.tab, { nav.tab = it }) },
        // Let each tab's inner scaffold/top bar receive status bar and cutout insets so the header surface
        // paints seamlessly behind the status bar when scrolled instead of leaving an outer background band.
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
    ) {
        // Every tab keeps its own state (scroll position, search) while the user is on another tab.
        WeaveTabScreens(nav.tab) { tab ->
            when (tab) {
                CatalogTab.Components -> ComponentsScreen(onOpen = { nav.push(CatalogPage.Component(it)) }, onSettings = onSettings)
                CatalogTab.Templates -> TemplatesScreen(onOpen = { nav.push(CatalogPage.Template(it)) }, onSettings = onSettings)
                CatalogTab.Flows -> FlowsScreen(onOpen = { nav.push(CatalogPage.Flow(it)) }, onSettings = onSettings)
                CatalogTab.Patterns -> PatternsScreen(onOpen = { nav.push(CatalogPage.Demo(it)) }, onSettings = onSettings)
                CatalogTab.Motion -> MotionScreen(settings, onSettings = onSettings)
            }
        }
    }
}
