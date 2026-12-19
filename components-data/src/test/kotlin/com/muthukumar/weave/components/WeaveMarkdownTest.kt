package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.createComposeRule
import com.muthukumar.weave.Weave
import com.muthukumar.weave.WeaveTheme
import com.muthukumar.weave.testing.assertWeaveA11y
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Markdown, its code block, and the parser behind it. */
@RunWith(RobolectricTestRunner::class)
class WeaveMarkdownTest {
    @get:Rule val compose = createComposeRule()

    private val sample = """
        Ship **wave 1** with `weaveCheck` green.

        ## Before you merge

        - run the checks
        - read the [review guide](https://example.com/guide) when a line wraps under its text
          - nested detail
        - tag only when asked

        ```kotlin
        fun main() = println("a long line that keeps going past the edge of the block so the fade shows where the rest is")
        ```
    """.trimIndent()

    @Test
    fun codeAndMarkdown() = compose.weaveSnapshot("WeaveMarkdown", weaveVariants(TestThemes.all)) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
            WeaveMarkdown(sample)
        }
    }

    @Test
    fun markdownBlocks() {
        val blocks = MarkdownBlocks.parse("# T\n\npara one\nstill one\n\n- a\n  - nested\n2. b\n```kotlin\ncode\n```")
        assertEquals(
            listOf(
                MarkdownBlocks.Kind.H1,
                MarkdownBlocks.Kind.Paragraph,
                MarkdownBlocks.Kind.Item,
                MarkdownBlocks.Kind.Item,
                MarkdownBlocks.Kind.Item,
                MarkdownBlocks.Kind.Code,
            ),
            blocks.map { it.kind },
        )
        assertEquals("para one still one", blocks[1].text)
        assertEquals("•", blocks[2].marker)
        assertEquals(0, blocks[2].level)
        assertEquals("nested", blocks[3].text)
        assertEquals("◦", blocks[3].marker)
        assertEquals(1, blocks[3].level)
        assertEquals("2.", blocks[4].marker)
        assertEquals(true, blocks[4].ordered)
        assertEquals("kotlin", blocks[5].language)
        assertEquals("code", blocks[5].text)
    }

    /** A screen reader hears the sentence once and opens the link from its actions, also after the app changed its callback. */
    @Test
    fun aScreenReaderOpensTheLinkWithTheLatestCallback() {
        val opened = mutableListOf<String>()
        var round by mutableStateOf("old")
        compose.setContent {
            WeaveTheme(TestThemes.default, reduceMotion = true) {
                val now = round
                WeaveMarkdown("Read the [full notes](https://example.com/notes) now", onLinkClick = { opened += "$now $it" })
            }
        }
        compose.assertWeaveA11y()
        round = "new"
        compose.waitForIdle()
        val actions = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.CustomActions)).fetchSemanticsNodes()
            .flatMap { it.config[SemanticsActions.CustomActions] }
        assertEquals(listOf("Open link full notes"), actions.map { it.label })
        compose.runOnIdle { actions.single().action() }
        assertEquals(listOf("new https://example.com/notes"), opened)
    }
}
