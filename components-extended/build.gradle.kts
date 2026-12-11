plugins {
    id("weave.android.library")
    id("weave.publish")
    alias(libs.plugins.roborazzi)
}

// Tier 2: opt-in widgets (pickers, accordion, stepper, composer, gestures). Apps opt in by depending on weave-components-extended.
android { namespace = "com.muthukumar.weave.components.extended" }

// Shares Core's press/ground/selection building blocks until they move to foundation's Layer 0 (PLAN Phase C).
kotlin { compilerOptions { optIn.add("com.muthukumar.weave.components.WeaveInternalApi") } }

dependencies {
    api(project(":components"))
    implementation(libs.androidx.compose.material3) // date/time picker internals
    implementation(libs.androidx.activity.compose) // BackHandler for the drawer
    lintChecks(project(":lint"))
    testImplementation(project(":testing"))
    testImplementation(project(":themes:northstar"))
    testImplementation(project(":themes:tide"))
    testImplementation(project(":themes:quill"))
    // weave:test-themes (newTheme adds themes above this line)
    testImplementation(libs.junit)
}
