plugins {
    id("weave.android.library")
    id("weave.publish")
    alias(libs.plugins.roborazzi)
}

android { namespace = "com.muthukumar.weave.testing" }

dependencies {
    api(project(":foundation"))
    api(libs.androidx.compose.ui.test.junit4)
    api(libs.robolectric)
    api(libs.roborazzi)
    api(libs.roborazzi.compose)
    api(libs.roborazzi.junit.rule)
    debugImplementation(libs.androidx.compose.ui.test.manifest)

    testImplementation(project(":themes:northstar"))
    testImplementation(project(":themes:tide"))
    testImplementation(project(":themes:parcel"))
    testImplementation(project(":themes:quill"))
    testImplementation(libs.junit)
    testImplementation(libs.androidx.compose.ui.test.manifest)
}
