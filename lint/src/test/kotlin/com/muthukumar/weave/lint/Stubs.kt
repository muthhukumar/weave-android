package com.muthukumar.weave.lint

import com.android.tools.lint.checks.infrastructure.LintDetectorTest.kotlin
import com.android.tools.lint.checks.infrastructure.TestFile

/** Minimal Compose + Weave API stubs, enough for lint to resolve calls. Bodies are TODO() on purpose. */
object Stubs {
    private val graphics = kotlin(
        """
        package androidx.compose.ui.graphics
        class Color(val value: Long) {
            companion object {
                val Red: Color get() = TODO()
                val Black: Color get() = TODO()
                val White: Color get() = TODO()
                val Transparent: Color get() = TODO()
                val Unspecified: Color get() = TODO()
            }
        }
        fun Color(red: Int, green: Int, blue: Int): Color = TODO()
        class SolidColor(val value: Color)
        """,
    ).indented()

    private val unit = kotlin(
        """
        package androidx.compose.ui.unit
        class Dp(val value: Float)
        class TextUnit(val value: Float)
        val Int.dp: Dp get() = TODO()
        val Double.dp: Dp get() = TODO()
        val Int.sp: TextUnit get() = TODO()
        """,
    ).indented()

    private val ui = kotlin(
        """
        package androidx.compose.ui
        interface Modifier { companion object : Modifier }
        """,
    ).indented()

    private val text = kotlin(
        """
        package androidx.compose.ui.text
        import androidx.compose.ui.unit.TextUnit
        class TextStyle(val fontSize: TextUnit? = null) {
            fun copy(fontSize: TextUnit? = null, lineHeight: TextUnit? = null): TextStyle = TODO()
        }
        """,
    ).indented()

    private val layout = kotlin(
        """
        package androidx.compose.foundation.layout
        import androidx.compose.ui.Modifier
        import androidx.compose.ui.unit.Dp
        fun Modifier.padding(all: Dp): Modifier = TODO()
        fun Modifier.padding(horizontal: Dp? = null, vertical: Dp? = null): Modifier = TODO()
        fun Modifier.height(height: Dp): Modifier = TODO()
        fun Modifier.size(size: Dp): Modifier = TODO()
        fun Modifier.background(color: androidx.compose.ui.graphics.Color): Modifier = TODO()
        fun Modifier.alpha(alpha: Float): Modifier = TODO()
        @androidx.compose.runtime.Composable fun Column(content: () -> Unit) {}
        @androidx.compose.runtime.Composable fun Spacer(modifier: Modifier) {}
        @androidx.compose.runtime.Composable fun Box(modifier: Modifier, content: () -> Unit = {}) {}
        object Arrangement { fun spacedBy(space: Dp): Any = TODO() }
        """,
    ).indented()

    private val basicText = kotlin(
        """
        package androidx.compose.foundation.text
        @androidx.compose.runtime.Composable fun BasicText(text: String) {}
        @androidx.compose.runtime.Composable fun Label(text: String, color: androidx.compose.ui.graphics.Color? = null) {}
        """,
    ).indented()

    private val lazy = kotlin(
        """
        package androidx.compose.foundation.lazy
        import androidx.compose.ui.Modifier
        interface LazyItemScope {
            fun Modifier.animateItem(fadeInSpec: Any? = null, placementSpec: Any? = null, fadeOutSpec: Any? = null): Modifier
        }
        interface LazyListScope {
            fun item(key: Any? = null, content: LazyItemScope.() -> Unit)
            fun items(count: Int, key: ((Int) -> Any)? = null, itemContent: LazyItemScope.(Int) -> Unit)
        }
        @androidx.compose.runtime.Composable fun LazyColumn(content: LazyListScope.() -> Unit) {}
        """,
    ).indented()

    private val runtime = kotlin(
        """
        package androidx.compose.runtime
        annotation class Composable
        @Composable fun LaunchedEffect(key: Any?, block: suspend () -> Unit) {}
        """,
    ).indented()

    private val window = kotlin(
        """
        package androidx.compose.ui.window
        @androidx.compose.runtime.Composable fun Dialog(onDismissRequest: () -> Unit, content: () -> Unit) {}
        """,
    ).indented()

    private val navigation = kotlin(
        """
        package androidx.navigation.compose
        @androidx.compose.runtime.Composable
        fun NavHost(startDestination: String, enterTransition: (() -> Any)? = null, exitTransition: (() -> Any)? = null, builder: () -> Unit) {}
        """,
    ).indented()

    private val navigation3 = kotlin(
        """
        package androidx.navigation3.ui
        @androidx.compose.runtime.Composable
        fun <T : Any> NavDisplay(
            backStack: List<T>,
            onBack: () -> Unit = {},
            transitionSpec: () -> Any = { TODO() },
            popTransitionSpec: () -> Any = { TODO() },
            predictivePopTransitionSpec: (Int) -> Any = { TODO() },
            entryProvider: (T) -> Any,
        ) {}
        """,
    ).indented()

    private val material3 = kotlin(
        """
        package androidx.compose.material3
        import androidx.compose.ui.graphics.Color
        import androidx.compose.ui.unit.TextUnit
        @androidx.compose.runtime.Composable fun Text(text: String, fontSize: TextUnit? = null) {}
        @androidx.compose.runtime.Composable fun Button(onClick: () -> Unit, content: () -> Unit) {}
        @androidx.compose.runtime.Composable fun RadioButton(selected: Boolean) {}
        fun MaterialTheme(content: () -> Unit) {}
        class ColorScheme(val primary: Color)
        class Typography
        object MaterialTheme {
            val colorScheme: ColorScheme get() = TODO()
            val typography: Typography get() = TODO()
        }
        object ButtonDefaults { fun shape(): Any = TODO() }
        """,
    ).indented()

    private val animationCore = kotlin(
        """
        package androidx.compose.animation.core
        interface AnimationSpec<T>
        fun interface Easing { fun transform(f: Float): Float }
        class CubicBezierEasing(val a: Float, val b: Float, val c: Float, val d: Float) : Easing {
            override fun transform(f: Float): Float = f
        }
        val FastOutSlowInEasing: Easing get() = TODO()
        fun <T> tween(durationMillis: Int = 0, delayMillis: Int = 0, easing: Easing? = null): AnimationSpec<T> = TODO()
        fun <T> spring(dampingRatio: Float = 1f, stiffness: Float = 1f): AnimationSpec<T> = TODO()
        fun <T> infiniteRepeatable(animation: AnimationSpec<T>): AnimationSpec<T> = TODO()
        class StartOffset(offsetMillis: Int)
        fun animateFloatAsState(targetValue: Float, animationSpec: AnimationSpec<Float>? = null, label: String = ""): Float = TODO()
        class Animatable(initial: Float) {
            suspend fun animateTo(targetValue: Float, animationSpec: AnimationSpec<Float>? = null) {}
        }
        class Transition<S>
        fun <S> Transition<S>.animateFloat(transitionSpec: (() -> AnimationSpec<Float>)? = null, label: String = "", targetValueByState: (S) -> Float): Float = TODO()
        """,
    ).indented()

    private val animation = kotlin(
        """
        package androidx.compose.animation
        import androidx.compose.animation.core.AnimationSpec
        import androidx.compose.ui.Modifier
        class EnterTransition
        class ExitTransition
        class ContentTransform
        @androidx.compose.runtime.Composable fun AnimatedVisibility(visible: Boolean, enter: EnterTransition? = null, exit: ExitTransition? = null, content: () -> Unit) {}
        @androidx.compose.runtime.Composable fun <S> AnimatedContent(targetState: S, transitionSpec: (() -> ContentTransform)? = null, content: (S) -> Unit) {}
        @androidx.compose.runtime.Composable fun <T> Crossfade(targetState: T, animationSpec: AnimationSpec<Float>? = null, content: (T) -> Unit) {}
        fun animateColorAsState(targetValue: androidx.compose.ui.graphics.Color, animationSpec: AnimationSpec<androidx.compose.ui.graphics.Color>? = null): androidx.compose.ui.graphics.Color = TODO()
        fun Modifier.animateContentSize(animationSpec: AnimationSpec<Any>? = null): Modifier = TODO()
        """,
    ).indented()

    private val weave = kotlin(
        """
        package com.muthukumar.weave
        import androidx.compose.animation.ContentTransform
        import androidx.compose.animation.EnterTransition
        import androidx.compose.animation.ExitTransition
        import androidx.compose.animation.core.AnimationSpec
        import androidx.compose.ui.unit.Dp
        class WeaveMotion {
            fun <T> snappy(): AnimationSpec<T> = TODO()
            fun <T> gentle(): AnimationSpec<T> = TODO()
            fun expandCollapse(): WeaveVisibilityMotion = TODO()
            fun fadeThrough(): ContentTransform = TODO()
        }
        class WeaveVisibilityMotion(val enter: EnterTransition, val exit: ExitTransition)
        class WeaveSpace { val rowGap: Dp get() = TODO() }
        fun androidx.compose.ui.Modifier.animateWeaveItem(scope: androidx.compose.foundation.lazy.LazyItemScope, motion: WeaveMotion): androidx.compose.ui.Modifier = TODO()
        @androidx.compose.runtime.Composable
        fun WeaveIcon(icon: String, modifier: androidx.compose.ui.Modifier = androidx.compose.ui.Modifier, tint: androidx.compose.ui.graphics.Color? = null) {}
        @androidx.compose.runtime.Composable
        fun WeaveSegmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit) {}
        object Weave {
            val motion: WeaveMotion get() = TODO()
            val space: WeaveSpace get() = TODO()
        }
        """,
    ).indented()

    private val lazyGrid = kotlin(
        """
        package androidx.compose.foundation.lazy.grid
        interface LazyGridItemScope
        interface LazyGridScope {
            fun items(count: Int, key: ((Int) -> Any)? = null, itemContent: LazyGridItemScope.(Int) -> Unit)
        }
        @androidx.compose.runtime.Composable fun LazyVerticalGrid(content: LazyGridScope.() -> Unit) {}
        """,
    ).indented()

    val all: Array<TestFile> = arrayOf(runtime, window, navigation, navigation3, graphics, unit, ui, text, layout, basicText, lazy, lazyGrid, material3, animationCore, animation, weave)
}
