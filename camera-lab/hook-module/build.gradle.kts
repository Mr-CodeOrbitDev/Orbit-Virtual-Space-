plugins { id("com.android.application") }

android {
    namespace = "com.orbit.cameralab.hook"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.orbit.cameralab.hook"
        minSdk = 23
        targetSdk = 28
        versionCode = 1
        versionName = "0.1.0"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    compileOnly("de.robv.android.xposed:api:82")
}
