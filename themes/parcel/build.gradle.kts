plugins {
    id("weave.android.library")
    id("weave.publish")
}

android { namespace = "com.muthukumar.weave.theme.parcel" }

dependencies {
    api(project(":foundation"))
}
