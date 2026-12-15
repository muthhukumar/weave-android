plugins {
    id("weave.android.library")
    id("weave.publish")
    alias(libs.plugins.roborazzi)
}

android { namespace = "com.muthukumar.weave.components" }


dependencies {
    api(project(":foundation"))
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.activity.compose) // BackHandler for the drawer
    // Ship the Weave rules to apps, and hold Weave's own components to them (raw motion, colour, type…).
    lintPublish(project(":lint")) { isTransitive = false }
    lintChecks(project(":lint"))
    testImplementation(project(":testing"))
    testImplementation(project(":themes:northstar"))
    testImplementation(project(":themes:quill"))
    testImplementation(libs.junit)
}
