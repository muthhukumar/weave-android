plugins {
    id("weave.android.library")
    id("weave.publish")
}

android { namespace = "com.muthukumar.weave.components" }

dependencies {
    api(project(":foundation"))
    implementation(libs.androidx.compose.material3)
    // Ship the Weave rules to apps, and hold Weave's own components to them (raw motion, colour, type…).
    lintPublish(project(":lint")) { isTransitive = false }
    lintChecks(project(":lint"))
    testImplementation(libs.junit)
}
