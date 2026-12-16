plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }
val apiBaseUrl = providers.gradleProperty("ROADGUARD_API_BASE_URL").orElse("https://example.invalid/").get()
android {
 namespace = "za.co.roadguardai"
 compileSdk = 35
 defaultConfig {
  applicationId = "za.co.roadguardai"
  minSdk = 26
  targetSdk = 35
  versionCode = 1
  versionName = "0.1.0"
  buildConfigField("String", "API_BASE_URL", "\"$apiBaseUrl\"")
 }
 buildFeatures { buildConfig = true }
 compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
 kotlinOptions { jvmTarget = "17" }
}
