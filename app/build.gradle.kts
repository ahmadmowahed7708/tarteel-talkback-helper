plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }
android {
  namespace = "org.tarteelhelper"
  compileSdk = 34
  defaultConfig { applicationId = "org.tarteelhelper"; minSdk = 26; targetSdk = 34; versionCode = 3; versionName = "2.1" }
  compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
  kotlinOptions { jvmTarget = "17" }
}
