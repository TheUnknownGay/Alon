package re.alon.sorties.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import re.alon.sorties.domain.model.ThemeMode
import re.alon.sorties.domain.model.UserPreferencesModel

private val Context.alonDataStore: DataStore<Preferences> by preferencesDataStore(name = "alon_preferences")

class PreferencesDataStore(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val NOTIFY_PRIVATE = booleanPreferencesKey("notify_private_messages")
        val NOTIFY_GROUP = booleanPreferencesKey("notify_group_messages")
        val NOTIFY_REQUESTS = booleanPreferencesKey("notify_activity_requests")
        val NOTIFY_REACTIONS = booleanPreferencesKey("notify_comments_reactions")
        val NOTIFY_STORIES = booleanPreferencesKey("notify_stories")
        val NOTIFY_REMINDERS = booleanPreferencesKey("notify_activity_reminders")
        val CACHE_MAX_MB = intPreferencesKey("offline_cache_max_mb")
        val WIFI_ONLY_MEDIA = booleanPreferencesKey("auto_download_wifi_only")
    }

    val preferencesFlow: Flow<UserPreferencesModel> = context.alonDataStore.data.map { prefs ->
        UserPreferencesModel(
            themeMode = ThemeMode.fromFirestore(prefs[Keys.THEME_MODE] ?: ThemeMode.SYSTEM.firestoreValue),
            notifyPrivateMessages = prefs[Keys.NOTIFY_PRIVATE] ?: true,
            notifyGroupMessages = prefs[Keys.NOTIFY_GROUP] ?: true,
            notifyActivityRequests = prefs[Keys.NOTIFY_REQUESTS] ?: true,
            notifyCommentsReactions = prefs[Keys.NOTIFY_REACTIONS] ?: true,
            notifyStories = prefs[Keys.NOTIFY_STORIES] ?: true,
            notifyActivityReminders = prefs[Keys.NOTIFY_REMINDERS] ?: true,
            offlineCacheMaxMb = prefs[Keys.CACHE_MAX_MB] ?: 250,
            autoDownloadOnWifiOnly = prefs[Keys.WIFI_ONLY_MEDIA] ?: true
        )
    }

    suspend fun updateThemeMode(mode: ThemeMode) {
        context.alonDataStore.edit { it[Keys.THEME_MODE] = mode.firestoreValue }
    }

    suspend fun updateOfflineCacheMaxMb(maxMb: Int) {
        val bounded = maxMb.coerceIn(50, 2048)
        context.alonDataStore.edit { it[Keys.CACHE_MAX_MB] = bounded }
    }

    suspend fun updateWifiOnlyMedia(wifiOnly: Boolean) {
        context.alonDataStore.edit { it[Keys.WIFI_ONLY_MEDIA] = wifiOnly }
    }

    suspend fun applyRemotePreferences(model: UserPreferencesModel) {
        context.alonDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = model.themeMode.firestoreValue
            prefs[Keys.NOTIFY_PRIVATE] = model.notifyPrivateMessages
            prefs[Keys.NOTIFY_GROUP] = model.notifyGroupMessages
            prefs[Keys.NOTIFY_REQUESTS] = model.notifyActivityRequests
            prefs[Keys.NOTIFY_REACTIONS] = model.notifyCommentsReactions
            prefs[Keys.NOTIFY_STORIES] = model.notifyStories
            prefs[Keys.NOTIFY_REMINDERS] = model.notifyActivityReminders
            prefs[Keys.CACHE_MAX_MB] = model.offlineCacheMaxMb.coerceIn(50, 2048)
            prefs[Keys.WIFI_ONLY_MEDIA] = model.autoDownloadOnWifiOnly
        }
    }
}
