package com.muthukumar.weave.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** What the review of [weaveEstimateStrength] looked for. */
class WeavePasswordStrengthReviewTest {
    /** Four signs of four kinds are guessed in no time: variety never makes up for length. */
    @Test
    fun aShortPasswordIsNeverGood() {
        for (text in listOf("Ab1!", "xK9#", "aB3%", "Q7&z2")) assertEquals(text, WeaveStrength.Weak, weaveEstimateStrength(text))
        for (text in listOf("aB3%e6", "xK9#mQ2")) assertTrue(text, weaveEstimateStrength(text) <= WeaveStrength.Fair)
        assertEquals(WeaveStrength.Strong, weaveEstimateStrength("xK9#mQ2&vT5p"))
    }

    /** Typing a good password or phrase a second time adds nothing, and takes nothing away on the way. */
    @Test
    fun typingItTwiceNeverLowersTheLevel() {
        for (block in listOf("xK9#mQ2&vT5p", "plumtorchvine", "one two six ten ", "Saffron9", "கடவுச்சொல்")) {
            val twice = block + block + block
            var last = WeaveStrength.None
            for (end in 1..twice.length) {
                val now = weaveEstimateStrength(twice.substring(0, end))
                assertTrue("\"${twice.substring(0, end)}\" fell from $last to $now", now >= last)
                last = now
            }
        }
    }

    @Test
    fun shortPatternsStayWeakHoweverOften() {
        for (text in listOf("Ab1!Ab1!Ab1!", "abcabcabcabc", "aaa aaa aaa aaa", "monkeymonkeymonkey")) {
            assertEquals(text, WeaveStrength.Weak, weaveEstimateStrength(text))
        }
    }
}
