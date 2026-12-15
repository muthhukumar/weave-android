package com.muthukumar.weave.components

private fun leaf(m: Modifier) {
    // BoxWithConstraints(m) { } in a comment is fine
    BoxWithConstraints(m) { }
    SubcomposeLayout(m) { }
    BoxWithConstraints { }
    Layout(m) { }
}
