plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
    alias(libs.plugins.ktlint)
    alias(libs.plugins.detekt)
}

// The app shares the backend's settings file. Only the values below are read; none is a secret.
val dotEnv = providers.fileContents(rootProject.layout.projectDirectory.file(".env")).asText.getOrElse("")

fun envValue(name: String): String? = dotEnv.lineSequence()
    .firstOrNull { it.startsWith("$name=") }
    ?.substringAfter("=")
    ?.trim()
    ?.ifEmpty { null }

// 10.0.2.2 is this PC as seen from the emulator. For a real phone, set APP_API_URL in .env.
val apiBaseUrl = envValue("APP_API_URL") ?: "http://10.0.2.2:${envValue("API_PORT") ?: "8080"}/api/v1/"

android {
    namespace = "com.driveview.ar"
    compileSdk { version = release(37) }

    defaultConfig {
        applicationId = "com.driveview.ar"
        minSdk = 24
        targetSdk = 37
        versionCode = 1
        versionName = "0.1"
        buildConfigField("String", "API_BASE_URL", "\"$apiBaseUrl\"")
        buildConfigField("String", "GOOGLE_WEB_CLIENT_ID", "\"${envValue("GOOGLE_CLIENT_ID").orEmpty()}\"")
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    // Robolectric needs the resources to draw screens in unit tests.
    testOptions.unitTests.isIncludeAndroidResources = true
}

detekt {
    buildUponDefaultConfig = true
    config.setFrom(rootProject.file("config/detekt.yml"))
}

dependencies {
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.material3)
    implementation(libs.activity.compose)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.lifecycle.viewmodel.navigation3)
    implementation(libs.navigation3.runtime)
    implementation(libs.navigation3.ui)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.retrofit)
    implementation(libs.retrofit.serialization)
    implementation(libs.okhttp)
    implementation(libs.datastore.preferences)
    implementation(libs.room.runtime)
    ksp(libs.room.compiler)
    implementation(libs.sqlite.framework)
    implementation(libs.coil.compose)
    implementation(libs.coil.okhttp)
    implementation(libs.credentials)
    implementation(libs.credentials.play)
    implementation(libs.googleid)
    implementation(libs.hilt.android)
    implementation(libs.hilt.lifecycle.viewmodel.compose)
    ksp(libs.hilt.compiler)

    debugImplementation(libs.compose.ui.test.manifest)
    testImplementation(libs.compose.ui.test.junit4)
    testImplementation(libs.robolectric)
    testImplementation(libs.junit)
    testImplementation(libs.coroutines.test)
    testImplementation(libs.okhttp.mockwebserver)
}
