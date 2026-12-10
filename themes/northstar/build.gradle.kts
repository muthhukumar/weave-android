plugins {
    id("weave.theme")
    id("weave.publish")
}

android { namespace = "com.muthukumar.weave.theme.northstar" }

dependencies {
    api(project(":foundation"))
}
