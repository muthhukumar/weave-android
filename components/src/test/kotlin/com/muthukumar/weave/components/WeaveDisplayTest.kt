package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.ui.test.junit4.createComposeRule
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Badges, avatars, tiles, code, links, Markdown and the carousel. */
@RunWith(RobolectricTestRunner::class)
class WeaveDisplayTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun badgesAndAvatars() = compose.weaveSnapshot("WeaveBadge", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                WeaveBadge("Pro")
                WeaveBadge("Beta", tone = WeaveTone.Accent)
                WeaveBadge("Limit", tone = WeaveTone.Warning)
                WeaveBadge("3", solid = true)
                WeaveBadge("New", tone = WeaveTone.Accent, solid = true)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                WeaveAvatar("Ada Lovelace")
                WeaveAvatar("Grace Hopper")
                WeaveIconTile(Weave.icons.calendar)
                WeaveIconTile(Weave.icons.warning, tint = Weave.colors.warning)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
                WeaveInlineCode("weaveCheck")
                WeaveLink("Learn more", {}, external = true)
            }
        }
    }

    @Test
    fun codeAndMarkdown() = compose.weaveSnapshot("WeaveMarkdown", weaveVariants(TestThemes.all)) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
            WeaveMarkdown("## Plan\nShip **wave 1** with `weaveCheck` green. *Soon.*\n- icons\n- buttons\n1. record\n2. verify")
            WeaveCodeBlock("fun main() = println(\"hi\")", language = "kotlin")
        }
    }

    @Test
    fun carousel() = compose.weaveSnapshot("WeaveCarousel", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        val state = rememberPagerState(initialPage = 1) { 3 }
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
            WeaveCarousel(state) { WeaveCard { WeaveText("Card ${it + 1}", style = Weave.type.title) } }
            WeavePageDots(count = 3, current = 1)
        }
    }

    @Test
    fun markdownBlocks() {
        val blocks = MarkdownBlocks.parse("# T\n\npara one\nstill one\n\n- a\n2. b\n```\ncode\n```")
        assertEquals(
            listOf(MarkdownBlocks.Kind.H1, MarkdownBlocks.Kind.Paragraph, MarkdownBlocks.Kind.Item, MarkdownBlocks.Kind.Item, MarkdownBlocks.Kind.Code),
            blocks.map { it.kind },
        )
        assertEquals("para one still one", blocks[1].text)
        assertEquals("2.  ", blocks[3].prefix)
        assertEquals("code", blocks[4].text)
    }
}
