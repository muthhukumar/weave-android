package com.muthukumar.weave.catalog

import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.muthukumar.weave.WeaveTemplateKind
import com.muthukumar.weave.WeaveTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
        var demo by mutableStateOf<Demo?>(demos.first())
        var template by mutableStateOf<TemplateEntry?>(templateEntries.firstOrNull())
        var flow by mutableStateOf<FlowEntry?>(flowEntries.firstOrNull())
        compose.setContent {
            WeaveTheme(theme, reduceMotion = true) {
                key(theme.name, demo?.name, template?.name, flow?.title) {
                    demo?.content?.invoke {}
                    template?.content?.invoke()
                    flow?.content?.invoke()
                }
            }
        }
        for (t in catalogThemes) for (d in demos) {
            theme = t
            demo = d
            compose.waitForIdle()
        }
        // Templates and flows are recipe-backed pages too: they render in every theme once they exist.
        for (t in catalogThemes) for (e in templateEntries) {
            theme = t
            template = e
            compose.waitForIdle()
        }
        for (t in catalogThemes) for (f in flowEntries) {
            theme = t
            flow = f
            compose.waitForIdle()
        }
    }

    @Test
    fun motionScreenListsTheClosedVocabulary() {
        val settings = CatalogSettings().apply { reduceMotion = true }
        compose.setContent { WeaveTheme(settings.theme, reduceMotion = true) { MotionScreen(settings, onSettings = {}) } }
        compose.onNodeWithText("snappy").assertExists()
        val names = motionVocabulary.map { it.name }
        assertEquals(names, names.distinct())
        // SPEC › Motion: 2 spatial + 2 effects + 4 loops + 10 transitions, and the opt-in list placement.
        assertEquals(19, names.size)
    }

    @Test
    fun appStartsOnComponents() {
        compose.setContent { CatalogApp() }
        compose.waitForIdle()
        assertTrue(compose.onAllNodesWithText("Components").fetchSemanticsNodes().isNotEmpty())
    }

    @Test
    fun theTabsAreComponentsTemplatesFlowsPatternsMotion() {
        assertEquals(
            listOf("Components", "Templates", "Flows", "Patterns", "Motion"),
            CatalogTab.entries.map { it.name },
        )
    }

    @Test
    fun templatesAndFlowsTabsShowTheirEmptyStates() {
        compose.setContent { CatalogApp() }
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Templates").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("No templates yet").assertExists()
        compose.onNodeWithContentDescription("Flows").performClick()
        compose.waitForIdle()
        compose.onNodeWithText("No flows yet").assertExists()
    }

    @Test
    fun theComponentSearchMatchesNamesAndKeywords() {
        val button = catalogEntries.first { it.name == "WeaveButton" }
        assertTrue(button.matchesSearch("button"))
        assertTrue(button.matchesSearch("  BUTTON  "))
        assertFalse(button.matchesSearch("zzz"))
        assertTrue(button.matchesSearch(""))
        // Keywords come from the generated index; a keyword finds its component and nothing else.
        val keywords = mapOf("WeaveBadge" to listOf("unread", "notification dot"))
        val badge = catalogEntries.first { it.name == "WeaveBadge" }
        assertTrue(badge.matchesSearch("unread", keywords))
        assertTrue(badge.matchesSearch("notification", keywords))
        assertFalse(button.matchesSearch("unread", keywords))
    }

    @Test
    fun theGeneratedIndexOnlyNamesComponentsThatExist() {
        // A stale index (a renamed component) would make the search drop it silently.
        val names = catalogEntries.map { it.name }.toSet() + templateEntries.map { it.name }
        assertTrue(weaveComponentKeywords.keys.all { it in names })
    }

    @Test
    fun aTemplateIsFoundByItsKindAndKeywords() {
        val entry = TemplateEntry("WeaveListScreen", WeaveTemplateKind.Collection) {}
        assertTrue(entry.matchesSearch("list"))
        assertTrue(entry.matchesSearch("collection"))
        assertTrue(entry.matchesSearch("inbox", mapOf("WeaveListScreen" to listOf("inbox", "task list"))))
        assertFalse(entry.matchesSearch("calendar"))
    }

    @Test
    fun aSearchWithNoMatchShowsTheEmptyState() {
        compose.setContent { WeaveTheme(catalogThemes.first(), reduceMotion = true) { ComponentsScreen(onOpen = {}, onSettings = {}) } }
        compose.onNode(hasSetTextAction()).performTextInput("zzzz")
        compose.waitForIdle()
        compose.onNodeWithText("No component matches “zzzz”").assertExists()
    }
}
