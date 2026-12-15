package fixture

import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.key
import androidx.compose.foundation.layout.size
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.width as wide
import kotlin.math.abs
import com.example.Selection

/** Uses [remember] and [Selection.active] in KDoc only. */
fun used() {
    val a by lazy { 1 }
    key(a) { }
    Modifier.size(4).wide(2)
    val px = 12.dp.toPx()
    val c: Color = Color.Red
    listOf(1).map(::abs)
    val pair = 1 to 2
}
