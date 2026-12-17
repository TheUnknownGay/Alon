package re.alon.sorties.domain.model

enum class ProfileVisibility(val firestoreValue: String, val labelFr: String) {
    PUBLIC("public", "Public"),
    MEMBERS_ONLY("members_only", "Membres uniquement"),
    PRIVATE("private", "Privé");

    companion object {
        fun fromFirestore(value: String): ProfileVisibility =
            entries.firstOrNull { it.firestoreValue == value } ?: PUBLIC
    }
}

enum class AccountStatus(val firestoreValue: String) {
    ACTIVE("active"),
    SUSPENDED("suspended"),
    DELETED("deleted");

    companion object {
        fun fromFirestore(value: String): AccountStatus =
            entries.firstOrNull { it.firestoreValue == value } ?: ACTIVE
    }
}

enum class ActivityStatus(val firestoreValue: String, val labelFr: String) {
    PUBLISHED("published", "Ouverte"),
    FULL("full", "Complète"),
    CANCELLED("cancelled", "Annulée"),
    COMPLETED("completed", "Terminée");

    companion object {
        fun fromFirestore(value: String): ActivityStatus =
            entries.firstOrNull { it.firestoreValue == value } ?: PUBLISHED
    }
}

enum class ParticipationStatus(val firestoreValue: String, val labelFr: String) {
    PENDING("pending", "En attente"),
    ACCEPTED("accepted", "Acceptée"),
    REJECTED("rejected", "Refusée"),
    CANCELLED("cancelled", "Annulée");

    companion object {
        fun fromFirestore(value: String): ParticipationStatus =
            entries.firstOrNull { it.firestoreValue == value } ?: PENDING
    }
}

enum class StorageTier {
    CLOUD_PERMANENT,
    LOCAL_CACHE,
    TEMPORARY_24H
}

enum class SyncState {
    SYNCED,
    PENDING_UPLOAD,
    UPLOADING,
    FAILED
}

enum class ThemeMode(val firestoreValue: String, val labelFr: String) {
    SYSTEM("system", "Système"),
    LIGHT("light", "Clair"),
    DARK("dark", "Sombre");

    companion object {
        fun fromFirestore(value: String): ThemeMode =
            entries.firstOrNull { it.firestoreValue == value } ?: SYSTEM
    }
}

data class UserPublicProfile(
    val uid: String,
    val displayName: String,
    val username: String,
    val bio: String = "",
    val commune: String,
    val interests: List<String> = emptyList(),
    val favoriteActivities: List<String> = emptyList(),
    val photoUrl: String = "",
    val joinedAtEpochMs: Long = 0L,
    val organizedCount: Int = 0,
    val participationsCount: Int = 0,
    val averageRating: Double = 0.0,
    val reviewCount: Int = 0,
    val profileVisibility: ProfileVisibility = ProfileVisibility.PUBLIC,
    val accountStatus: AccountStatus = AccountStatus.ACTIVE,
    val isMinorProtected: Boolean = false
)

data class UserPrivateAccount(
    val uid: String,
    val email: String,
    val emailVerified: Boolean,
    val birthYear: Int,
    val isMinor: Boolean,
    val fcmToken: String = ""
)

data class ActivityOuting(
    val id: String,
    val organizerId: String,
    val title: String,
    val description: String,
    val category: ActivityCategory,
    val coverImageUrl: String = "",
    val startTimeEpochMs: Long,
    val endTimeEpochMs: Long,
    val commune: String,
    val meetingPlace: String,
    val latitude: Double,
    val longitude: Double,
    val maxParticipants: Int,
    val acceptedCount: Int,
    val estimatedBudgetEur: Double,
    val additionalInfo: String = "",
    val conditions: String = "",
    val status: ActivityStatus,
    val conversationId: String
) {
    val remainingSpots: Int get() = (maxParticipants - acceptedCount).coerceAtLeast(0)
}

data class StoryItem(
    val id: String,
    val authorId: String,
    val mediaType: String,
    val mediaUrl: String,
    val storagePath: String,
    val caption: String = "",
    val emojis: List<String> = emptyList(),
    val approximateCommune: String = "",
    val activityId: String = "",
    val createdAtEpochMs: Long,
    val expiresAtEpochMs: Long,
    val viewsCount: Int = 0,
    val status: String = "active"
) {
    fun isExpiredAt(nowEpochMs: Long): Boolean =
        status != "active" || nowEpochMs >= expiresAtEpochMs

    fun remainingMsAt(nowEpochMs: Long): Long =
        (expiresAtEpochMs - nowEpochMs).coerceAtLeast(0L)
}

data class StoryViewItem(
    val viewerId: String,
    val storyId: String,
    val viewedAtEpochMs: Long = 0L
)

data class PostItem(
    val id: String,
    val authorId: String,
    val description: String = "",
    val mediaUrls: List<String> = emptyList(),
    val mediaTypes: List<String> = emptyList(),
    val activityId: String = "",
    val commune: String = "",
    val likesCount: Int = 0,
    val commentsCount: Int = 0,
    val status: String = "active",
    val createdAtEpochMs: Long = 0L,
    val updatedAtEpochMs: Long = 0L
)

data class CommentItem(
    val id: String,
    val postId: String,
    val authorId: String,
    val text: String,
    val status: String = "active",
    val createdAtEpochMs: Long = 0L
)

data class ReactionItem(
    val id: String,
    val targetType: String,
    val targetId: String,
    val parentId: String = "",
    val userId: String,
    val emoji: String,
    val createdAtEpochMs: Long = 0L
)

data class UserPreferencesModel(
    val userId: String = "",
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val notifyPrivateMessages: Boolean = true,
    val notifyGroupMessages: Boolean = true,
    val notifyActivityRequests: Boolean = true,
    val notifyCommentsReactions: Boolean = true,
    val notifyStories: Boolean = true,
    val notifyActivityReminders: Boolean = true,
    val offlineCacheMaxMb: Int = 250,
    val autoDownloadOnWifiOnly: Boolean = true
)

data class ActivityParticipant(
    val id: String,
    val activityId: String,
    val userId: String,
    val organizerId: String,
    val status: ParticipationStatus,
    val requestNote: String = "",
    val requestedAtEpochMs: Long = 0L
)

enum class DateFilterOption(val labelFr: String) {
    ALL("Toutes dates"),
    TODAY("Aujourd'hui"),
    THIS_WEEK("Cette semaine"),
    UPCOMING_MONTH("Ce mois-ci")
}

enum class BudgetFilterOption(val labelFr: String, val maxEur: Double?) {
    ALL("Tous budgets", null),
    FREE("Gratuit", 0.0),
    UP_TO_15("≤ 15 €", 15.0),
    UP_TO_30("≤ 30 €", 30.0),
    UP_TO_60("≤ 60 €", 60.0)
}

data class ActivityFilter(
    val query: String = "",
    val commune: String? = null,
    val category: ActivityCategory? = null,
    val dateOption: DateFilterOption = DateFilterOption.ALL,
    val budgetOption: BudgetFilterOption = BudgetFilterOption.ALL,
    val favoritesOnly: Boolean = false
)

enum class ConversationType(val firestoreValue: String, val labelFr: String) {
    PRIVATE("private", "Message privé"),
    ACTIVITY_GROUP("activity_group", "Groupe de sortie");

    companion object {
        fun fromFirestore(value: String): ConversationType =
            entries.firstOrNull { it.firestoreValue == value } ?: PRIVATE
    }
}

data class ConversationSummary(
    val id: String,
    val type: ConversationType,
    val activityId: String = "",
    val title: String,
    val photoUrl: String = "",
    val memberCount: Int = 1,
    val lastMessagePreview: String = "",
    val lastMessageAtEpochMs: Long = 0L,
    val updatedAtEpochMs: Long = 0L,
    val isMuted: Boolean = false,
    val hasUnread: Boolean = false
)

data class ConversationMemberInfo(
    val userId: String,
    val conversationId: String,
    val role: String,
    val joinedAtEpochMs: Long = 0L,
    val lastReadAtEpochMs: Long = 0L,
    val muted: Boolean = false
)

enum class MessageType(val firestoreValue: String) {
    TEXT("text"),
    IMAGE("image"),
    VIDEO("video"),
    VOICE("voice"),
    SYSTEM("system");

    companion object {
        fun fromFirestore(value: String): MessageType =
            entries.firstOrNull { it.firestoreValue == value } ?: TEXT
    }
}

enum class MessageStatus(val firestoreValue: String, val labelFr: String) {
    SENT("sent", "Envoyé"),
    DELIVERED("delivered", "Reçu"),
    READ("read", "Lu"),
    DELETED("deleted", "Supprimé");

    companion object {
        fun fromFirestore(value: String): MessageStatus =
            entries.firstOrNull { it.firestoreValue == value } ?: SENT
    }
}

data class ChatMessage(
    val id: String,
    val conversationId: String,
    val senderId: String,
    val type: MessageType,
    val text: String = "",
    val mediaStoragePath: String = "",
    val mediaUrl: String = "",
    val localMediaPath: String = "",
    val mediaDurationSec: Int = 0,
    val mediaSizeBytes: Long = 0L,
    val replyToMessageId: String = "",
    val status: MessageStatus = MessageStatus.SENT,
    val syncState: SyncState = SyncState.SYNCED,
    val createdAtEpochMs: Long = 0L
)

enum class NotificationType(val firestoreValue: String, val labelFr: String) {
    PRIVATE_MESSAGE("private_message", "Message privé"),
    GROUP_MESSAGE("group_message", "Message de groupe"),
    JOIN_REQUEST("join_request", "Demande de participation"),
    REQUEST_ACCEPTED("request_accepted", "Demande acceptée"),
    REQUEST_REJECTED("request_rejected", "Demande refusée"),
    INVITATION("invitation", "Invitation"),
    COMMENT("comment", "Commentaire"),
    REACTION("reaction", "Réaction"),
    NEW_STORY("new_story", "Nouvelle story"),
    ACTIVITY_REMINDER("activity_reminder", "Rappel de sortie"),
    ACTIVITY_UPDATED("activity_updated", "Sortie modifiée"),
    ACTIVITY_CANCELLED("activity_cancelled", "Sortie annulée");

    companion object {
        fun fromFirestore(value: String): NotificationType =
            entries.firstOrNull { it.firestoreValue == value } ?: ACTIVITY_REMINDER
    }
}

data class NotificationItemModel(
    val id: String,
    val recipientId: String,
    val actorId: String,
    val type: NotificationType,
    val title: String,
    val body: String,
    val targetType: String,
    val targetId: String,
    val isRead: Boolean,
    val createdAtEpochMs: Long
)

data class ReviewItem(
    val id: String,
    val activityId: String,
    val organizerId: String,
    val reviewerId: String,
    val overallRating: Int,
    val comment: String = "",
    val organizationRating: Int,
    val communicationRating: Int,
    val punctualityRating: Int,
    val accuracyRating: Int,
    val welcomeRating: Int,
    val status: String = "published",
    val createdAtEpochMs: Long = 0L
)

data class OrganizerRatingSummary(
    val reviewCount: Int = 0,
    val averageOverall: Double = 0.0,
    val averageOrganization: Double = 0.0,
    val averageCommunication: Double = 0.0,
    val averagePunctuality: Double = 0.0,
    val averageAccuracy: Double = 0.0,
    val averageWelcome: Double = 0.0
)

enum class ReportStatus(val firestoreValue: String, val labelFr: String) {
    OPEN("open", "Ouvert"),
    UNDER_REVIEW("under_review", "En examen"),
    RESOLVED("resolved", "Résolu"),
    DISMISSED("dismissed", "Classé sans suite");

    companion object {
        fun fromFirestore(value: String): ReportStatus =
            entries.firstOrNull { it.firestoreValue == value } ?: OPEN
    }
}

data class ReportItem(
    val id: String,
    val reporterId: String,
    val targetType: String,
    val targetId: String,
    val reason: String,
    val details: String = "",
    val status: ReportStatus = ReportStatus.OPEN,
    val createdAtEpochMs: Long = 0L
)

data class BlockedUserEntry(
    val blockId: String,
    val blockedUid: String,
    val profile: UserPublicProfile? = null,
    val createdAtEpochMs: Long = 0L
)


