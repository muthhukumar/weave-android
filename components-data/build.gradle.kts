plugins {
    id("weave.android.library")
    id("weave.publish")
    alias(libs.plugins.roborazzi)
}

// Tier 3: opt-in content and data viz (charts, calendar, markdown, code). Apps opt in by depending on weave-components-data.
android { namespace = "com.muthukumar.weave.components.data" }

// Shares Core's press/ground/selection building blocks until they move to foundation's Layer 0 (PLAN Phase C).
kotlin { compilerOptions { optIn.add("com.muthukumar.weave.components.WeaveInternalApi") } }

dependencies {
    api(project(":components"))
    lintChecks(project(":lint"))
    testImplementation(project(":testing"))
    testImplementation(project(":themes:northstar"))
    testImplementation(project(":themes:tide"))
    testImplementation(project(":themes:quill"))
    // weave:test-themes (newTheme adds themes above this line)
    testImplementation(libs.junit)
}
