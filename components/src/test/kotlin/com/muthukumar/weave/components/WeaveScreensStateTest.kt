package com.muthukumar.weave.components

import android.app.Activity
import android.app.Application
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.core.app.ApplicationProvider
import com.muthukumar.weave.theme.northstar.NorthstarTheme
import java.io.Serializable
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** Plain Kotlin routes: not Parcelable, not Serializable (what apps usually write). */
private sealed interface PlainRoute {
    data object Home : PlainRoute
    data class Detail(val id: Int) : PlainRoute
}

/** Routes Android can put in a Bundle. */
private sealed interface SavedRoute : Serializable {
    data object Home : SavedRoute { private fun readResolve(): Any = Home }
    data class Detail(val id: Int) : SavedRoute
}

private val plainSaver = Saver<PlainRoute, String>(
    save = { if (it is PlainRoute.Detail) "detail:${it.id}" else "home" },
    restore = { if (it.startsWith("detail:")) PlainRoute.Detail(it.removePrefix("detail:").toInt()) else PlainRoute.Home },
)

/**
 * The screen stack across activity recreation (rotation), with the real Android saved-state registry: plain
 * routes never crash, Bundle-safe routes and routes with a saver come back.
 */
@RunWith(RobolectricTestRunner::class)
class WeaveScreensStateTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()

    private val app: Application = ApplicationProvider.getApplicationContext()
    private val content = mutableStateOf<(@Composable () -> Unit)?>(null)
    private var latest: WeaveScreensState<*>? = null

    /** Sets [content] on every (re)created activity, as an app's onCreate would. */
    private val callbacks = object : Application.ActivityLifecycleCallbacks {
        override fun onActivityPostCreated(activity: Activity, savedInstanceState: Bundle?) {
            (activity as? ComponentActivity)?.setContent { NorthstarTheme(reduceMotion = true) { content.value?.invoke() } }
        }
        override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
        override fun onActivityStarted(activity: Activity) = Unit
        override fun onActivityResumed(activity: Activity) = Unit
        override fun onActivityPaused(activity: Activity) = Unit
        override fun onActivityStopped(activity: Activity) = Unit
        override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
        override fun onActivityDestroyed(activity: Activity) = Unit
    }

    @After fun tearDown() = app.unregisterActivityLifecycleCallbacks(callbacks)

    private fun <T : Any> run(root: T, saver: Saver<T, out Any>?, open: T): List<Any> {
        content.value = {
            val state = rememberWeaveScreensState(root, saver)
            latest = state
            WeaveScreens(state) { WeaveText(it.toString()) }
        }
        app.registerActivityLifecycleCallbacks(callbacks)
        compose.activityRule.scenario.recreate() // the first recreate attaches content through the callback
        compose.waitForIdle()
        @Suppress("UNCHECKED_CAST")
        (latest as WeaveScreensState<T>).push(open)
        compose.waitForIdle()
        assertEquals(listOf(root, open), latest!!.stack)
        compose.activityRule.scenario.recreate()
        compose.waitForIdle()
        return latest!!.stack
    }

    @Test
    fun plainRoutesDoNotCrashAndResetToTheRoot() {
        assertEquals(listOf(PlainRoute.Home), run<PlainRoute>(PlainRoute.Home, null, PlainRoute.Detail(7)))
    }

    @Test
    fun bundleSafeRoutesSurviveRecreation() {
        assertEquals(listOf(SavedRoute.Home, SavedRoute.Detail(7)), run<SavedRoute>(SavedRoute.Home, null, SavedRoute.Detail(7)))
    }

    @Test
    fun plainRoutesWithASaverSurviveRecreation() {
        assertEquals(listOf(PlainRoute.Home, PlainRoute.Detail(7)), run<PlainRoute>(PlainRoute.Home, plainSaver, PlainRoute.Detail(7)))
    }
}
