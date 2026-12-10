plugins {
    id("weave.theme")
    id("weave.publish")
}

android { namespace = "com.muthukumar.weave.theme.parcel" }

dependencies {
    api(project(":foundation"))
}
