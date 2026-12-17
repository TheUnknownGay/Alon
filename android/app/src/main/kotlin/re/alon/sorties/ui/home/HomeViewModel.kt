package re.alon.sorties.ui.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import re.alon.sorties.data.local.MediaCacheDao
import re.alon.sorties.data.local.MediaCacheManager
import re.alon.sorties.data.local.PendingUploadDao
import re.alon.sorties.data.local.PreferencesDataStore
import re.alon.sorties.data.remote.FirebaseProvider
import re.alon.sorties.data.repository.ActivityRepository
import re.alon.sorties.data.repository.AuthRepository
import re.alon.sorties.data.repository.UserRepository
import re.alon.sorties.domain.model.ActivityOuting
import re.alon.sorties.domain.model.ProfileVisibility
import re.alon.sorties.domain.model.ThemeMode
import re.alon.sorties.domain.model.UserPreferencesModel

data class HomeStatusState(
    val isRefreshing: Boolean = false,
    val isOfflineOrError: String? = null,
    val statusMessage: String? = null
)

class HomeViewModel(
    private val activityRepository: ActivityRepository,
    private val userRepository: UserRepository,
    private val authRepository: AuthRepository,
    private val preferencesDataStore: PreferencesDataStore,
    private val mediaCacheManager: MediaCacheManager,
    mediaCacheDao: MediaCacheDao,
    pendingUploadDao: PendingUploadDao
) : ViewModel() {

    val activities: StateFlow<List<ActivityOuting>> = activityRepository.observeCachedActivities()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val preferences: StateFlow<UserPreferencesModel> = preferencesDataStore.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserPreferencesModel())

    val cacheBytes: StateFlow<Long> = mediaCacheDao.observeTotalCacheBytes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0L)

    val pendingUploadsCount: StateFlow<Int> = pendingUploadDao.observePendingCount()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    private val _status = MutableStateFlow(HomeStatusState())
    val status: StateFlow<HomeStatusState> = _status.asStateFlow()

    init {
        refreshActivities()
    }

    fun refreshActivities() {
        viewModelScope.launch {
            _status.update { it.copy(isRefreshing = true, isOfflineOrError = null) }
            val connectionCheck = FirebaseProvider.testConnection()
            if (connectionCheck.isFailure) {
                _status.update {
                    it.copy(
                        isRefreshing = false,
                        isOfflineOrError = "Mode hors connexion : affichage des données en cache local."
                    )
                }
                return@launch
            }
            activityRepository.refreshPublishedActivities()
                .onSuccess {
                    _status.update { it.copy(isRefreshing = false, isOfflineOrError = null) }
                }
                .onFailure { err ->
                    _status.update {
                        it.copy(
                            isRefreshing = false,
                            isOfflineOrError = err.localizedMessage ?: "Synchronisation impossible."
                        )
                    }
                }
        }
    }

    fun setThemeMode(uid: String, mode: ThemeMode) {
        viewModelScope.launch {
            userRepository.syncThemePreference(uid, mode)
        }
    }

    fun updateProfile(
        uid: String,
        displayName: String,
        commune: String,
        bio: String,
        interests: List<String>,
        favoriteActivities: List<String>,
        photoUrl: String,
        visibility: ProfileVisibility
    ) {
        viewModelScope.launch {
            userRepository.updateProfile(
                uid = uid,
                displayName = displayName,
                commune = commune,
                bio = bio,
                interests = interests,
                favoriteActivities = favoriteActivities,
                photoUrl = photoUrl,
                visibility = visibility
            )
                .onSuccess {
                    _status.update { it.copy(statusMessage = "Profil mis à jour.") }
                }
                .onFailure { err ->
                    _status.update { it.copy(isOfflineOrError = err.localizedMessage) }
                }
        }
    }

    fun clearLocalMediaCache() {
        viewModelScope.launch {
            mediaCacheManager.clearAllCache()
            _status.update { it.copy(statusMessage = "Cache média local vidé.") }
        }
    }

    fun signOut() {
        authRepository.signOut()
    }

    fun deleteAccount(uid: String, username: String?) {
        viewModelScope.launch {
            if (!authRepository.hasRecentSignIn()) {
                _status.update {
                    it.copy(
                        isOfflineOrError = "Par sécurité, déconnectez-vous puis reconnectez-vous avant de supprimer votre compte."
                    )
                }
                return@launch
            }
            userRepository.cleanupPersonalDataBeforeDelete(uid, username)
            authRepository.deleteAccount()
                .onSuccess {
                    mediaCacheManager.clearAllCache()
                }
                .onFailure { err ->
                    _status.update {
                        it.copy(
                            isOfflineOrError = err.localizedMessage
                                ?: "Reconnexion récente requise pour supprimer le compte."
                        )
                    }
                }
        }
    }
}
