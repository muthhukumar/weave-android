package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Sections: their title, its heading, and a title that leaves with the last row. */
@RunWith(RobolectricTestRunner::class)
class WeaveMenuSectionTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun menuSections() = compose.weaveSnapshot("WeaveMenuSection", weaveVariants(TestThemes.all)) {
        Column {
            WeaveMenuSection("Sort") {
                WeaveMenuItem("Newest first", {}, selected = true)
                WeaveMenuItem("Oldest first", {})
            }
            WeaveMenuSection("View") {
                WeaveMenuItem("List", {})
            }
        }
    }

    /** The title is a heading, so a screen reader can jump to it. */
    @Test
    fun theTitleIsAHeading() {
        compose.setContent { FixtureTheme(reduceMotion = true) { WeaveMenuSection("Sort") { WeaveMenuItem("Newest first", {}) } } }
        compose.onNodeWithText("Sort").assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
    }

    /** A section with no rows shows nothing: not its title, not a gap. */
    @Test
    fun anEmptySectionShowsNothing() {
        compose.setContent { FixtureTheme(reduceMotion = true) { WeaveMenuSection("Sort") { } } }
        compose.onNodeWithText("Sort").assertDoesNotExist()
    }

    /** A row that comes and goes counts: while it is hidden the title goes too. */
    @Test
    fun aSectionWithOnlyAHiddenRowShowsNothing() {
        compose.setContent {
            FixtureTheme(reduceMotion = true) {
                WeaveMenuSection("Sort") { WeaveVisible<String>(null) { WeaveMenuItem(it, {}) } }
            }
        }
        compose.onNodeWithText("Sort").assertDoesNotExist()
    }

    /** A theme that asks for uppercase headers capitalises the title; that is still the token default. */
    @Test
    fun anUppercaseHeaderThemeCapitalisesTheTitle() {
        val upper = TestThemes.default.copy(style = TestThemes.default.style.copy(uppercaseHeaders = true))
        compose.setContent { WeaveTheme(upper, mode = upper.defaultLight, reduceMotion = true) { WeaveMenuSection("Sort") { WeaveMenuItem("Newest first", {}) } } }
        compose.onNodeWithText("SORT").assertExists()
    }

    /** Northstar and a sentence-case theme leave the title as written. */
    @Test
    fun aSentenceCaseThemeLeavesTheTitleAsWritten() {
        compose.setContent {
            Column {
                NorthstarTheme(reduceMotion = true) { WeaveMenuSection("Sort") { WeaveMenuItem("Newest first", {}) } }
                FixtureTheme(reduceMotion = true) { WeaveMenuSection("View") { WeaveMenuItem("List", {}) } }
            }
        }
        compose.onNodeWithText("Sort").assertExists()
        compose.onNodeWithText("View").assertExists()
    }
}
