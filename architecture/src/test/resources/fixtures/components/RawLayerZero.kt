package com.muthukumar.weave.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.material3.ripple
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.input.pointer.pointerInput

private fun raw(m: Modifier) {
    m.then(androidx.compose.foundation.background(Color.Red))
    m.drawBehind { }.pointerInput(Unit) { }
    // m.background(Color.Red) in a comment is fine
}
