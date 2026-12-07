plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
android {
    val actionBuildNumber = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull() ?: 6
    namespace = "com.example.chatgptweb"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.example.chatgptweb"
        minSdk = 23
        targetSdk = 35
        versionCode = actionBuildNumber.coerceAtLeast(6)
        versionName = "1.4.$actionBuildNumber"
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}
