package fixture

import androidx.compose.runtime.key
import androidx.compose.foundation.layout.size
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.width as wide

/** @param key the key. */
fun unused(key: Int) = Weave.size.iconSm + WeaveForEach(items, key = { it.id }) + show(size = 2)
