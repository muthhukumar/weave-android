package com.muthukumar.weave.lint

import com.android.tools.lint.client.api.IssueRegistry
import com.android.tools.lint.client.api.Vendor
import com.android.tools.lint.detector.api.CURRENT_API
import com.android.tools.lint.detector.api.Issue

/** All Weave lint checks. Shipped inside weave-components, so every app using Weave runs them. */
class WeaveIssueRegistry : IssueRegistry() {
    override val issues: List<Issue> = emptyList()
    override val api: Int = CURRENT_API
    override val minApi: Int = 14
    override val vendor: Vendor = Vendor(vendorName = "Weave", identifier = "com.muthukumar.weave")
}
