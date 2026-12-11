package com.muthukumar.weave.lint

import com.android.tools.lint.client.api.IssueRegistry
import com.android.tools.lint.client.api.Vendor
import com.android.tools.lint.detector.api.CURRENT_API
import com.android.tools.lint.detector.api.Issue

/** All Weave lint checks. Shipped inside weave-components, so every app using Weave runs them. */
class WeaveIssueRegistry : IssueRegistry() {
    override val issues: List<Issue> = ISSUES
    override val api: Int = CURRENT_API
    override val minApi: Int = 14
    override val vendor: Vendor = Vendor(vendorName = "Weave", identifier = "com.muthukumar.weave")

    companion object {
        val ISSUES: List<Issue> = listOf(
            RawColorDetector.ISSUE,
            MaterialDetector.COMPONENT_ISSUE,
            MaterialDetector.THEME_ISSUE,
            TypeAndSpaceDetector.TYPE_ISSUE,
            TypeAndSpaceDetector.SPACE_ISSUE,
            MotionDetector.RAW_ISSUE,
            MotionDetector.DEFAULT_ISSUE,
            AppearanceDetector.INSTANT_ISSUE,
            AppearanceDetector.LIST_ISSUE,
            AppearanceDetector.CHANGE_ISSUE,
            SuppressDetector.ISSUE,
        )

        /** Every Weave issue id; `weaveAppCheck` and the suppression check look for these. */
        val IDS: List<String> by lazy { ISSUES.map { it.id } }
    }
}
