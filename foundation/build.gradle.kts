plugins {
    id("weave.android.library")
    id("weave.publish")
}

android { namespace = "com.muthukumar.weave.foundation" }

// Weave's neutral preview theme (tokens/template.tokens.json, system fonts), for WeavePreview { }:
// component previews and tests render without depending on any app's theme.
WeaveThemePlugin.generateTokens(project, tokens = "template", packageName = "com.muthukumar.weave.preview")

dependencies {
    api(platform(libs.androidx.compose.bom))
    api(libs.androidx.compose.ui)
    api(libs.androidx.compose.foundation)
    api(libs.androidx.compose.animation)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.core.ktx) // the status-bar icons of an overlay window
    api(libs.androidx.compose.ui.tooling.preview)
    testImplementation(libs.junit)
    // Layer 0 behaviour tests (press, borders, selection, groups) run on Robolectric.
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.compose.ui.test.manifest)
}
