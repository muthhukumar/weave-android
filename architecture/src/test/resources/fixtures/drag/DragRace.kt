package com.muthukumar.weave.components

private fun dragging(m: Modifier, scope: CoroutineScope, offset: Animatable) {
    // scope.launch { offset.snapTo(1f) } in a comment is fine
    val state = rememberDraggableState { delta -> scope.launch { offset.snapTo(offset.value + delta) } }
    m.draggable(
        rememberDraggableState { delta ->
            scope.launch(Dispatchers.Main) {
                val next = offset.value + delta
                offset.snapTo(next)
            }
        },
        onDragStopped = { offset.animateTo(0f) },
    )
    m.pointerInput(Unit) { detectHorizontalDragGestures { _, delta -> scope.launch { offset.snapTo(delta) } } }
    m.draggable(
        rememberDraggableState { delta -> scope.launch(start = CoroutineStart.UNDISPATCHED) { offset.snapTo(delta) } },
        onDragStopped = { offset.snapTo(0f); scope.launch { offset.animateTo(0f) } },
    )
    scope.launch { offset.snapTo(0f) }
}
