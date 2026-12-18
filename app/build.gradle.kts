plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

android {
    namespace = "org.sanatan.reader"
    compileSdk = 36

    defaultConfig {
        applicationId = "org.sanatan.reader"
        minSdk = 26
        targetSdk = 36
        versionCode = 2
        versionName = "0.2.0"
    }

    signingConfigs {
        // Shareable builds are signed with a key kept outside the repo.
        // Set SANATAN_KEYSTORE, SANATAN_KEYSTORE_PASSWORD, SANATAN_KEY_ALIAS, SANATAN_KEY_PASSWORD.
        val ks = System.getenv("SANATAN_KEYSTORE")
        if (ks != null) {
            create("release") {
                storeFile = file(ks)
                storePassword = System.getenv("SANATAN_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("SANATAN_KEY_ALIAS")
                keyPassword = System.getenv("SANATAN_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures { compose = true }

    // Scripture texts live once, in the repo's top-level data/ folder, and are copied into the app's assets.
    sourceSets["main"].assets.srcDir(layout.buildDirectory.dir("generated/textsAssets"))
}

val copyTexts by tasks.registering(Copy::class) {
    from(rootProject.layout.projectDirectory.dir("data")) { include("*.json") }
    into(layout.buildDirectory.dir("generated/textsAssets/texts"))
}
tasks.named("preBuild") { dependsOn(copyTexts) }

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

dependencies {
    val bom = platform("androidx.compose:compose-bom:2025.10.01")
    implementation(bom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.activity:activity-compose:1.11.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.9.4")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.4")
    implementation("androidx.navigation:navigation-compose:2.9.5")
    implementation("androidx.datastore:datastore-preferences:1.1.7")
    implementation("androidx.core:core-ktx:1.17.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.9.0")
    debugImplementation("androidx.compose.ui:ui-tooling")
    testImplementation("junit:junit:4.13.2")
}
