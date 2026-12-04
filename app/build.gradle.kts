plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "com.faltenreich.camaps"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.faltenreich.camaps"
        minSdk = 26
        targetSdk = 36
        versionCode = 11
        versionName = "2.6.0"
    }

    // Fixed signing key for CI builds, so that a new APK can be installed as update over an older one.
    // Without it, every CI run signs with a fresh random debug key and Android rejects the update.
    val ciKeystorePath: String? = System.getenv("SIGNING_KEYSTORE_PATH")
    signingConfigs {
        if (ciKeystorePath != null) {
            create("ci") {
                storeFile = file(ciKeystorePath)
                storePassword = System.getenv("SIGNING_KEYSTORE_PASSWORD") ?: "camaps-adapter"
                keyAlias = System.getenv("SIGNING_KEY_ALIAS") ?: "camaps-adapter"
                keyPassword = System.getenv("SIGNING_KEYSTORE_PASSWORD") ?: "camaps-adapter"
            }
        }
    }

    buildTypes {
        debug {
            signingConfigs.findByName("ci")?.let { signingConfig = it }
        }
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    buildFeatures {
        buildConfig = true
        compose = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_11)
        optIn.addAll(
            "androidx.compose.material3.ExperimentalMaterial3Api",
            "kotlinx.coroutines.FlowPreview",
        )
    }
}

dependencies {
    testImplementation(libs.junit)

    implementation(kotlin("reflect"))

    implementation(libs.activity.compose)
    implementation(libs.datastore)
    implementation(libs.datastore.preferences)

    implementation(platform(libs.compose))
    debugImplementation(libs.compose.tooling)
    implementation(libs.material3)
    implementation(libs.material.icons)

    implementation(libs.ktor.auth)
    implementation(libs.ktor.contentnegotiation)
    implementation(libs.ktor.core)
    implementation(libs.ktor.json)
    implementation(libs.ktor.okhttp)
    implementation(libs.lifecycle)
}