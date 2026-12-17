package re.alon.sorties.ui.reviews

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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import re.alon.sorties.data.repository.ReviewRepository
import re.alon.sorties.data.repository.UserRepository
import re.alon.sorties.domain.model.ActivityOuting
import re.alon.sorties.domain.model.BlockedUserEntry
import re.alon.sorties.domain.model.OrganizerRatingSummary
import re.alon.sorties.domain.model.ReportItem
import re.alon.sorties.domain.model.ReportStatus
import re.alon.sorties.domain.model.ReviewItem
import re.alon.sorties.domain.model.UserPublicProfile

data class ReviewUiFeedback(
    val isBusy: Boolean = false,
    val error: String? = null,
    val info: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class ReviewModerationViewModel(
    private val currentUid: String,
    private val currentDisplayName: String,
    private val reviewRepository: ReviewRepository,
    private val userRepository: UserRepository
) : ViewModel() {

    private val _selectedActivityId = MutableStateFlow<String?>(null)
    private val _selectedOrganizerId = MutableStateFlow<String?>(null)
    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _feedback = MutableStateFlow(ReviewUiFeedback())
    val feedback: StateFlow<ReviewUiFeedback> = _feedback.asStateFlow()

    private val _resolvedProfiles = MutableStateFlow<Map<String, UserPublicProfile>>(emptyMap())
    val resolvedProfiles: StateFlow<Map<String, UserPublicProfile>> = _resolvedProfiles.asStateFlow()

    val activityReviews: StateFlow<List<ReviewItem>> = _selectedActivityId
        .flatMapLatest { id ->
            if (id == null) flowOf(emptyList()) else reviewRepository.observeActivityReviews(id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val organizerReviews: StateFlow<List<ReviewItem>> = _selectedOrganizerId
        .flatMapLatest { uid ->
            if (uid == null) flowOf(emptyList()) else reviewRepository.observeOrganizerReviews(uid)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val organizerRatingSummary: StateFlow<OrganizerRatingSummary> = organizerReviews
        .map { ReviewRepository.computeSummary(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), OrganizerRatingSummary())

    val myOrganizerReviews: StateFlow<List<ReviewItem>> = reviewRepository
        .observeOrganizerReviews(currentUid)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val myRatingSummary: StateFlow<OrganizerRatingSummary> = myOrganizerReviews
        .map { ReviewRepository.computeSummary(it) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), OrganizerRatingSummary())

    val mySubmittedReports: StateFlow<List<ReportItem>> = reviewRepository
        .observeMySubmittedReports(currentUid)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val adminReports: StateFlow<List<ReportItem>> = _isAdmin
        .flatMapLatest { admin ->
            if (!admin) flowOf(emptyList()) else reviewRepository.observeAllReportsForAdmin()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val blockedUsers: StateFlow<List<BlockedUserEntry>> = combine(
        userRepository.observeBlockedUserIds(currentUid),
        _resolvedProfiles
    ) { ids, profiles ->
        ids.sorted().map { blockedUid ->
            BlockedUserEntry(
                blockId = "${currentUid}_${blockedUid}",
                blockedUid = blockedUid,
                profile = profiles[blockedUid]
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch {
            _isAdmin.value = reviewRepository.isAdmin(currentUid)
        }
        viewModelScope.launch {
            activityReviews.collect { list -> ensureProfilesLoaded(list.map { it.reviewerId }) }
        }
        viewModelScope.launch {
            organizerReviews.collect { list -> ensureProfilesLoaded(list.map { it.reviewerId }) }
        }
        viewModelScope.launch {
            myOrganizerReviews.collect { list -> ensureProfilesLoaded(list.map { it.reviewerId }) }
        }
        viewModelScope.launch {
            userRepository.observeBlockedUserIds(currentUid).collect { ids ->
                ensureProfilesLoaded(ids.toList())
            }
        }
    }

    private fun ensureProfilesLoaded(uids: List<String>) {
        val missing = uids.distinct().filter { it.isNotBlank() && !_resolvedProfiles.value.containsKey(it) }
        if (missing.isEmpty()) return
        viewModelScope.launch {
            val map = _resolvedProfiles.value.toMutableMap()
            missing.forEach { uid ->
                userRepository.fetchPublicProfile(uid).onSuccess { prof -> map[uid] = prof }
            }
            _resolvedProfiles.value = map
        }
    }

    fun selectActivity(activityId: String?) {
        _selectedActivityId.value = activityId
    }

    fun selectOrganizer(organizerId: String?) {
        _selectedOrganizerId.value = organizerId
    }

    fun submitReview(
        activity: ActivityOuting,
        overallRating: Int,
        organizationRating: Int,
        communicationRating: Int,
        punctualityRating: Int,
        accuracyRating: Int,
        welcomeRating: Int,
        comment: String,
        onSubmitted: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _feedback.update { it.copy(isBusy = true, error = null, info = null) }
            reviewRepository.submitVerifiedReview(
                activity = activity,
                reviewerId = currentUid,
                reviewerName = currentDisplayName,
                overallRating = overallRating,
                organizationRating = organizationRating,
                communicationRating = communicationRating,
                punctualityRating = punctualityRating,
                accuracyRating = accuracyRating,
                welcomeRating = welcomeRating,
                comment = comment
            ).onSuccess {
                _feedback.update {
                    it.copy(isBusy = false, info = "Merci ! Votre évaluation vérifiée a été publiée.")
                }
                onSubmitted()
            }.onFailure { err ->
                _feedback.update { it.copy(isBusy = false, error = err.localizedMessage) }
            }
        }
    }

    fun reportReview(reviewId: String, reason: String, details: String) {
        viewModelScope.launch {
            userRepository.submitReport(currentUid, "review", reviewId, reason, details)
                .onSuccess {
                    _feedback.update { it.copy(info = "Avis signalé à la modération.") }
                }
                .onFailure { err -> _feedback.update { it.copy(error = err.localizedMessage) } }
        }
    }

    fun unblockUser(targetUid: String) {
        viewModelScope.launch {
            userRepository.unblockUser(currentUid, targetUid)
                .onSuccess {
                    _feedback.update { it.copy(info = "Utilisateur débloqué.") }
                }
                .onFailure { err -> _feedback.update { it.copy(error = err.localizedMessage) } }
        }
    }

    fun updateReportStatus(reportId: String, newStatus: ReportStatus) {
        viewModelScope.launch {
            reviewRepository.updateReportStatus(reportId, newStatus)
                .onSuccess {
                    _feedback.update { it.copy(info = "Statut du signalement mis à jour.") }
                }
                .onFailure { err -> _feedback.update { it.copy(error = err.localizedMessage) } }
        }
    }

    fun moderateReportedTarget(report: ReportItem) {
        viewModelScope.launch {
            _feedback.update { it.copy(isBusy = true, error = null) }
            reviewRepository.moderateTarget(report.targetType, report.targetId)
                .onSuccess {
                    reviewRepository.updateReportStatus(report.id, ReportStatus.RESOLVED)
                    _feedback.update {
                        it.copy(
                            isBusy = false,
                            info = "Action de modération appliquée et signalement résolu."
                        )
                    }
                }
                .onFailure { err ->
                    _feedback.update { it.copy(isBusy = false, error = err.localizedMessage) }
                }
        }
    }

    fun clearFeedback() {
        _feedback.update { it.copy(error = null, info = null) }
    }
}
