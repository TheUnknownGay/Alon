package re.alon.sorties.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "cached_activities",
    indices = [
        Index(value = ["commune"]),
        Index(value = ["category"]),
        Index(value = ["startTimeEpochMs"])
    ]
)
data class CachedActivityEntity(
    @PrimaryKey val id: String,
    val organizerId: String,
    val title: String,
    val description: String,
    val category: String,
    val coverImageUrl: String,
    val startTimeEpochMs: Long,
    val endTimeEpochMs: Long,
    val commune: String,
    val meetingPlace: String,
    val latitude: Double,
    val longitude: Double,
    val maxParticipants: Int,
    val acceptedCount: Int,
    val estimatedBudgetEur: Double,
    val additionalInfo: String,
    val conditions: String,
    val status: String,
    val conversationId: String,
    val cachedAtEpochMs: Long
)

@Entity(tableName = "cached_conversations")
data class CachedConversationEntity(
    @PrimaryKey val id: String,
    val type: String,
    val activityId: String,
    val title: String,
    val photoUrl: String,
    val memberCount: Int,
    val lastMessagePreview: String,
    val lastMessageAtEpochMs: Long,
    val updatedAtEpochMs: Long
)

@Entity(
    tableName = "cached_messages",
    indices = [
        Index(value = ["conversationId", "createdAtEpochMs"]),
        Index(value = ["syncState"])
    ]
)
data class CachedMessageEntity(
    @PrimaryKey val id: String,
    val conversationId: String,
    val senderId: String,
    val type: String,
    val text: String,
    val mediaStoragePath: String,
    val mediaUrl: String,
    val localMediaPath: String,
    val mediaDurationSec: Int,
    val mediaSizeBytes: Long,
    val replyToMessageId: String,
    val status: String,
    val syncState: String,
    val createdAtEpochMs: Long
)

@Entity(
    tableName = "cached_media",
    indices = [
        Index(value = ["storageTier"]),
        Index(value = ["expiresAtEpochMs"]),
        Index(value = ["lastAccessedAtEpochMs"])
    ]
)
data class CachedMediaEntity(
    @PrimaryKey val mediaId: String,
    val ownerId: String,
    val storageTier: String,
    val remoteUrl: String,
    val remoteStoragePath: String,
    val localFilePath: String,
    val mimeType: String,
    val sizeBytes: Long,
    val downloadProgress: Int,
    val isAvailableOffline: Boolean,
    val isPinned: Boolean,
    val createdAtEpochMs: Long,
    val expiresAtEpochMs: Long?,
    val lastAccessedAtEpochMs: Long
)

@Entity(
    tableName = "pending_uploads",
    indices = [Index(value = ["status", "createdAtEpochMs"])]
)
data class PendingUploadEntity(
    @PrimaryKey val uploadId: String,
    val targetCollection: String,
    val parentId: String,
    val targetDocId: String,
    val localFilePath: String,
    val mimeType: String,
    val sizeBytes: Long,
    val attemptCount: Int,
    val status: String,
    val lastError: String?,
    val createdAtEpochMs: Long
)
