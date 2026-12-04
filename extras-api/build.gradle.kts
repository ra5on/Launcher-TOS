plugins { alias(libs.plugins.android.library) }

android {
    namespace = "de.umstieg.launcher.extras.api"
    compileSdk = 37
    defaultConfig { minSdk = 26 }
    buildFeatures { aidl = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
