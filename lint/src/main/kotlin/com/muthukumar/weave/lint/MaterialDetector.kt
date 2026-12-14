package com.muthukumar.weave.lint

import com.android.tools.lint.client.api.UElementHandler
import com.android.tools.lint.detector.api.Detector
import com.android.tools.lint.detector.api.JavaContext
import com.android.tools.lint.detector.api.SourceCodeScanner
import com.intellij.psi.PsiElement
import org.jetbrains.uast.UCallExpression
import org.jetbrains.uast.UElement
import org.jetbrains.uast.UReferenceExpression

/**
 * Material components (and the foundation text primitives) that Weave replaces, and reads of
 * `MaterialTheme.colorScheme/typography/shapes`.
 */
class MaterialDetector : Detector(), SourceCodeScanner {
    override fun getApplicableUastTypes(): List<Class<out UElement>> = listOf(UCallExpression::class.java)

    override fun createUastHandler(context: JavaContext): UElementHandler = object : UElementHandler() {
        override fun visitCallExpression(node: UCallExpression) {
            if (isWeaveLibrary(context)) return
            val method = node.resolve() ?: return
            val name = if (method.isConstructor) method.containingClass?.name ?: return else method.sourceName
            val pkg = packageOf(method)
            val fqn = "$pkg.$name"
            when {
                fqn in FOUNDATION -> report(context, node, name, FOUNDATION.getValue(fqn))
                MATERIAL.any { pkg.inPackage(it) } && !pkg.inPackage("androidx.compose.material.icons") &&
                    name.firstOrNull()?.isUpperCase() == true -> report(context, node, name, REPLACEMENTS[name])
            }
        }
    }

    override fun getApplicableReferenceNames(): List<String> = THEME_READS.keys.toList()

    override fun visitReference(context: JavaContext, reference: UReferenceExpression, referenced: PsiElement) {
        if (isWeaveLibrary(context)) return
        if (MATERIAL.none { packageOf(referenced).inPackage(it) }) return
        if (ownerClassName(referenced)?.substringAfterLast('.') != "MaterialTheme") return
        val name = reference.resolvedName?.removePrefix("get")?.replaceFirstChar { it.lowercase() } ?: return
        val weave = THEME_READS[name] ?: return
        context.report(
            THEME_ISSUE, reference, context.getLocation(reference),
            "`MaterialTheme.$name` is Material's theme, not the app's. Use `$weave` instead.",
        )
    }

    private fun report(context: JavaContext, node: UCallExpression, name: String, replacement: String?) {
        val fix = when {
            name == "MaterialTheme" -> "Apps apply their own theme instead, e.g. `NorthstarTheme { … }`."
            replacement != null -> "Use $replacement instead."
            else -> "Use the Weave component for this job (see docs/components.md). If Weave has none, " +
                "add it to Weave (`./gradlew newComponent`) or build it app-local from `Weave.*` tokens."
        }
        context.report(COMPONENT_ISSUE, node, context.getLocation(node), "`$name` is a Material/foundation component that Weave replaces. $fix")
    }

    companion object {
        private val MATERIAL = listOf("androidx.compose.material3", "androidx.compose.material")

        private val FOUNDATION = mapOf(
            "androidx.compose.foundation.text.BasicText" to "`WeaveText`",
            "androidx.compose.foundation.text.BasicTextField" to "`WeaveTextField` or `WeaveBasicField`",
            "androidx.compose.foundation.text.BasicSecureTextField" to "`WeavePasswordField`",
            // Window dialogs and popups appear instantly; Weave's overlays animate in and out.
            "androidx.compose.ui.window.Dialog" to "`WeaveOverlayWindow`, `WeaveDialog` or `WeaveSheet` (they animate in and out)",
            "androidx.compose.ui.window.Popup" to "`WeavePopup` (it animates in and out)",
        )

        private val THEME_READS = mapOf(
            "colorScheme" to "`Weave.colors.<role>`",
            "colors" to "`Weave.colors.<role>`",
            "typography" to "`Weave.type.<role>`",
            "shapes" to "`Weave.shapes.<role>`",
            "motionScheme" to "`Weave.motion.<spec>()`",
        )

        private fun all(replacement: String, vararg names: String) = names.associateWith { "`$replacement`" }

        /** Material name → Weave replacement. Names not listed get the generic message. */
        private val REPLACEMENTS: Map<String, String> =
            all("WeaveText", "Text") +
                all("WeaveButton", "Button", "ElevatedButton", "FilledTonalButton", "OutlinedButton", "TextButton") +
                all("WeaveIconButton", "IconButton", "FilledIconButton", "FilledTonalIconButton", "OutlinedIconButton") +
                all("WeaveIconToggleButton", "IconToggleButton", "FilledIconToggleButton", "FilledTonalIconToggleButton", "OutlinedIconToggleButton") +
                all("WeaveToggleButton", "ToggleButton") +
                all("WeaveFab", "FloatingActionButton", "SmallFloatingActionButton", "LargeFloatingActionButton", "ExtendedFloatingActionButton") +
                all("WeaveIcon", "Icon") +
                all("WeaveDivider", "Divider", "HorizontalDivider", "VerticalDivider") +
                all("WeaveTextField", "TextField", "OutlinedTextField") +
                all("WeavePasswordField", "SecureTextField", "OutlinedSecureTextField") +
                all("WeaveSwitch", "Switch") +
                all("WeaveCheckbox", "Checkbox", "TriStateCheckbox") +
                all("WeaveChip", "AssistChip", "FilterChip", "InputChip", "SuggestionChip", "ElevatedAssistChip", "ElevatedFilterChip", "ElevatedSuggestionChip") +
                all("WeaveSegmented", "SegmentedButton", "SingleChoiceSegmentedButtonRow", "MultiChoiceSegmentedButtonRow") +
                all("WeaveListRow", "ListItem") +
                all("WeaveCard", "Card", "ElevatedCard", "OutlinedCard", "Surface") +
                all("WeaveBadge", "Badge", "BadgedBox") +
                all("WeaveSheet", "ModalBottomSheet", "BottomSheetScaffold") +
                all("WeaveDialog", "AlertDialog", "BasicAlertDialog") +
                all("WeaveSnackbar", "Snackbar", "SnackbarHost") +
                all("WeaveProgressRing", "CircularProgressIndicator") +
                all("WeaveProgressBar", "LinearProgressIndicator") +
                all("WeaveTopBar", "TopAppBar", "CenterAlignedTopAppBar", "MediumTopAppBar", "LargeTopAppBar") +
                all("WeaveNavBar", "NavigationBar", "NavigationBarItem") +
                all("WeaveTabs", "TabRow", "Tab", "PrimaryTabRow", "SecondaryTabRow", "ScrollableTabRow") +
                all("WeaveDrawer", "ModalNavigationDrawer", "DismissibleNavigationDrawer", "ModalDrawerSheet") +
                all("WeaveMenu", "DropdownMenu") +
                all("WeaveMenuItem", "DropdownMenuItem") +
                all("WeaveSlider", "Slider", "RangeSlider") +
                all("WeaveDatePicker", "DatePicker", "DatePickerDialog") +
                all("WeaveTimePicker", "TimePicker", "TimeInput") +
                all("WeaveTooltip", "TooltipBox", "PlainTooltip", "RichTooltip") +
                all("WeavePullToRefresh", "PullToRefreshBox") +
                all("WeaveScaffold", "Scaffold") +
                all("WeaveSwipeActions", "SwipeToDismissBox")

        @JvmField
        val COMPONENT_ISSUE = weaveIssue(
            id = "WeaveMaterialComponent",
            brief = "Material component used instead of its Weave replacement",
            explanation = "Weave components carry the app's theme, motion, haptics and accessibility rules. " +
                "Material 3 is plumbing inside Weave only; apps never call Material components or `MaterialTheme` directly.",
            detector = MaterialDetector::class.java,
        )

        @JvmField
        val THEME_ISSUE = weaveIssue(
            id = "WeaveMaterialThemeRead",
            brief = "MaterialTheme read instead of Weave tokens",
            explanation = "`MaterialTheme.colorScheme/typography/shapes` only mirror part of the Weave theme. " +
                "Read `Weave.colors`, `Weave.type` and `Weave.shapes` instead.",
            detector = MaterialDetector::class.java,
        )
    }
}
