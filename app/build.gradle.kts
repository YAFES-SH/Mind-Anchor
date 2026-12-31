import com.google.gms.googleservices.GoogleServicesPlugin.MissingGoogleServicesStrategy
// Imported explicitly (rather than java.io.File etc.) because in Gradle Kotlin DSL
// scripts `java` resolves to the Java plugin extension accessor, shadowing the package.
import java.io.File
import java.security.KeyStore
import java.util.Collections

plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.compose)
  alias(libs.plugins.google.devtools.ksp)
  alias(libs.plugins.secrets)
  alias(libs.plugins.google.services)
}

android {
  namespace = "com.example"
  compileSdk { version = release(37) { minorApiLevel = 0 } }

  defaultConfig {
    applicationId = "com.aistudio.mindanchor.kvrxmp"
    minSdk = 30
    targetSdk = 37
    versionCode = 1
    versionName = "1.0.0"

    val githubRepo = (project.findProperty("GITHUB_REPO") as? String)?.trim().orEmpty()
    buildConfigField("String", "GITHUB_REPO", "\"$githubRepo\"")
    val changelogUrl = (project.findProperty("CHANGELOG_URL") as? String)?.trim().orEmpty()
    buildConfigField("String", "CHANGELOG_URL", "\"$changelogUrl\"")

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
  }

  // Release signing is configured from the environment so a fresh clone can still build:
  //   KEYSTORE_PATH   path to the upload keystore (.jks/.p12)
  //   STORE_PASSWORD  keystore password
  //   KEY_PASSWORD    key password
  //   KEY_ALIAS       optional key alias. When unset, the alias is auto-detected if the
  //                   keystore holds exactly one key (a hardcoded alias such as "upload"
  //                   broke signed CI builds whenever the real keystore used another alias).
  // Without KEYSTORE_PATH/STORE_PASSWORD/KEY_PASSWORD, :app:assembleRelease produces an
  // unsigned APK instead of failing because my-upload-key.jks does not exist in the repo.
  val releaseStorePassword = System.getenv("STORE_PASSWORD")?.takeIf { it.isNotEmpty() }
  val releaseKeyPassword = System.getenv("KEY_PASSWORD")?.takeIf { it.isNotEmpty() }
  val releaseKeystore = File(
    System.getenv("KEYSTORE_PATH")?.takeIf { it.isNotEmpty() } ?: "${rootDir}/my-upload-key.jks"
  )

  fun loadKeystoreAliases(type: String): List<String>? = try {
    val keyStore = KeyStore.getInstance(type)
    releaseKeystore.inputStream().use { keyStore.load(it, releaseStorePassword!!.toCharArray()) }
    Collections.list(keyStore.aliases())
  } catch (e: Exception) {
    null
  }

  val detectedKeyAlias: String? =
    if (releaseKeystore.exists() && releaseStorePassword != null) {
      (loadKeystoreAliases(KeyStore.getDefaultType()) ?: loadKeystoreAliases("JKS"))
        ?.singleOrNull()
    } else {
      null
    }
  val releaseKeyAlias =
    System.getenv("KEY_ALIAS")?.takeIf { it.isNotBlank() } ?: detectedKeyAlias ?: "upload"
  val releaseSigningReady =
    releaseKeystore.exists() && releaseStorePassword != null && releaseKeyPassword != null

  signingConfigs {
    create("release") {
      storeFile = releaseKeystore
      storePassword = releaseStorePassword
      keyAlias = releaseKeyAlias
      keyPassword = releaseKeyPassword
    }
    // No custom debug signingConfig: debug builds use AGP's default debug keystore
    // (~/.android/debug.keystore, created automatically). The previous project-local
    // ${rootDir}/debug.keystore does not exist in a fresh clone and made every
    // :app:assembleDebug fail with "Keystore file ... not found for signing config".
  }

  buildTypes {
    release {
      isCrunchPngs = false
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      if (releaseSigningReady) {
        signingConfig = signingConfigs.getByName("release")
      } else if (!System.getenv("KEYSTORE_PATH").isNullOrEmpty()) {
        project.logger.warn(
          "Release signing was requested (KEYSTORE_PATH set) but the keystore, " +
            "STORE_PASSWORD, or KEY_PASSWORD is missing/incomplete; building unsigned APK."
        )
      }
    }
    debug {
      // Default AGP debug signing (see signingConfigs note above).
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
  testOptions { unitTests { isIncludeAndroidResources = true } }
  dependenciesInfo {
    includeInApk = false
    includeInBundle = true
  }
}

// Configure the Secrets Gradle Plugin to use .env and .env.example files
// to match the convention used in Web projects.
secrets {
  propertiesFileName = ".env"
  defaultPropertiesFileName = ".env.example"
  ignoreList.add("FIREBASE_APPCHECK_DEBUG_TOKEN")
}

googleServices { missingGoogleServicesStrategy = MissingGoogleServicesStrategy.WARN }

// Some unused dependencies are commented out below instead of being removed.
// This makes it easy to add them back in the future if needed.
dependencies {
  implementation(platform(libs.androidx.compose.bom))
  // implementation(platform(libs.firebase.bom))
  // implementation(libs.accompanist.permissions)
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.biometric)
  // implementation(libs.androidx.camera.camera2)
  // implementation(libs.androidx.camera.core)
  // implementation(libs.androidx.camera.lifecycle)
  // implementation(libs.androidx.camera.view)
  implementation(libs.androidx.compose.material.icons.core)
  implementation(libs.androidx.compose.material.icons.extended)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.fragment.ktx)
  // implementation(libs.androidx.datastore.preferences)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.androidx.navigation.compose)
  implementation(libs.androidx.profileinstaller)
  implementation(libs.androidx.room.ktx)
  implementation(libs.androidx.room.runtime)
  // implementation(libs.coil.compose)
  // implementation(libs.converter.moshi)
  // implementation(libs.firebase.ai)
  // Uncomment to use Firestore:
  // implementation(libs.firebase.firestore)

  // Uncomment ALL FOUR of the following dependencies together to use Firebase Auth and Google
  // Sign-In via Credential Manager:
  // implementation(libs.firebase.auth)
  // implementation(libs.androidx.credentials)
  // implementation(libs.androidx.credentials.play.services)
  // implementation(libs.googleid)
  // implementation(libs.firebase.appcheck.recaptcha)
  // implementation(libs.firebase.appcheck.debug)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  // implementation(libs.logging.interceptor)
  // implementation(libs.moshi.kotlin)
  // implementation(libs.okhttp)
  // implementation(libs.play.services.location)
  // implementation(libs.retrofit)
  testImplementation(libs.androidx.compose.ui.test.junit4)
  testImplementation(libs.androidx.core)
  testImplementation(libs.androidx.junit)
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  testImplementation(libs.robolectric)
  androidTestImplementation(platform(libs.androidx.compose.bom))
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  androidTestImplementation(libs.androidx.espresso.core)
  androidTestImplementation(libs.androidx.junit)
  androidTestImplementation(libs.androidx.runner)
  debugImplementation(libs.androidx.compose.ui.test.manifest)
  debugImplementation(libs.androidx.compose.ui.tooling)
  "ksp"(libs.androidx.room.compiler)
  // "ksp"(libs.moshi.kotlin.codegen)
}
