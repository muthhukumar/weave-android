package fixture

import com.example.Imported

/**
 * KDoc links [com.example.Linked] and [com.example.Other.item] are prose, not code.
 */
private val sample = "com.example.InString is text"

fun good(value: Imported): Imported = value

fun bad(now: java.time.Instant) {
    val thing: com.example.Thing = TODO()
}
