plugins {
    id("weave.android.library")
    id("weave.publish")
    alias(libs.plugins.roborazzi)
}

android { namespace = "com.muthukumar.weave.components" }

dependencies {
    api(project(":foundation"))
    implementation(libs.androidx.compose.material3)
    // Ship the Weave rules to apps, and hold Weave's own components to them (raw motion, colour, type…).
    lintPublish(project(":lint")) { isTransitive = false }
    lintChecks(project(":lint"))
    testImplementation(project(":testing"))
    testImplementation(project(":themes:northstar"))
    testImplementation(project(":themes:tide"))
    testImplementation(project(":themes:parcel"))
    testImplementation(project(":themes:quill"))
    // weave:test-themes (newTheme adds themes above this line)
    testImplementation(libs.junit)
}

// Until Phase 3 adds the first component, the test sources hold only shared helpers (TestThemes).
// Remove this once a component test exists.
tasks.withType<Test>().configureEach { failOnNoDiscoveredTests = false }
