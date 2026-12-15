package com.muthukumar.weave.catalog.recipes

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.Clipboard
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.platform.UriHandler
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.longClick
import com.muthukumar.weave.catalog.setWeaveContent
import com.muthukumar.weave.catalog.weaveRenderCheck
import com.muthukumar.weave.testing.assertWeaveA11y
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** The about recipe renders everywhere; its copy target, links, licences and back work. */
@RunWith(RobolectricTestRunner::class)
class WeaveAboutScreenRecipeTest {
    @get:Rule val compose = createComposeRule()

    private class RecordingClipboard : Clipboard {
        var entry: ClipEntry? = null
        var writes = 0
        override suspend fun getClipEntry(): ClipEntry? = entry
        override suspend fun setClipEntry(clipEntry: ClipEntry?) {
            entry = clipEntry
            writes++
        }
    }

    private class FakeUriHandler : UriHandler {
        val opened = mutableListOf<String>()
        var attempts = 0
        var throwOnOpen = false
        override fun openUri(uri: String) {
            attempts++
            if (throwOnOpen) throw IllegalArgumentException("Can't open $uri.")
            opened += uri
        }
    }

    @Test
    fun rendersInEveryTheme() = compose.weaveRenderCheck { WeaveAboutScreenRecipe() }

    @Test
    fun showsNameVersionLinksLicencesAndBackAndCopiesVersion() {
        var backs = 0
        lateinit var clipboard: RecordingClipboard
        compose.setWeaveContent(reduceMotion = true) {
            clipboard = RecordingClipboard()
            CompositionLocalProvider(LocalClipboard provides clipboard) {
                WeaveAboutScreenRecipe(onBack = { backs++ })
            }
        }
        compose.waitForIdle()
        compose.onNodeWithText("Seva").assertExists()
        compose.onNodeWithText("2.4.0 (240)").assertExists()
        compose.onNodeWithText("Made in Chennai, India · © 2026 Seva Labs").assertExists()
        for (link in listOf("Website", "Privacy policy", "Terms of use")) {
            compose.onNode(hasText(link) and hasClickAction()).performScrollTo().assertExists()
        }
        for (licence in listOf("Kotlin", "AndroidX", "Coil", "Kotlinx Coroutines")) {
            compose.onNode(hasText(licence) and hasClickAction()).performScrollTo().assertExists()
        }
        compose.onNode(hasText("Material Icons") and hasClickAction()).assertDoesNotExist()
        compose.onNodeWithText("Material Icons").performScrollTo().assertExists()

        compose.onNode(hasText("2.4.0 (240)") and hasClickAction()).performClick()
        compose.waitForIdle()
        assertEquals(1, clipboard.writes)
        assertEquals("2.4.0 (240)", clipboard.entry?.clipData?.getItemAt(0)?.text?.toString())

        compose.onNode(hasText("2.4.0 (240)") and hasClickAction()).performTouchInput { longClick() }
        compose.waitForIdle()
        assertEquals("a long press copies once too", 2, clipboard.writes)

        compose.onNodeWithContentDescription("Back").performClick()
        compose.waitForIdle()
        assertEquals(1, backs)
        compose.assertWeaveA11y()
    }

    @Test
    fun licenceLinksOpenThroughUriHandlerAndNoBrowserDoesNotCrash() {
        val handler = FakeUriHandler()
        compose.setWeaveContent(reduceMotion = true) {
            CompositionLocalProvider(LocalUriHandler provides handler) {
                WeaveAboutScreenRecipe()
            }
        }
        compose.waitForIdle()
        compose.onNode(hasText("Kotlin") and hasClickAction()).performScrollTo().performClick()
        compose.waitForIdle()
        assertEquals(listOf("https://kotlinlang.org/"), handler.opened)

        handler.throwOnOpen = true
        compose.onNode(hasText("AndroidX") and hasClickAction()).performScrollTo().performClick()
        compose.waitForIdle()
        assertEquals("the tap reached the handler and the failure was swallowed", 2, handler.attempts)
        compose.onNodeWithText("AndroidX").assertExists()
        compose.onNodeWithText("Material Icons").assert(hasClickAction().not())
    }
}
