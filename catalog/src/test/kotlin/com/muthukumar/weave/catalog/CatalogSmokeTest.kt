package com.muthukumar.weave.catalog

import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import com.muthukumar.weave.WeaveTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Every catalog page composes in every theme: a broken entry, demo or recipe fails here, not on a phone. */
@RunWith(RobolectricTestRunner::class)
class CatalogSmokeTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun everyComponentEntryRendersInEveryTheme() {
        var theme by mutableStateOf(catalogThemes.first())
        var entry by mutableStateOf(catalogEntries.first())
        compose.setContent { WeaveTheme(theme, reduceMotion = true) { key(theme.name, entry.name) { entry.content() } } }
        for (t in catalogThemes) for (e in catalogEntries) {
            theme = t
            entry = e
            compose.waitForIdle()
        }
    }

    @Test
    fun everyDemoAndRecipeRendersInEveryTheme() {
        var theme by mutableStateOf(catalogThemes.first())
        var demo by mutableStateOf(demos.first())
        compose.setContent { WeaveTheme(theme, reduceMotion = true) { key(theme.name, demo.name) { demo.content {} } } }
        for (t in catalogThemes) for (d in demos) {
            theme = t
            demo = d
            compose.waitForIdle()
        }
    }

    @Test
    fun motionScreenListsTheWholeRegistry() {
        val settings = CatalogSettings().apply { reduceMotion = true }
        compose.setContent { WeaveTheme(settings.theme, reduceMotion = true) { MotionScreen(settings, onSettings = {}) } }
        compose.onNodeWithText("enter").assertExists()
        val registry = java.io.File("../tokens/motion.json").readText()
        val names = parseMotionRegistry(registry).map { it.name }
        assertTrue(names.size > 10)
        assertEquals(names, names.distinct())
    }

    @Test
    fun appStartsOnComponents() {
        compose.setContent { CatalogApp() }
        compose.waitForIdle()
        assertTrue(compose.onAllNodesWithText("Components").fetchSemanticsNodes().isNotEmpty())
    }
}
