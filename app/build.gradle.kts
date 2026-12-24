import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
    alias(libs.plugins.hilt)
}

// Firebase is configured by app/google-services.json (downloaded from the Firebase console).
// Without it (CI, fresh clones) the two plugins are skipped and the app still builds and runs, with
// Firebase simply absent: FirebaseTelemetry checks that a FirebaseApp exists before using the SDKs.
if (file("google-services.json").exists()) {
    apply(plugin = libs.plugins.google.services.get().pluginId)
    apply(plugin = libs.plugins.firebase.crashlytics.get().pluginId)
}

android {
    namespace = "com.klaudjoshkurta.hopwise"
    compileSdk {
        version = release(37) {
            minorApiLevel = 2
        }
    }

    defaultConfig {
        applicationId = "com.klaudjoshkurta.hopwise"
        minSdk = 26
        targetSdk = 37
        for (key in listOf("SUPABASE_URL", "SUPABASE_PUBLISHABLE_KEY")) {
            val value = signingValue(key).orEmpty().trim()
            require(value.matches(Regex("[a-zA-Z0-9._:/-]*")) && !value.startsWith("sb_secret"))
            buildConfigField("String", key, "\"$value\"")
        }
        versionCode = 2
        versionName = "1.0"
    }

    // Release signing: read from local.properties (git-ignored) or, on CI, from environment
    // variables filled by repository secrets. Never commit the keystore or its passwords.
    // When nothing is set the release build is left unsigned (bundleRelease still works).
    val releaseKeystore = signingValue("HOPWISE_KEYSTORE_FILE")
    signingConfigs {
        if (releaseKeystore != null) {
            create("release") {
                storeFile = rootProject.file(releaseKeystore)
                storePassword = signingValue("HOPWISE_KEYSTORE_PASSWORD")
                keyAlias = signingValue("HOPWISE_KEY_ALIAS")
                keyPassword = signingValue("HOPWISE_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            signingConfigs.findByName("release")?.let { signingConfig = it }
            // Optimize the whole app, not a packageScope subset: with packageScope limited to
            // androidx/kotlin/kotlinx, R8 moved kotlin.text.StringsKt__StringBuilderKt out of
            // kotlin.text while its package-private superclass stayed behind, and the Play build
            // crashed at launch with IllegalAccessError (from Firebase sessions' UUID formatting).
            optimization {
                enable = true
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        buildConfig = true
        compose = true
    }
}

kotlin {
    jvmToolchain(17)
}

room {
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)

    /** Hilt */
    implementation(libs.hilt.android)
    ksp(libs.hilt.compiler)
    ksp(libs.kotlin.metadata.jvm)
    annotationProcessor(libs.kotlin.metadata.jvm)
    implementation(libs.androidx.hilt.lifecycle.viewmodel.compose)
    implementation(libs.androidx.hilt.work)
    ksp(libs.androidx.hilt.compiler)

    /** Network */
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.retrofit)
    implementation(libs.retrofit.converter.kotlinx.serialization)
    implementation(libs.okhttp)

    /** Storage */
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)
    implementation(libs.androidx.datastore.preferences)

    /** Map */
    implementation(libs.maplibre.compose)
    runtimeOnly(libs.maplibre.compose.runtime.opengl)

    /** Images (DiceBear avatars) */
    implementation(libs.coil.compose)
    implementation(libs.coil.svg)
    implementation(libs.coil.network.okhttp)

    /** Background work, widget, location */
    implementation(libs.androidx.work.runtime.ktx)
    implementation(libs.androidx.glance.appwidget)
    implementation(libs.play.services.location)
    implementation(libs.kotlinx.coroutines.play.services)

    /** Firebase: nothing is collected until the user opts in (see FirebaseTelemetry) */
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.analytics)
    implementation(libs.firebase.crashlytics)

    debugImplementation(libs.androidx.compose.ui.tooling)

    /** Unit tests */
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
}

/** A signing value from local.properties, else from the environment (CI secrets). */
fun signingValue(key: String): String? {
    val localProperties = rootProject.file("local.properties")
    val fromFile = if (localProperties.exists()) {
        Properties()
            .apply { localProperties.inputStream().use { load(it) } }
            .getProperty(key)
    } else null
    return fromFile?.takeIf { it.isNotBlank() } ?: System.getenv(key)?.takeIf { it.isNotBlank() }
}
