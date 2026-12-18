import groovy.json.JsonSlurper
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
}

val hasGoogleServicesJson = file("google-services.json").exists()
if (hasGoogleServicesJson) {
    apply(plugin = "com.google.gms.google-services")
}

val localProps = Properties().apply {
    val file = rootProject.file("local.properties")
    if (file.exists()) {
        file.inputStream().use { load(it) }
    }
}

val firebaseAppletConfig: Map<String, Any?> = run {
    val configFile = rootProject.file("../firebase-applet-config.json")
    if (configFile.exists()) {
        @Suppress("UNCHECKED_CAST")
        (JsonSlurper().parse(configFile) as? Map<String, Any?>) ?: emptyMap()
    } else {
        emptyMap()
    }
}

fun firebaseProp(key: String, defaultValue: String = ""): String {
    return (firebaseAppletConfig[key] as? String ?: defaultValue)
        .replace("\"", "\\\"")
}

fun propOrDefault(key: String, defaultValue: String = ""): String {
    return (localProps.getProperty(key) ?: System.getenv(key) ?: defaultValue)
        .replace("\"", "\\\"")
}

android {
    namespace = "re.alon.sorties"
    compileSdk = 35

    defaultConfig {
        applicationId = "re.alon.sorties"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        buildConfigField(
            "boolean",
            "HAS_GOOGLE_SERVICES_JSON",
            hasGoogleServicesJson.toString()
        )
        buildConfigField(
            "String",
            "FIRESTORE_DATABASE_ID",
            "\"${propOrDefault("ALON_FIRESTORE_DATABASE_ID", firebaseProp("firestoreDatabaseId", "ai-studio-3c8d5b26-9dbb-4ef5-ba1d-c7d3c4a0054c"))}\""
        )
        buildConfigField(
            "String",
            "GOOGLE_WEB_CLIENT_ID",
            "\"${propOrDefault("ALON_GOOGLE_WEB_CLIENT_ID", firebaseProp("oAuthClientId", ""))}\""
        )
        buildConfigField(
            "String",
            "FIREBASE_PROJECT_ID",
            "\"${firebaseProp("projectId")}\""
        )
        buildConfigField(
            "String",
            "FIREBASE_APP_ID",
            "\"${firebaseProp("appId")}\""
        )
        buildConfigField(
            "String",
            "FIREBASE_API_KEY",
            "\"${firebaseProp("apiKey")}\""
        )
        buildConfigField(
            "String",
            "FIREBASE_STORAGE_BUCKET",
            "\"${firebaseProp("storageBucket")}\""
        )
        buildConfigField(
            "String",
            "FIREBASE_MESSAGING_SENDER_ID",
            "\"${firebaseProp("messagingSenderId")}\""
        )
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

ksp {
    arg("room.schemaLocation", "$projectDir/schemas")
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.androidx.navigation.compose)

    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.play.services)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)

    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.work.runtime.ktx)

    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.auth)
    implementation(libs.firebase.firestore)
    implementation(libs.firebase.storage)
    implementation(libs.firebase.messaging)
    implementation(libs.firebase.appcheck.playintegrity)
    debugImplementation(libs.firebase.appcheck.debug)

    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services.auth)
    implementation(libs.google.id)

    implementation(libs.coil.compose)
    implementation(libs.coil.network.okhttp)
    implementation(libs.osmdroid.android)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)
}
