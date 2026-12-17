package re.alon.sorties.data.local

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import java.io.File

class MediaCacheManager(
    private val context: Context,
    private val mediaCacheDao: MediaCacheDao
) {
    private val permanentMediaDir: File
        get() = File(context.filesDir, "media_cache").apply { if (!exists()) mkdirs() }

    private val tempStoriesDir: File
        get() = File(context.cacheDir, "stories_temp").apply { if (!exists()) mkdirs() }

    fun observeCacheSizeBytes(): Flow<Long> = mediaCacheDao.observeTotalCacheBytes()

    fun resolveLocalFile(mediaId: String, extension: String, isTemporaryStory: Boolean): File {
        val safeId = mediaId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val safeExt = extension.replace(Regex("[^a-zA-Z0-9]"), "").ifEmpty { "bin" }
        val baseDir = if (isTemporaryStory) tempStoriesDir else permanentMediaDir
        return File(baseDir, "$safeId.$safeExt")
    }

    suspend fun getValidCachedFile(mediaId: String, nowEpochMs: Long = System.currentTimeMillis()): File? =
        withContext(Dispatchers.IO) {
            val record = mediaCacheDao.getById(mediaId) ?: return@withContext null
            if (record.storageTier == "TEMPORARY_STORY" &&
                record.expiresAtEpochMs != null &&
                nowEpochMs >= record.expiresAtEpochMs
            ) {
                deleteCachedEntry(record)
                return@withContext null
            }

            val file = File(record.localFilePath)
            if (!file.exists() || !record.isAvailableOffline) {
                return@withContext null
            }

            mediaCacheDao.upsert(record.copy(lastAccessedAtEpochMs = nowEpochMs))
            file
        }

    suspend fun purgeExpiredStories(nowEpochMs: Long = System.currentTimeMillis()): Int =
        withContext(Dispatchers.IO) {
            val expired = mediaCacheDao.getExpiredStories(nowEpochMs)
            expired.forEach { deleteCachedEntry(it) }
            expired.size
        }

    suspend fun enforceCacheQuota(maxBytes: Long) = withContext(Dispatchers.IO) {
        purgeExpiredStories()
        var currentBytes = mediaCacheDao.getTotalCacheBytes()
        while (currentBytes > maxBytes) {
            val candidates = mediaCacheDao.getLeastRecentlyUsedUnpinned(15)
            if (candidates.isEmpty()) break
            for (candidate in candidates) {
                if (currentBytes <= maxBytes) break
                deleteCachedEntry(candidate)
                currentBytes -= candidate.sizeBytes
            }
        }
    }

    suspend fun clearAllCache() = withContext(Dispatchers.IO) {
        mediaCacheDao.getAllMedia().forEach { entry ->
            runCatching { File(entry.localFilePath).delete() }
        }
        permanentMediaDir.listFiles()?.forEach { runCatching { it.delete() } }
        tempStoriesDir.listFiles()?.forEach { runCatching { it.delete() } }
        mediaCacheDao.clearAll()
    }

    suspend fun registerTemporaryStoryMedia(
        storyId: String,
        ownerId: String,
        remoteUrl: String,
        remoteStoragePath: String,
        localFilePath: String,
        mimeType: String,
        sizeBytes: Long,
        createdAtEpochMs: Long,
        expiresAtEpochMs: Long
    ) = withContext(Dispatchers.IO) {
        mediaCacheDao.upsert(
            CachedMediaEntity(
                mediaId = "story_$storyId",
                ownerId = ownerId,
                storageTier = "TEMPORARY_STORY",
                remoteUrl = remoteUrl,
                remoteStoragePath = remoteStoragePath,
                localFilePath = localFilePath,
                mimeType = mimeType,
                sizeBytes = sizeBytes,
                downloadProgress = 100,
                isAvailableOffline = localFilePath.isNotBlank(),
                isPinned = false,
                createdAtEpochMs = createdAtEpochMs,
                expiresAtEpochMs = expiresAtEpochMs,
                lastAccessedAtEpochMs = createdAtEpochMs
            )
        )
    }

    suspend fun registerPermanentMedia(
        mediaId: String,
        ownerId: String,
        remoteUrl: String,
        remoteStoragePath: String,
        localFilePath: String,
        mimeType: String,
        sizeBytes: Long,
        createdAtEpochMs: Long = System.currentTimeMillis()
    ) = withContext(Dispatchers.IO) {
        mediaCacheDao.upsert(
            CachedMediaEntity(
                mediaId = mediaId,
                ownerId = ownerId,
                storageTier = "CLOUD_PERMANENT",
                remoteUrl = remoteUrl,
                remoteStoragePath = remoteStoragePath,
                localFilePath = localFilePath,
                mimeType = mimeType,
                sizeBytes = sizeBytes,
                downloadProgress = 100,
                isAvailableOffline = localFilePath.isNotBlank(),
                isPinned = false,
                createdAtEpochMs = createdAtEpochMs,
                expiresAtEpochMs = null,
                lastAccessedAtEpochMs = createdAtEpochMs
            )
        )
    }

    private suspend fun deleteCachedEntry(entry: CachedMediaEntity) {
        runCatching { File(entry.localFilePath).delete() }
        mediaCacheDao.deleteById(entry.mediaId)
    }
}
