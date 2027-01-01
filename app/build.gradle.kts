import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.roborazzi)
}

// Path to the signing key. GitHub Actions sets this; the key itself is never in the repo.
val signingKeyFile: String? = System.getenv("SIGNING_KEY_FILE")

android {
    namespace = "dev.personal.expensetracker"
    compileSdk = 36

    defaultConfig {
        // Don't change this: Android would treat the result as a different app.
        applicationId = "dev.personal.expensetracker"
        minSdk = 26
        targetSdk = 36
        versionCode = System.getenv("GITHUB_RUN_NUMBER")?.toInt() ?: 1
        versionName = "0.1"
    }

    signingConfigs {
        if (signingKeyFile != null) {
            create("personal") {
                storeFile = file(signingKeyFile)
                // Not a secret on its own: the key file is what has to stay private.
                storePassword = "expense-tracker"
                keyAlias = "expense-tracker"
                keyPassword = "expense-tracker"
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.findByName("personal")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    testOptions.unitTests.isIncludeAndroidResources = true
}

kotlin {
    compilerOptions.jvmTarget.set(JvmTarget.JVM_17)
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)

    testImplementation(platform(libs.compose.bom))
    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.compose.ui.test.junit4)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
}
