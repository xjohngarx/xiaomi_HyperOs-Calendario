plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.hypercal.widget"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.hypercal.widget"
        minSdk = 31
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }

    // Firma fija para que cada APK nuevo se instale encima del anterior.
    signingConfigs {
        create("fixed") {
            storeFile = file("widget-signing.jks")
            storePassword = "calendario-widget"
            keyAlias = "widget"
            keyPassword = "calendario-widget"
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("fixed")
        }
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    lint {
        abortOnError = false
        checkReleaseBuilds = false
    }
}
