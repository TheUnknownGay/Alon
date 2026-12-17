package re.alon.sorties.data.remote

import android.content.Context
import android.util.Log
import com.google.firebase.FirebaseApp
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

    fun initialize(context: Context) {
        if (initialized) return
        synchronized(this) {
            if (initialized) return
            val app = FirebaseApp.getApps(context).firstOrNull()
                ?: runCatching { FirebaseApp.initializeApp(context) }.getOrNull()

            if (app == null) {
                isConfigured = false
                initialized = true
                Log.w(
                    TAG,
                    "Firebase non initialisé : placez google-services.json dans app/ avant la compilation."
                )
                return
            }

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

    fun auth(): FirebaseAuth? =
        if (isConfigured) FirebaseAuth.getInstance() else null

    fun firestore(): FirebaseFirestore {
        val dbId = BuildConfig.FIRESTORE_DATABASE_ID.ifBlank { "(default)" }
        return FirebaseFirestore.getInstance(FirebaseApp.getInstance(), dbId)
    }

    suspend fun testConnection(): Result<Unit> = runCatching {
        check(isConfigured) { "Firebase n'est pas configuré (google-services.json manquant)." }
        firestore().collection("activities").limit(1).get(Source.SERVER).await()
        Unit
    }
}
