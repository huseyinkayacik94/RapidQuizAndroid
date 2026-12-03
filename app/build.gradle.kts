import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

// Production API. The web site (rapidquiz.vercel.app) is NOT the API.
val productionApiBaseUrl = "https://rapidquiz-api-liard.vercel.app/api/v1"

// Debug builds may point at a local backend by adding to local.properties (never committed):
//   rapidquiz.debugApiBaseUrl=http://10.0.2.2:8000/api/v1
val localProperties = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) file.inputStream().use { load(it) }
}
val debugApiBaseUrl = localProperties.getProperty("rapidquiz.debugApiBaseUrl") ?: productionApiBaseUrl

// Release signing (upload key). The keystore and passwords are NEVER in the repo: put them in
// ~/.gradle/gradle.properties or environment variables (README.md "Yayın"):
//   RAPIDQUIZ_UPLOAD_STORE_FILE, RAPIDQUIZ_UPLOAD_STORE_PASSWORD, RAPIDQUIZ_UPLOAD_KEY_ALIAS, RAPIDQUIZ_UPLOAD_KEY_PASSWORD
fun secret(name: String): String? =
    providers.gradleProperty(name).orNull ?: providers.environmentVariable(name).orNull
val uploadStoreFile = secret("RAPIDQUIZ_UPLOAD_STORE_FILE")
val hasUploadKey = uploadStoreFile != null

android {
    namespace = "com.huseyink.rapidquiz"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.huseyink.rapidquiz"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    signingConfigs {
        if (hasUploadKey) {
            create("upload") {
                storeFile = file(uploadStoreFile!!)
                storePassword = secret("RAPIDQUIZ_UPLOAD_STORE_PASSWORD")
                keyAlias = secret("RAPIDQUIZ_UPLOAD_KEY_ALIAS")
                keyPassword = secret("RAPIDQUIZ_UPLOAD_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        debug {
            buildConfigField("String", "API_BASE_URL", "\"$debugApiBaseUrl\"")
        }
        release {
            buildConfigField("String", "API_BASE_URL", "\"$productionApiBaseUrl\"")
            // Full R8 (code shrinking + obfuscation + optimization) and resource shrinking for the whole app.
            optimization {
                enable = true
                keepRules {
                    files.add(file("proguard-rules.pro"))
                }
            }
            // Without the upload key (e.g. on a fresh machine) the release build is signed with the debug key,
            // only so it can be installed and tested locally. Play Console rejects such a bundle.
            signingConfig = if (hasUploadKey) {
                signingConfigs.getByName("upload")
            } else {
                logger.warn("RapidQuiz: upload key not configured, release build signed with the DEBUG key (local testing only).")
                signingConfigs.getByName("debug")
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.kotlinx.serialization)
    implementation(libs.okhttp)
    debugImplementation(libs.okhttp.logging.interceptor)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.okhttp.mockwebserver)

    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)
}
