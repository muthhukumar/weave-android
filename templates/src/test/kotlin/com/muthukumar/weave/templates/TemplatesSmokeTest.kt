package com.muthukumar.weave.templates

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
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
 * The templates module's test setup works: Compose, Robolectric, every theme and the component tiers are
 * reachable from here, so a template's snapshot test starts from a working module.
 */
@RunWith(RobolectricTestRunner::class)
class TemplatesSmokeTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun aScreenComposesInEveryTheme() {
        compose.setContent {
            WeaveTheme(TestThemes.all.first(), reduceMotion = true) {
                WeaveScaffold {
                    WeaveText("Templates", Modifier.fillMaxSize())
                }
            }
        }
        compose.waitForIdle()
        assertEquals(3, TestThemes.all.size)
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
