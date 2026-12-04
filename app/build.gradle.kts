plugins { id("com.android.application"); id("org.jetbrains.kotlin.android"); id("org.jetbrains.kotlin.plugin.compose") }
val licenseUrl = providers.gradleProperty("amenLicenseUrl").orElse("").get()
val licenseKey = rootProject.file("license-offline/public-key.txt").readText().trim()
val configuredLicenseKey = providers.gradleProperty("amenLicensePublicKey").orElse("").get().trim()
require(configuredLicenseKey.isBlank() || configuredLicenseKey == licenseKey) { "License issuer public key differs from pinned key; refusing to invalidate licenses" }
require(licenseKey.isNotBlank()) { "Pinned issuer public key missing" }
val manualSales = providers.gradleProperty("amenRootSales").orElse("false").get().trim().ifBlank { "false" }
require(manualSales in listOf("true","false"))
require(manualSales != "true" || licenseKey.isNotBlank()) { "Root sales require an RSA public key" }
require(licenseUrl.isEmpty() || licenseUrl.matches(Regex("https://[A-Za-z0-9.-]+(:[0-9]+)?(/[A-Za-z0-9/_-]*)?")))
require(licenseKey.isEmpty() || licenseKey.matches(Regex("[A-Za-z0-9+/=]+")))
val signingPath = System.getenv("AMEN_SIGNING_PATH").orEmpty()
val signingValues = listOf(signingPath, System.getenv("AMEN_SIGNING_STORE_PASSWORD").orEmpty(), System.getenv("AMEN_SIGNING_ALIAS").orEmpty(), System.getenv("AMEN_SIGNING_KEY_PASSWORD").orEmpty())
val stableSigning = signingValues.all { it.isNotBlank() }
require(signingValues.all { it.isBlank() } || stableSigning) { "Incomplete persistent signing configuration" }
require(!stableSigning || file(signingPath).isFile) { "Signing keystore missing" }
require(manualSales != "true" || stableSigning) { "Paid builds must use persistent signing" }
android {
 namespace = "ru.amen.telegram"
 compileSdk = 35
 defaultConfig { applicationId = "ru.amen.telegram"; minSdk = 28; targetSdk = 35; versionCode = 143; versionName = "0.35.90"; buildConfigField("boolean", "ROOT_MANUAL_SALES", manualSales); buildConfigField("String", "ROOT_LICENSE_URL", "\""+licenseUrl+"\""); buildConfigField("String", "ROOT_LICENSE_PUBLIC_KEY", "\""+licenseKey+"\""); ndk { abiFilters += "arm64-v8a" } }
 val tdEnabled = false
 packaging { jniLibs { excludes += setOf("**/libtdjson.so", "**/libamen_td.so") } }
 val ggufEnabled = providers.gradleProperty("amenGguf").orNull == "true"
 if(tdEnabled || ggufEnabled){
  ndkVersion = "28.2.13676358"
  if(tdEnabled)check(file("src/main/jniLibs/arm64-v8a/libtdjson.so").isFile) { "TDLib missing: see docs/TDLIB.md" }
  if(ggufEnabled)check(file("src/main/cpp/llama.cpp/CMakeLists.txt").isFile) { "llama.cpp missing: see docs/GGUF.md" }
  defaultConfig { externalNativeBuild { cmake { arguments += listOf("-DAMEN_TD="+(if(tdEnabled)"ON" else "OFF"), "-DAMEN_GGUF="+(if(ggufEnabled)"ON" else "OFF")) } } }
  externalNativeBuild { cmake { path = file("src/main/cpp/CMakeLists.txt"); version = "3.22.1" } }
 }
 if(stableSigning){
  signingConfigs.create("persistent") {
   storeFile = file(signingPath)
   storePassword = signingValues[1]
   keyAlias = signingValues[2]
   keyPassword = signingValues[3]
  }
  buildTypes.getByName("debug").signingConfig = signingConfigs.getByName("persistent")
 }
 buildFeatures { compose = true; buildConfig = true }
 compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
 kotlinOptions { jvmTarget = "17" }
}
dependencies {
 implementation(platform("androidx.compose:compose-bom:2024.12.01"))
 implementation("androidx.activity:activity-compose:1.9.3")
 implementation("androidx.core:core:1.15.0")
 implementation("androidx.window:window:1.3.0")
 implementation("androidx.compose.ui:ui")
 implementation("androidx.compose.foundation:foundation")
 implementation("androidx.compose.material3:material3")
 implementation("androidx.compose.material:material-icons-extended")
 implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
 implementation("com.google.zxing:core:3.5.3")
 implementation("com.google.mediapipe:tasks-genai:0.10.27")
 testImplementation("junit:junit:4.13.2")
 testImplementation("org.json:json:20240303")
}