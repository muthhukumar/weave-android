package com.muthukumar.weave.lint

import com.android.tools.lint.detector.api.Category
import com.android.tools.lint.detector.api.Detector
import com.android.tools.lint.detector.api.Implementation
import com.android.tools.lint.detector.api.Issue
import com.android.tools.lint.detector.api.Scope
import com.android.tools.lint.detector.api.Severity
import com.intellij.psi.PsiClassOwner
import com.intellij.psi.PsiElement
import com.intellij.psi.PsiMember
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
internal val com.intellij.psi.PsiMethod.sourceName: String get() = name.substringBefore('-')

internal fun String.inPackage(pkg: String): Boolean = this == pkg || startsWith("$pkg.")

/**
 * True inside Weave's own libraries (foundation, components, themes), where Material and the foundation
 * text primitives are the plumbing Weave components are built from. The catalog app is not exempt, and
 * `weaveAppCheck` fails if an app declares a Weave package to get this exemption.
 */
internal fun isWeaveLibrary(context: com.android.tools.lint.detector.api.JavaContext): Boolean {
    val pkg = context.uastFile?.packageName ?: return false
    return pkg.inPackage("com.muthukumar.weave") && !pkg.inPackage("com.muthukumar.weave.catalog")
}

internal const val ANIMATION_CORE = "androidx.compose.animation.core"
internal const val ANIMATION = "androidx.compose.animation"
