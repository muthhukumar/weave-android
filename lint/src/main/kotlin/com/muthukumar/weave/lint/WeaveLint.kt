package com.muthukumar.weave.lint

import com.android.tools.lint.detector.api.Category
import com.android.tools.lint.detector.api.Detector
import com.android.tools.lint.detector.api.Implementation
import com.android.tools.lint.detector.api.Issue
import com.android.tools.lint.detector.api.JavaContext
import com.android.tools.lint.detector.api.Scope
import com.android.tools.lint.detector.api.Severity
import com.intellij.psi.PsiClassOwner
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiMember
import com.intellij.psi.PsiMethod
import org.jetbrains.kotlin.psi.KtCallElement
import org.jetbrains.kotlin.psi.KtLambdaArgument
import org.jetbrains.uast.UCallExpression
import org.jetbrains.uast.getContainingUClass
import org.jetbrains.uast.toUElement

/**
 * Creates a Weave issue. Every Weave issue is non-suppressible: an empty suppress-annotation list means
 * neither `@Suppress`/`@SuppressLint` nor `//noinspection` switches it off. Fix the code instead.
 */
internal fun weaveIssue(
    id: String,
    brief: String,
    explanation: String,
    detector: Class<out Detector>,
    severity: Severity = Severity.ERROR,
): Issue = Issue.create(
    id = id,
    briefDescription = brief,
    explanation = "$explanation\n\nWeave rules cannot be suppressed or baselined; change the code as the message says.",
    implementation = Implementation(detector, Scope.JAVA_FILE_SCOPE),
    category = Category.CORRECTNESS,
    priority = 8,
    severity = severity,
    suppressAnnotations = emptyList(),
)

/** Package of a resolved declaration, from its file (works for source and compiled code). */
internal fun packageOf(e: PsiElement?): String {
    if (e == null) return ""
    (e.containingFile as? PsiClassOwner)?.packageName?.takeIf { it.isNotEmpty() }?.let { return it }
    val cls = (e as? PsiMember)?.containingClass?.qualifiedName ?: return ""
    return cls.substringBeforeLast('.', "")
}

/** Qualified name of the class declaring a resolved member (source or compiled). */
internal fun ownerClassName(e: PsiElement): String? =
    (e as? PsiMember)?.containingClass?.qualifiedName
        ?: e.toUElement()?.getContainingUClass()?.qualifiedName

/** Kotlin source name of a method: compiled value-class signatures are mangled (`Text-Nvy7gAk`). */
internal val PsiMethod.sourceName: String get() = name.substringBefore('-')

/**
 * Names of the parameters a call passes. Lint's argument mapping is wrong for compiled composable
 * extension functions (e.g. `ColumnScope.AnimatedVisibility` shifts every argument by one), so for Kotlin
 * the names come from the source: named arguments by name, positional ones by position, trailing lambdas
 * to the last parameter. Compose's synthetic `$composer`/`$changed` parameters are ignored.
 */
internal fun passedParameters(
    context: JavaContext,
    call: UCallExpression,
    method: PsiMethod,
): Set<String> {
    val kt = call.sourcePsi as? KtCallElement
        ?: return context.evaluator.computeArgumentMapping(call, method).values.map { it.name }.toSet()
    val params = method.parameterList.parameters.map { it.name }.filter { !it.startsWith("$") }
    val passed = mutableSetOf<String>()
    kt.valueArguments.forEachIndexed { i, arg ->
        val named = arg.getArgumentName()?.asName?.identifier
        when {
            named != null -> passed += named
            arg is KtLambdaArgument -> {}
            i < params.size -> passed += params[i]
        }
    }
    return passed
}

internal fun String.inPackage(pkg: String): Boolean = this == pkg || startsWith("$pkg.")

/**
 * True inside Weave's own libraries (foundation, components, themes), where Material and the foundation
 * text primitives are the plumbing Weave components are built from. The catalog app is not exempt, and
 * `weaveAppCheck` fails if an app declares a Weave package to get this exemption.
 */
internal fun isWeaveLibrary(context: JavaContext): Boolean {
    val pkg = context.uastFile?.packageName ?: return false
    return pkg.inPackage("com.muthukumar.weave") && !pkg.inPackage("com.muthukumar.weave.catalog")
}

internal const val ANIMATION_CORE = "androidx.compose.animation.core"
internal const val ANIMATION = "androidx.compose.animation"
