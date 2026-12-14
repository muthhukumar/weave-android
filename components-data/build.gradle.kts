plugins {
    id("weave.android.library")
    id("weave.publish")
    alias(libs.plugins.roborazzi)
}

// Tier 3: opt-in content and data viz (charts, calendar, markdown, code). Apps opt in by depending on weave-components-data.
android { namespace = "com.muthukumar.weave.components.data" }

// Rich content (code, Markdown, charts) also uses Tier 2's controls; the dependency is one-way (A8).
dependencies {
    api(project(":components"))
    api(project(":components-extended"))
    lintChecks(project(":lint"))
    testImplementation(project(":testing"))
    testImplementation(project(":themes:northstar"))
    testImplementation(project(":themes:tide"))
    testImplementation(project(":themes:quill"))
    // weave:test-themes (newTheme adds themes above this line)
    testImplementation(libs.junit)
}
