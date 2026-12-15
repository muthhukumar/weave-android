plugins {
    id("weave.android.library")
    id("weave.publish")
    alias(libs.plugins.roborazzi)
}

// Tier 4: published screen templates (slot-based screens an app fills with data) and their recipes.
// Apps opt in by depending on weave-templates; no Weave module depends on it.
android { namespace = "com.muthukumar.weave.templates" }

dependencies {
    api(project(":foundation"))
    api(project(":components"))
    api(project(":components-extended"))
    api(project(":components-data"))
    implementation(libs.androidx.activity.compose)
    lintChecks(project(":lint"))
    testImplementation(project(":testing"))
    testImplementation(project(":themes:northstar"))
    testImplementation(project(":themes:tide"))
    testImplementation(project(":themes:quill"))
    // weave:test-themes (newTheme adds themes above this line)
    testImplementation(libs.junit)
}
