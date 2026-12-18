package re.alon.sorties.data.remote

import android.content.Context
import android.util.Log
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.google.firebase.appcheck.AppCheckProviderFactory
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.firestore.Source
import kotlinx.coroutines.tasks.await
import re.alon.sorties.BuildConfig

object FirebaseProvider {
    private const val TAG = "AlonFirebaseProvider"

    @Volatile
    private var initialized = false

    @Volatile
    var isConfigured: Boolean = false
        private set

    @Volatile
    var hasNativeGoogleServices: Boolean = false
        private set

    fun initialize(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return

            var nativeInitialized = BuildConfig.HAS_GOOGLE_SERVICES_JSON
            var app = FirebaseApp.getApps(context).firstOrNull()
                ?: runCatching { FirebaseApp.initializeApp(context) }.getOrNull()

            if (app == null) {
                nativeInitialized = false
                app = initializeWithFallbackOptions(context)
            }

            if (app == null) {
                isConfigured = false
                hasNativeGoogleServices = false
                initialized = true
                Log.w(
                    TAG,
                    "Firebase non initialisé : placez google-services.json dans app/ ou firebase-applet-config.json à la racine."
                )
                return
            }

            hasNativeGoogleServices = nativeInitialized

            if (hasNativeGoogleServices) {
                runCatching {
                    val appCheck = FirebaseAppCheck.getInstance()
                    val factory: AppCheckProviderFactory = if (BuildConfig.DEBUG) {
                        val clazz = Class.forName("com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory")
                        clazz.getMethod("getInstance").invoke(null) as AppCheckProviderFactory
                    } else {
                        PlayIntegrityAppCheckProviderFactory.getInstance()
                    }
                    appCheck.installAppCheckProviderFactory(factory)
                }.onFailure {
                    Log.w(TAG, "App Check non activé : ${it.message}")
                }
            } else {
                Log.i(
                    TAG,
                    "Firebase initialisé en mode repli depuis firebase-applet-config.json (Email/Mot de passe et Firestore actifs)."
                )
            }

            runCatching {
                val db = firestore()
                val settings = FirebaseFirestoreSettings.Builder()
                    .setLocalCacheSettings(
                        PersistentCacheSettings.newBuilder()
                            .setSizeBytes(100L * 1024L * 1024L)
                            .build()
                    )
                    .build()
                db.firestoreSettings = settings
            }.onFailure {
                Log.w(TAG, "Paramétrage cache Firestore ignoré : ${it.message}")
            }

            isConfigured = true
            initialized = true
        }
    }

    private fun initializeWithFallbackOptions(context: Context): FirebaseApp? {
        val projectId = BuildConfig.FIREBASE_PROJECT_ID.trim()
        val appId = BuildConfig.FIREBASE_APP_ID.trim()
        val apiKey = BuildConfig.FIREBASE_API_KEY.trim()
        if (projectId.isBlank() || appId.isBlank() || apiKey.isBlank()) {
            return null
        }
        val builder = FirebaseOptions.Builder()
            .setProjectId(projectId)
            .setApplicationId(appId)
            .setApiKey(apiKey)
        BuildConfig.FIREBASE_STORAGE_BUCKET.trim().takeIf { it.isNotBlank() }?.let {
            builder.setStorageBucket(it)
        }
        BuildConfig.FIREBASE_MESSAGING_SENDER_ID.trim().takeIf { it.isNotBlank() }?.let {
            builder.setGcmSenderId(it)
        }
        return runCatching { FirebaseApp.initializeApp(context, builder.build()) }
            .onFailure { Log.e(TAG, "Échec initialisation repli Firebase : ${it.message}") }
            .getOrNull()
    }

    fun auth(): FirebaseAuth? =
        if (isConfigured) FirebaseAuth.getInstance() else null

    fun firestore(): FirebaseFirestore {
        val dbId = BuildConfig.FIRESTORE_DATABASE_ID.ifBlank { "(default)" }
        return FirebaseFirestore.getInstance(FirebaseApp.getInstance(), dbId)
    }

    suspend fun testConnection(): Result<Unit> = runCatching {
        check(isConfigured) { "Firebase n'est pas configuré." }
        firestore().collection("activities").limit(1).get(Source.SERVER).await()
        Unit
    }
}
