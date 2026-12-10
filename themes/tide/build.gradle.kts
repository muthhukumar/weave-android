plugins {
    id("weave.android.library")
    id("weave.publish")
}

android { namespace = "com.muthukumar.weave.theme.tide" }

dependencies {
    api(project(":foundation"))
}
