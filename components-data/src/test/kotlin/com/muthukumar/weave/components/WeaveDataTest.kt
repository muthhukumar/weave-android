package com.muthukumar.weave.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.test.junit4.createComposeRule
import com.muthukumar.weave.Weave
import com.muthukumar.weave.testing.weaveSnapshot
import com.muthukumar.weave.testing.weaveVariants
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Tier 3 (components-data): code, links, Markdown and charts. */
@RunWith(RobolectricTestRunner::class)
class WeaveDataTest {
    @get:Rule val compose = createComposeRule()

    @Test
    fun inlineCodeAndLink() = compose.weaveSnapshot("WeaveInlineCode", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        Row(horizontalArrangement = Arrangement.spacedBy(Weave.space.space2)) {
            WeaveInlineCode("weaveCheck")
            WeaveLink("Learn more", {}, external = true)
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
    fun charts() = compose.weaveSnapshot("WeaveCharts", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        Column(verticalArrangement = Arrangement.spacedBy(Weave.space.space3)) {
            WeaveLineChart(listOf(WeaveSeries("Done", listOf(2f, 4f, 3f, 6f)), WeaveSeries("Added", listOf(3f, 3f, 5f, 4f))), height = Weave.space.space18)
            WeaveBarChart(listOf(3f, 5f, 2f, 6f, 4f), listOf("M", "T", "W", "T", "F"), height = Weave.space.space14)
            WeaveStackedBar(listOf(WeaveSegment("Rent", 1200f), WeaveSegment("Food", 400f)))
            WeaveSparkline(listOf(1f, 3f, 2f, 5f, 4f, 6f))
        }
    }

    @Test
    fun heatmap() = compose.weaveSnapshot("WeaveHeatmap", weaveVariants(TestThemes.all, fontScales = listOf(1f))) {
        WeaveHeatmap(List(14) { (it % 5) / 4f }, columns = 7)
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
