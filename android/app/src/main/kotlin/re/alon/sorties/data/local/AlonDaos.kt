package re.alon.sorties.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ActivityCacheDao {
    @Query("SELECT * FROM cached_activities ORDER BY startTimeEpochMs ASC LIMIT :limit")
    fun observeActivities(limit: Int = 50): Flow<List<CachedActivityEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(items: List<CachedActivityEntity>)

    @Query("DELETE FROM cached_activities WHERE cachedAtEpochMs < :thresholdMs")
    suspend fun pruneOlderThan(thresholdMs: Long)
}

@Dao
interface MessagingCacheDao {
    @Query("SELECT * FROM cached_conversations ORDER BY lastMessageAtEpochMs DESC")
    fun observeConversations(): Flow<List<CachedConversationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConversations(items: List<CachedConversationEntity>)

    @Query("SELECT * FROM cached_conversations WHERE id = :conversationId LIMIT 1")
    suspend fun getConversationById(conversationId: String): CachedConversationEntity?

    @Query(
        "SELECT * FROM cached_messages WHERE conversationId = :conversationId " +
            "ORDER BY createdAtEpochMs DESC LIMIT :limit"
    )
    fun observeMessages(conversationId: String, limit: Int = 50): Flow<List<CachedMessageEntity>>

    @Query("SELECT * FROM cached_messages WHERE id = :messageId LIMIT 1")
    suspend fun getMessageById(messageId: String): CachedMessageEntity?

    @Query(
        "SELECT * FROM cached_messages WHERE syncState IN ('PENDING_UPLOAD', 'FAILED') " +
            "ORDER BY createdAtEpochMs ASC"
    )
    suspend fun getPendingMessages(): List<CachedMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMessage(message: CachedMessageEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMessages(messages: List<CachedMessageEntity>)

    @Query(
        "UPDATE cached_messages SET syncState = :syncState, status = :status, " +
            "mediaUrl = :mediaUrl, mediaStoragePath = :mediaStoragePath WHERE id = :messageId"
    )
    suspend fun updateSyncState(
        messageId: String,
        syncState: String,
        status: String,
        mediaUrl: String = "",
        mediaStoragePath: String = ""
    )
}

@Dao
interface MediaCacheDao {
    @Query("SELECT * FROM cached_media WHERE mediaId = :mediaId LIMIT 1")
    suspend fun getById(mediaId: String): CachedMediaEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CachedMediaEntity)

    @Query("SELECT COALESCE(SUM(sizeBytes), 0) FROM cached_media")
    fun observeTotalCacheBytes(): Flow<Long>

    @Query("SELECT COALESCE(SUM(sizeBytes), 0) FROM cached_media")
    suspend fun getTotalCacheBytes(): Long

    @Query(
        "SELECT * FROM cached_media " +
            "WHERE storageTier = 'TEMPORARY_STORY' AND expiresAtEpochMs IS NOT NULL AND expiresAtEpochMs <= :nowEpochMs"
    )
    suspend fun getExpiredStories(nowEpochMs: Long): List<CachedMediaEntity>

    @Query(
        "SELECT * FROM cached_media WHERE isPinned = 0 ORDER BY lastAccessedAtEpochMs ASC LIMIT :limit"
    )
    suspend fun getLeastRecentlyUsedUnpinned(limit: Int = 25): List<CachedMediaEntity>

    @Query("SELECT * FROM cached_media")
    suspend fun getAllMedia(): List<CachedMediaEntity>

    @Query("DELETE FROM cached_media WHERE mediaId = :mediaId")
    suspend fun deleteById(mediaId: String)

    @Query("DELETE FROM cached_media")
    suspend fun clearAll()
}

@Dao
interface PendingUploadDao {
    @Query("SELECT * FROM pending_uploads WHERE status IN ('PENDING', 'FAILED') ORDER BY createdAtEpochMs ASC")
    suspend fun getQueuedUploads(): List<PendingUploadEntity>

    @Query("SELECT COUNT(*) FROM pending_uploads WHERE status IN ('PENDING', 'UPLOADING', 'FAILED')")
    fun observePendingCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun enqueue(item: PendingUploadEntity)

    @Query("UPDATE pending_uploads SET status = :status, attemptCount = :attempts, lastError = :error WHERE uploadId = :uploadId")
    suspend fun updateStatus(uploadId: String, status: String, attempts: Int, error: String?)

    @Query("DELETE FROM pending_uploads WHERE uploadId = :uploadId")
    suspend fun remove(uploadId: String)
}
