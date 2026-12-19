package com.muthukumar.weave

import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.muthukumar.weave.preview.TemplateTheme
import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The four token groups every theme shares (F-METRICS, F-OPACITY, F-STROKE, F-TIMING) and the local z-order:
 * each default is pinned to the value in the contract. They are not read from a theme, so a change here changes
 * every component at once; this test is the place that makes such a change deliberate.
 */
class WeaveTokenDefaultsTest {
    @Test
    fun metricsMatchTheContract() {
        val m = Weave.metrics
        assertEquals(0.92f, m.sheetMaxHeight)
        assertEquals(0.18f, m.sheetDismissDistance)
        assertEquals(0.87f, m.drawerWidth)
        assertEquals(0.35f, m.swipeThreshold)
        assertEquals(0.70f, m.swipeSecondStage)
        assertEquals(0.20f, m.swipeIconGrowth)
        assertEquals(0.5f, m.pullResistance)
        assertEquals(1.5f, m.pullMaxOvershoot)
        assertEquals(0.08f, m.carouselScale)
        assertEquals(1.02f, m.reorderLiftScale)
        assertEquals(4f / 3f, m.thumbnailRatio)
        assertEquals(16f / 9f, m.mediaRatio)
        assertEquals(0.56f, m.chartBarWidth)
        assertEquals(0.25f, m.chartBarCorner)
        assertEquals(0.14f, m.heatmapGap)
        assertEquals(0.2f, m.sliderThumbRatio)
        assertEquals(1.3f, m.navLabelMaxScale)
        assertEquals(99, m.badgeMaxCount)
    }

    @Test
    fun opacityMatchesTheContract() {
        val o = Weave.opacity
        assertEquals(0.08f, o.hover)
        assertEquals(0.12f, o.focus)
        assertEquals(0.10f, o.pressed)
        assertEquals(0.16f, o.dragged)
        assertEquals(0.40f, o.dimmed)
        assertEquals(0.18f, o.track)
        assertEquals(0.14f, o.tileGround)
        assertEquals(0.09f, o.skeletonHighlightLight)
        assertEquals(0.16f, o.skeletonHighlightDark)
        assertEquals(0.40f, o.thinkingMin)
    }

    @Test
    fun strokeMatchesTheContract() {
        // A hairline is one pixel at any density, never one dp (which is 2–4 px on a modern screen).
        for (d in listOf(1f, 1.5f, 2f, 2.75f, 3f, 4f)) {
            val density = Density(d)
            assertEquals("hairline at ${d}x", 1f, with(density) { WeaveStroke(density).hairline.toPx() }, 1e-3f)
        }
        val s = WeaveStroke(Density(2f))
        assertEquals(2.dp, s.emphasis)
        assertEquals(2.dp, s.focus)
        assertEquals(2.dp, s.chartLine)
        assertEquals(2.5.dp, s.tick)
        assertEquals(1.75f, s.icon)
    }

    @Test
    fun namedSizeDefaultsForStatesAndTwoLineRows() {
        val size = TemplateTheme.definition.size
        assertEquals(280.dp, size.stateTextMaxWidth)
        assertEquals(64.dp, size.rowTwoLine)
    }

    @Test
    fun timingMatchesTheContract() {
        val t = Weave.timing
        assertEquals(4_000L, t.snackbarShort)
        assertEquals(8_000L, t.snackbarLong)
        assertEquals(1_800L, t.confirmHold)
        assertEquals(1_500L, t.tooltipHold)
        assertEquals(8_000L, t.undoWindow)
        assertEquals(250L, t.searchDebounce)
        assertEquals(30_000L, t.secretAutoHide)
        assertEquals(30_000L, t.resendCooldown)
    }

    @Test
    fun zOrderRisesInOrder() {
        assertEquals(0f, WeaveZ.content)
        assertEquals(1f, WeaveZ.raised)
        assertEquals(2f, WeaveZ.sticky)
        assertEquals(3f, WeaveZ.inlineOverlay)
        assertEquals(4f, WeaveZ.dragging)
    }
}
