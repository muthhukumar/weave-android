package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Column
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import com.muthukumar.weave.theme.quill.QuillTheme
import com.muthukumar.weave.WeaveTheme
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
        compose.setContent { WeaveTheme(QuillTheme.definition, reduceMotion = true) { WeaveMenuSection("Sort") { WeaveMenuItem("Newest first", {}) } } }
        compose.onNodeWithText("Sort").assert(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
    }

    /** A section with no rows shows nothing: not its title, not a gap. */
    @Test
    fun anEmptySectionShowsNothing() {
        compose.setContent { WeaveTheme(QuillTheme.definition, reduceMotion = true) { WeaveMenuSection("Sort") { } } }
        compose.onNodeWithText("Sort").assertDoesNotExist()
    }

    /** A row that comes and goes counts: while it is hidden the title goes too. */
    @Test
    fun aSectionWithOnlyAHiddenRowShowsNothing() {
        compose.setContent {
            WeaveTheme(QuillTheme.definition, reduceMotion = true) {
                WeaveMenuSection("Sort") { WeaveVisible<String>(null) { WeaveMenuItem(it, {}) } }
            }
        }
        compose.onNodeWithText("Sort").assertDoesNotExist()
    }

    /** Uppercase headers (Northstar) capitalise the title. */
    @Test
    fun anUppercaseHeaderThemeCapitalisesTheTitle() {
        compose.setContent { NorthstarTheme(reduceMotion = true) { WeaveMenuSection("Sort") { WeaveMenuItem("Newest first", {}) } } }
        compose.onNodeWithText("SORT").assertExists()
    }

    /** A sentence-case theme (Quill) leaves the title as written. */
    @Test
    fun aSentenceCaseThemeLeavesTheTitleAsWritten() {
        compose.setContent { WeaveTheme(QuillTheme.definition, reduceMotion = true) { WeaveMenuSection("Sort") { WeaveMenuItem("Newest first", {}) } } }
        compose.onNodeWithText("Sort").assertExists()
    }
}
