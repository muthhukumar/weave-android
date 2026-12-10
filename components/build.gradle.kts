plugins {
    id("weave.android.library")
    id("weave.publish")
}

android { namespace = "com.muthukumar.weave.components" }

dependencies {
    api(project(":foundation"))
    implementation(libs.androidx.compose.material3)
    lintPublish(project(":lint")) { isTransitive = false }
    testImplementation(libs.junit)
}
