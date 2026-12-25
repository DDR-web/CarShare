plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.compose.compiler)
}

val useEmbeddedFirebase = file("google-services.json").exists() && !project.hasProperty("universalBuild")
if (useEmbeddedFirebase) {
  apply(plugin = "com.google.gms.google-services")
  apply(plugin = "com.google.firebase.crashlytics")
}

android {
  namespace = "com.example"
  compileSdk = 36
  defaultConfig {
    applicationId = "com.carshare.app"
    minSdk = 26
    targetSdk = 36
    versionCode = 10
    versionName = "2.3.1"

    buildConfigField("String", "GITHUB_UPDATE_REPO", "\"DDR-web/CarShare\"")

    if (!useEmbeddedFirebase) {
      // Allow Crashlytics SDK to initialize cleanly when Firebase is configured at runtime
      resValue("string", "com.google.firebase.crashlytics.mapping_file_id", "00000000000000000000000000000000")
    }
  }

  buildTypes {
    release {
      isMinifyEnabled = false
      signingConfig = signingConfigs.getByName("debug")
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_17
    targetCompatibility = JavaVersion.VERSION_17
  }
  buildFeatures {
    compose = true
    buildConfig = true
    resValues = true
  }

  packaging {
    resources {
      excludes += "/META-INF/{AL2.0,LGPL2.1}"
      excludes += "META-INF/INDEX.LIST"
      excludes += "META-INF/DEPENDENCIES"
    }
  }
}

kotlin {
  jvmToolchain(17)
}

dependencies {
  val composeBom = platform(libs.androidx.compose.bom)
  implementation(composeBom)
  androidTestImplementation(composeBom)

  // Core Android
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.fragment.ktx)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.viewmodel.compose)

  // Compose
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.material.icons.extended)

  // Tooling
  debugImplementation(libs.androidx.compose.ui.tooling)
  debugImplementation(libs.androidx.compose.ui.test.manifest)

  // Firebase (Spark free tier: Auth + Firestore + Crashlytics)
  implementation(platform(libs.firebase.bom))
  implementation(libs.firebase.auth)
  implementation(libs.firebase.firestore)
  implementation(libs.firebase.crashlytics)
  implementation(libs.firebase.analytics)
  implementation(libs.kotlinx.coroutines.play.services)

  // QR Code generation & Google Code Scanner (zero camera permission needed)
  implementation(libs.play.services.code.scanner)
  implementation(libs.zxing.core)

  // Location & OpenStreetMap (zero API key)
  implementation(libs.play.services.location)
  implementation(libs.osmdroid.android)

  // Testing
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  androidTestImplementation(libs.androidx.test.core)
  androidTestImplementation(libs.androidx.test.ext.junit)
  androidTestImplementation(libs.androidx.test.runner)
}
