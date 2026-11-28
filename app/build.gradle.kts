plugins { id("com.android.application"); id("org.jetbrains.kotlin.android"); id("org.jetbrains.kotlin.plugin.compose") }
android {
 namespace = "ru.amen.telegram"
 compileSdk = 35
 defaultConfig { applicationId = "ru.amen.telegram"; minSdk = 28; targetSdk = 35; versionCode = 12; versionName = "0.12.0"; ndk { abiFilters += "arm64-v8a" } }
 if (providers.gradleProperty("amenTdlib").orNull == "true") {
  ndkVersion = "28.2.13676358"
  check(file("src/main/jniLibs/arm64-v8a/libtdjson.so").isFile) { "TDLib missing: see docs/TDLIB.md and scripts/build-tdlib.sh" }
  externalNativeBuild { cmake { path = file("src/main/cpp/CMakeLists.txt"); version = "3.22.1" } }
 }
 buildFeatures { compose = true }
 compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
 kotlinOptions { jvmTarget = "17" }
}
dependencies {
 implementation(platform("androidx.compose:compose-bom:2024.12.01"))
 implementation("androidx.activity:activity-compose:1.9.3")
 implementation("androidx.compose.ui:ui")
 implementation("androidx.compose.foundation:foundation")
 implementation("androidx.compose.material3:material3")
 implementation("androidx.compose.material:material-icons-extended")
 implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
 implementation("com.google.zxing:core:3.5.3")
 implementation("com.google.mediapipe:tasks-genai:0.10.27")
 testImplementation("junit:junit:4.13.2")
}