package com.muthukumar.weave.templates

import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.muthukumar.weave.WeaveTemplateKind
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.components.WeaveScaffold
import com.muthukumar.weave.components.WeaveText
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * The templates module's test setup works: Compose, Robolectric, every theme and mode, and the component tiers
 * are reachable from here, so a template's snapshot test starts from a working module.
 */
@RunWith(RobolectricTestRunner::class)
class TemplatesSmokeTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun aScreenComposesInEveryThemeAndMode() {
        var theme by mutableStateOf(TestThemes.all.first())
        var mode by mutableStateOf(theme.modes.first())
        compose.setContent {
            WeaveTheme(theme, mode, reduceMotion = true) {
                key(theme.name, mode.key) {
                    WeaveScaffold { WeaveText("Templates") }
                }
            }
        }
        for (t in TestThemes.all) for (m in t.modes) {
            theme = t
            mode = m
            compose.waitForIdle()
            compose.onNodeWithText("Templates").assertExists()
        }
    }

    @Test
    fun everyTemplateKindExists() {
        // F-ANNOT: the closed list of screen kinds the docs index groups templates by.
        assertEquals(
            listOf(
                "Shell", "Collection", "Detail", "Form", "Settings", "Search", "Entry", "Status",
                "Conversation", "Feed", "Dashboard", "Calendar", "Board", "Session", "Utility",
            ),
            WeaveTemplateKind.entries.map { it.name },
        )
        assertEquals("0.2.0", WeaveTemplatesInfo.SINCE)
    }
}
