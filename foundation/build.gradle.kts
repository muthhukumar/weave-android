plugins {
    id("weave.android.library")
    id("weave.publish")
}

android { namespace = "com.muthukumar.weave.foundation" }

dependencies {
    api(platform(libs.androidx.compose.bom))
    api(libs.androidx.compose.ui)
    api(libs.androidx.compose.foundation)
    api(libs.androidx.compose.animation)
    implementation(libs.androidx.compose.material3)
    api(libs.androidx.compose.ui.tooling.preview)
    testImplementation(libs.junit)
}
