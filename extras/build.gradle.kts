plugins {
    alias(libs.plugins.android.application)
}

// Release-Signatur nur über Umgebungsvariablen (Upload-Schlüssel für Play App Signing).
// Ohne sie bleibt der Release-Build (APK/AAB) unsigniert.
val releaseKeystore: String? = System.getenv("LAUNCHERTOS_KEYSTORE")?.takeIf { it.isNotBlank() }
val releasePassword: String? = System.getenv("LAUNCHERTOS_KEYSTORE_PASSWORD")?.takeIf { it.isNotBlank() }

android {
    namespace = "de.umstieg.launcher.extras"
    compileSdk = 37
    defaultConfig {
        applicationId = "de.umstieg.launcher.extras"
        minSdk = 26
        targetSdk = 37
        versionCode = 100
        versionName = "1.0.0"
    }
    signingConfigs {
        if (releaseKeystore != null && releasePassword != null) {
            create("release") {
                storeFile = file(releaseKeystore)
                storePassword = releasePassword
                keyAlias = "launchertos-upload"
                keyPassword = releasePassword
                enableV2Signing = true
                enableV3Signing = true
            }
        }
    }
    buildTypes {
        // Release unsigniert (signiert wird vom Inhaber), mit R8.
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("release")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        buildConfig = true
    }
    testOptions {
        unitTests.all {
            it.maxHeapSize = "1g"
            it.maxParallelForks = 1
        }
    }
    lint {
        abortOnError = true
    }
}

dependencies {
    implementation(project(":extras-api"))
    testImplementation(libs.junit)
}
