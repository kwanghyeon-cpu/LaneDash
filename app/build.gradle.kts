import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    id("com.google.gms.google-services") version "4.5.0"
}

// Release signing lives outside version control (see keystore.properties.gitignore) — the
// release build only gets signed if a developer's machine actually has this file with a
// real keystore. Anyone without it can still build/run the debug variant fine.
val keystorePropertiesFile = rootProject.file("keystore.properties")
val keystoreProperties = Properties().apply {
    if (keystorePropertiesFile.exists()) {
        keystorePropertiesFile.inputStream().use { load(it) }
    }
}

android {
    namespace = "com.khcompany.lanedash"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.khcompany.lanedash"
        minSdk = 26
        targetSdk = 37
        versionCode = 29
        versionName = "3.3.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (keystorePropertiesFile.exists()) {
            create("release") {
                storeFile = rootProject.file(keystoreProperties.getProperty("storeFile"))
                storePassword = keystoreProperties.getProperty("storePassword")
                keyAlias = keystoreProperties.getProperty("keyAlias")
                keyPassword = keystoreProperties.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            if (keystorePropertiesFile.exists()) {
                signingConfig = signingConfigs.getByName("release")
            }
            // R8 code shrinking/optimization — an unoptimized Compose release build is
            // noticeably slower. Sprites are looked up by name at runtime (getIdentifier),
            // so res/raw/keep.xml pins them against resource shrinking.
            optimization {
                enable = true
                keepRules {
                    files.add(project.file("proguard-rules.pro"))
                }
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(platform("com.google.firebase:firebase-bom:34.19.0"))
    implementation("com.google.firebase:firebase-firestore")
    implementation("com.google.android.gms:play-services-ads:25.5.0")
    // Google's consent message (GDPR) for players in the EEA, UK and Switzerland, required before ads there.
    implementation("com.google.android.ump:user-messaging-platform:4.0.0")
    // Google Play In-App Review: the rating card after a new best (see review/ReviewPrompter.kt).
    implementation("com.google.android.play:review-ktx:2.0.2")
    // play-services-base still pulls in androidx.fragment 1.1.0, which Play flags as outdated.
    implementation("androidx.fragment:fragment:1.9.1")
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    testImplementation(libs.junit)
    // android.jar's org.json is a stub in local unit tests; the real one lets RelatedAppsTest parse.
    testImplementation("org.json:json:20240303")
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
