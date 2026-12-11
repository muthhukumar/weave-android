plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    id("com.muthukumar.weave.app")
}

android {
    namespace = "com.muthukumar.weave.catalog"
    compileSdk { version = release(37) { minorApiLevel = 1 } }
    defaultConfig {
        applicationId = "com.muthukumar.weave.catalog"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "0.1.0"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true }
}

dependencies {
    implementation(project(":components"))
    implementation(project(":themes:northstar"))
    implementation(project(":themes:tide"))
    implementation(project(":themes:parcel"))
    implementation(project(":themes:quill"))
    // weave:catalog-themes (newTheme adds themes above this line)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.core.ktx)
}
