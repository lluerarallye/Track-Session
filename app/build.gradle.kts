
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "es.tracksession.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "es.tracksession.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 2
        versionName = "0.2.0"
    }
}

dependencies {
    implementation("com.github.QuickLyric:fpcalc-android:1.0.1")
}
