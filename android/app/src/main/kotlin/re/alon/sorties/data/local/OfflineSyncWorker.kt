package re.alon.sorties.data.local

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.google.firebase.firestore.FieldValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import re.alon.sorties.data.remote.FirebaseProvider
import re.alon.sorties.data.remote.MediaUploadService
import re.alon.sorties.domain.model.MessageStatus
import re.alon.sorties.domain.model.SyncState
import java.io.File

class OfflineSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        FirebaseProvider.initialize(applicationContext)
        val db = AlonDatabase.getInstance(applicationContext)
        val cacheManager = MediaCacheManager(applicationContext, db.mediaCacheDao())
        val prefs = PreferencesDataStore(applicationContext).preferencesFlow.first()

        cacheManager.purgeExpiredStories()
        cacheManager.enforceCacheQuota(prefs.offlineCacheMaxMb.toLong() * 1024L * 1024L)

        if (!FirebaseProvider.isConfigured) {
            return@withContext Result.success()
        }
        val uid = FirebaseProvider.auth()?.currentUser?.uid ?: return@withContext Result.success()

        val msgDao = db.messagingCacheDao()
        val uploadDao = db.pendingUploadDao()
        val pendingMessages = msgDao.getPendingMessages()
        var hasRetryableFailure = false

        for (pending in pendingMessages) {
            if (pending.senderId != uid) continue
            runCatching {
                var finalMediaUrl = pending.mediaUrl
                var finalStoragePath = pending.mediaStoragePath
                var finalSize = pending.mediaSizeBytes

                if (pending.localMediaPath.isNotBlank() && finalMediaUrl.isBlank()) {
                    val file = File(pending.localMediaPath)
                    val mimeType = if (pending.type == "voice") "audio/mp4" else "image/jpeg"
                    val uploaded = MediaUploadService.uploadConversationMedia(
                        conversationId = pending.conversationId,
                        senderId = uid,
                        messageId = pending.id,
                        localFile = file,
                        mimeType = mimeType
                    ).getOrThrow()
                    finalMediaUrl = uploaded.downloadUrl
                    finalStoragePath = uploaded.storagePath
                    finalSize = uploaded.sizeBytes
                }

                val firestoreDb = FirebaseProvider.firestore()
                val convRef = firestoreDb.collection("conversations").document(pending.conversationId)
                val msgRef = convRef.collection("messages").document(pending.id)

                val payload = hashMapOf<String, Any>(
                    "id" to pending.id,
                    "conversationId" to pending.conversationId,
                    "senderId" to pending.senderId,
                    "type" to pending.type,
                    "status" to MessageStatus.SENT.firestoreValue,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                if (pending.text.isNotBlank()) payload["text"] = pending.text.take(2000)
                if (finalStoragePath.isNotBlank()) payload["mediaStoragePath"] = finalStoragePath.take(400)
                if (finalMediaUrl.isNotBlank()) payload["mediaUrl"] = finalMediaUrl.take(500)
                if (pending.mediaDurationSec > 0) payload["mediaDurationSec"] = pending.mediaDurationSec.coerceIn(0, 300)
                if (finalSize > 0L) payload["mediaSizeBytes"] = finalSize.coerceIn(0L, 26_214_400L)
                if (pending.replyToMessageId.isNotBlank()) payload["replyToMessageId"] = pending.replyToMessageId.take(128)

                val preview = when (pending.type) {
                    "image" -> "Photo partagée"
                    "voice" -> "Message vocal (${pending.mediaDurationSec}s)"
                    else -> pending.text.take(200)
                }

                val batch = firestoreDb.batch()
                batch.set(msgRef, payload)
                batch.update(
                    convRef,
                    mapOf(
                        "lastMessagePreview" to preview.take(200).ifBlank { "Nouveau message" },
                        "lastMessageAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                batch.commit().await()

                msgDao.updateSyncState(
                    messageId = pending.id,
                    syncState = SyncState.SYNCED.name,
                    status = MessageStatus.SENT.firestoreValue,
                    mediaUrl = finalMediaUrl,
                    mediaStoragePath = finalStoragePath
                )
                uploadDao.remove("up_${pending.id}")
            }.onFailure { err ->
                hasRetryableFailure = true
                msgDao.updateSyncState(
                    messageId = pending.id,
                    syncState = SyncState.FAILED.name,
                    status = MessageStatus.SENT.firestoreValue,
                    mediaUrl = pending.mediaUrl,
                    mediaStoragePath = pending.mediaStoragePath
                )
                uploadDao.updateStatus(
                    uploadId = "up_${pending.id}",
                    status = "FAILED",
                    attempts = 1,
                    error = err.localizedMessage
                )
            }
        }

        if (hasRetryableFailure) Result.retry() else Result.success()
    }

    companion object {
        private const val UNIQUE_WORK_NAME = "alon_offline_sync"

        fun scheduleWhenConnected(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request = OneTimeWorkRequestBuilder<OfflineSyncWorker>()
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context).enqueueUniqueWork(
                UNIQUE_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                request
            )
        }
    }
}
