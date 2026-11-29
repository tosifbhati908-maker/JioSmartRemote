plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.tosif.jiosmartremote"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.tosif.jiosmartremote"
        minSdk = 28
        targetSdk = 35
        versionCode = 1
        versionName = "0.1-hid-test"
    }
}
