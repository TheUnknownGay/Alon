package re.alon.sorties.ui.activities

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import re.alon.sorties.data.repository.ActivityDraft
import re.alon.sorties.data.repository.ActivityRepository
import re.alon.sorties.data.repository.UserRepository
import re.alon.sorties.domain.model.ActivityFilter
import re.alon.sorties.domain.model.ActivityOuting
import re.alon.sorties.domain.model.ActivityParticipant
import re.alon.sorties.domain.model.UserPublicProfile

data class ActivitiesUiFeedback(
    val isBusy: Boolean = false,
    val error: String? = null,
    val message: String? = null,
    val lastCreatedActivityId: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class ActivitiesViewModel(
    private val currentUid: String,
    private val activityRepository: ActivityRepository,
    private val userRepository: UserRepository
) : ViewModel() {

    private val _filter = MutableStateFlow(ActivityFilter())
    val filter: StateFlow<ActivityFilter> = _filter.asStateFlow()

    private val _selectedActivityId = MutableStateFlow<String?>(null)
    private val _selectedMemberProfile = MutableStateFlow<UserPublicProfile?>(null)
    val selectedMemberProfile: StateFlow<UserPublicProfile?> = _selectedMemberProfile.asStateFlow()

    private val _feedback = MutableStateFlow(ActivitiesUiFeedback())
    val feedback: StateFlow<ActivitiesUiFeedback> = _feedback.asStateFlow()

    val favoriteIds: StateFlow<Set<String>> = activityRepository.observeMyFavoriteIds(currentUid)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    val blockedIds: StateFlow<Set<String>> = userRepository.observeBlockedUserIds(currentUid)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    val filteredActivities: StateFlow<List<ActivityOuting>> = combine(
        activityRepository.observeCachedActivities(100),
        _filter,
        favoriteIds,
        blockedIds
    ) { all, currentFilter, favs, blocked ->
        ActivityRepository.applyFilter(all, currentFilter, favs, blocked)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val selectedActivity: StateFlow<ActivityOuting?> = _selectedActivityId
        .flatMapLatest { id ->
            if (id == null) flowOf(null) else activityRepository.observeActivity(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val selectedParticipants: StateFlow<List<ActivityParticipant>> = _selectedActivityId
        .flatMapLatest { id ->
            if (id == null) flowOf(emptyList()) else activityRepository.observeParticipants(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun updateFilter(transform: (ActivityFilter) -> ActivityFilter) {
        _filter.update(transform)
    }

    fun selectActivity(activityId: String?) {
        _selectedActivityId.value = activityId
    }

    fun clearFeedback() {
        _feedback.update { it.copy(error = null, message = null, lastCreatedActivityId = null) }
    }

    fun refresh() {
        viewModelScope.launch {
            _feedback.update { it.copy(isBusy = true, error = null) }
            activityRepository.refreshPublishedActivities()
                .onSuccess { _feedback.update { it.copy(isBusy = false) } }
                .onFailure { err ->
                    _feedback.update { it.copy(isBusy = false, error = err.localizedMessage) }
                }
        }
    }

    fun createActivity(draft: ActivityDraft) {
        viewModelScope.launch {
            _feedback.update { it.copy(isBusy = true, error = null, message = null) }
            activityRepository.createActivity(currentUid, draft)
                .onSuccess { createdId ->
                    _feedback.update {
                        it.copy(
                            isBusy = false,
                            message = "Sortie publiée avec sa conversation de groupe !",
                            lastCreatedActivityId = createdId
                        )
                    }
                }
                .onFailure { err ->
                    _feedback.update { it.copy(isBusy = false, error = err.localizedMessage) }
                }
        }
    }

    fun updateActivity(activityId: String, draft: ActivityDraft) {
        viewModelScope.launch {
            _feedback.update { it.copy(isBusy = true, error = null) }
            activityRepository.updateActivity(activityId, draft)
                .onSuccess {
                    _feedback.update { it.copy(isBusy = false, message = "Sortie mise à jour.") }
                }
                .onFailure { err ->
                    _feedback.update { it.copy(isBusy = false, error = err.localizedMessage) }
                }
        }
    }

    fun cancelActivity(activityId: String) {
        viewModelScope.launch {
            _feedback.update { it.copy(isBusy = true, error = null) }
            activityRepository.cancelActivity(activityId)
                .onSuccess {
                    _feedback.update { it.copy(isBusy = false, message = "Sortie annulée.") }
                }
                .onFailure { err ->
                    _feedback.update { it.copy(isBusy = false, error = err.localizedMessage) }
                }
        }
    }

    fun completeActivity(activity: ActivityOuting, participants: List<ActivityParticipant>) {
        viewModelScope.launch {
            _feedback.update { it.copy(isBusy = true, error = null) }
            val acceptedIds = participants
                .filter { it.status == re.alon.sorties.domain.model.ParticipationStatus.ACCEPTED }
                .map { it.userId }
            activityRepository.completeActivity(activity, acceptedIds)
                .onSuccess {
                    _feedback.update {
                        it.copy(
                            isBusy = false,
                            message = "Sortie marquée terminée. Les participants peuvent maintenant laisser un avis."
                        )
                    }
                }
                .onFailure { err ->
                    _feedback.update { it.copy(isBusy = false, error = err.localizedMessage) }
                }
        }
    }

    fun toggleFavorite(activityId: String) {
        val isFav = favoriteIds.value.contains(activityId)
        viewModelScope.launch {
            activityRepository.toggleFavorite(currentUid, activityId, isFav)
                .onFailure { err -> _feedback.update { it.copy(error = err.localizedMessage) } }
        }
    }

    fun requestParticipation(activity: ActivityOuting, note: String) {
        viewModelScope.launch {
            _feedback.update { it.copy(isBusy = true, error = null) }
            activityRepository.requestParticipation(activity, currentUid, note)
                .onSuccess {
                    _feedback.update {
                        it.copy(isBusy = false, message = "Demande envoyée à l'organisateur.")
                    }
                }
                .onFailure { err ->
                    _feedback.update { it.copy(isBusy = false, error = err.localizedMessage) }
                }
        }
    }

    fun acceptParticipant(activity: ActivityOuting, participant: ActivityParticipant) {
        viewModelScope.launch {
            activityRepository.acceptParticipant(activity, participant)
                .onSuccess {
                    _feedback.update { it.copy(message = "Participant accepté et ajouté au groupe.") }
                }
                .onFailure { err -> _feedback.update { it.copy(error = err.localizedMessage) } }
        }
    }

    fun rejectParticipant(activity: ActivityOuting, participant: ActivityParticipant) {
        viewModelScope.launch {
            activityRepository.rejectParticipant(activity, participant)
                .onSuccess { _feedback.update { it.copy(message = "Demande refusée.") } }
                .onFailure { err -> _feedback.update { it.copy(error = err.localizedMessage) } }
        }
    }

    fun cancelParticipation(activity: ActivityOuting, participant: ActivityParticipant) {
        viewModelScope.launch {
            activityRepository.cancelParticipation(activity, participant)
                .onSuccess { _feedback.update { it.copy(message = "Participation annulée.") } }
                .onFailure { err -> _feedback.update { it.copy(error = err.localizedMessage) } }
        }
    }

    fun loadMemberProfile(uid: String) {
        viewModelScope.launch {
            userRepository.fetchPublicProfile(uid)
                .onSuccess { _selectedMemberProfile.value = it }
                .onFailure { err -> _feedback.update { it.copy(error = err.localizedMessage) } }
        }
    }

    fun clearMemberProfile() {
        _selectedMemberProfile.value = null
    }

    fun blockUser(targetUid: String) {
        viewModelScope.launch {
            userRepository.blockUser(currentUid, targetUid)
                .onSuccess { _feedback.update { it.copy(message = "Utilisateur bloqué.") } }
                .onFailure { err -> _feedback.update { it.copy(error = err.localizedMessage) } }
        }
    }

    fun submitReport(targetType: String, targetId: String, reason: String, details: String) {
        viewModelScope.launch {
            userRepository.submitReport(currentUid, targetType, targetId, reason, details)
                .onSuccess {
                    _feedback.update { it.copy(message = "Signalement envoyé à la modération.") }
                }
                .onFailure { err -> _feedback.update { it.copy(error = err.localizedMessage) } }
        }
    }
}
