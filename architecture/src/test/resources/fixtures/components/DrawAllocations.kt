package com.muthukumar.weave.components

private fun drawing(m: Modifier) {
    Canvas(m) {
        val path = Path()
        drawPath(path, Color.Red)
        // Path() in a comment is fine
    }
    m.drawBehind { drawRect(Brush.linearGradient(listOf(Color.Red, Color.Blue))) }
    m.drawWithContent {
        if (size.width > 0f) { drawIntoCanvas { it.drawRect(bounds, Paint()) } }
    }
    m.drawWithCache {
        val cached = Path()
        val brush = Brush.verticalGradient(colors)
        onDrawBehind {
            drawPath(cached, brush)
            drawText(TextMeasurer(resolver, density, direction), "x")
            drawPath(android.graphics.Path(), brush)
        }
    }
    val kept = remember { Path() }
    Canvas(m) { kept.rewind(); clipPath(kept) { drawRect(Color.Red) }; "Path()" }
}
