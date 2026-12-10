plugins {
    id("weave.android.library")
    id("weave.publish")
}

android { namespace = "com.muthukumar.weave.theme.northstar" }

dependencies {
    api(project(":foundation"))
}
