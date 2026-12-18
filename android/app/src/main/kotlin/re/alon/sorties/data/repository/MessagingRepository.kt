package re.alon.sorties.data.repository

import android.content.Context
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import re.alon.sorties.data.local.CachedConversationEntity
import re.alon.sorties.data.local.CachedMediaEntity
import re.alon.sorties.data.local.CachedMessageEntity
import re.alon.sorties.data.local.MediaCacheDao
import re.alon.sorties.data.local.MessagingCacheDao
import re.alon.sorties.data.local.OfflineSyncWorker
import re.alon.sorties.data.local.PendingUploadDao
import re.alon.sorties.data.local.PendingUploadEntity
import re.alon.sorties.data.remote.FirebaseProvider
import re.alon.sorties.data.remote.MediaUploadService
import re.alon.sorties.domain.model.ChatMessage
import re.alon.sorties.domain.model.ConversationMemberInfo
import re.alon.sorties.domain.model.ConversationSummary
import re.alon.sorties.domain.model.ConversationType
import re.alon.sorties.domain.model.MessageStatus
import re.alon.sorties.domain.model.MessageType
import re.alon.sorties.domain.model.SyncState
import re.alon.sorties.domain.model.UserPublicProfile
import java.io.File
import java.util.UUID

class MessagingRepository(
    private val appContext: Context,
    private val messagingCacheDao: MessagingCacheDao,
    private val mediaCacheDao: MediaCacheDao,
    private val pendingUploadDao: PendingUploadDao,
    private val userRepository: UserRepository
) {
    private val repoScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun observeCachedConversations(): Flow<List<ConversationSummary>> =
        messagingCacheDao.observeConversations().map { list ->
            list.map {
                ConversationSummary(
                    id = it.id,
                    type = ConversationType.fromFirestore(it.type),
                    activityId = it.activityId,
                    title = it.title,
                    photoUrl = it.photoUrl,
                    memberCount = it.memberCount,
                    lastMessagePreview = it.lastMessagePreview,
                    lastMessageAtEpochMs = it.lastMessageAtEpochMs,
                    updatedAtEpochMs = it.updatedAtEpochMs
                )
            }
        }

    fun observeMyConversationsLive(myUid: String): Flow<List<ConversationSummary>> {
        if (!FirebaseProvider.isConfigured) return observeCachedConversations()
        return callbackFlow {
            val db = FirebaseProvider.firestore()
            val reg = db.collectionGroup("members")
                .whereEqualTo("userId", myUid)
                .orderBy("joinedAt", Query.Direction.DESCENDING)
                .limit(50)
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        repoScope.launch {
                            // Emit cached fallback silently on offline/error
                        }
                        return@addSnapshotListener
                    }
                    val memberDocs = snap?.documents ?: emptyList()
                    repoScope.launch {
                        val summaries = mutableListOf<ConversationSummary>()
                        val cachedEntities = mutableListOf<CachedConversationEntity>()
                        for (mDoc in memberDocs) {
                            val cid = mDoc.getString("conversationId") ?: continue
                            val muted = mDoc.getBoolean("muted") ?: false
                            val lastReadMs = mDoc.getTimestamp("lastReadAt")?.toDate()?.time ?: 0L
                            val convSnap = runCatching {
                                db.collection("conversations").document(cid).get().await()
                            }.getOrNull() ?: continue
                            if (!convSnap.exists()) continue

                            val type = ConversationType.fromFirestore(convSnap.getString("type") ?: "private")
                            var title = convSnap.getString("title") ?: "Conversation"
                            var photoUrl = convSnap.getString("photoUrl") ?: ""

                            if (type == ConversationType.PRIVATE) {
                                val membersSnap = runCatching {
                                    db.collection("conversations").document(cid)
                                        .collection("members").get().await()
                                }.getOrNull()
                                val otherUid = membersSnap?.documents
                                    ?.mapNotNull { it.getString("userId") }
                                    ?.firstOrNull { it != myUid }
                                if (otherUid != null) {
                                    userRepository.fetchPublicProfile(otherUid).onSuccess { other ->
                                        title = other.displayName
                                        if (other.photoUrl.isNotBlank()) photoUrl = other.photoUrl
                                    }
                                }
                            }

                            val lastMsgAtMs = convSnap.getTimestamp("lastMessageAt")?.toDate()?.time ?: 0L
                            val updatedAtMs = convSnap.getTimestamp("updatedAt")?.toDate()?.time ?: lastMsgAtMs
                            val lastPreview = convSnap.getString("lastMessagePreview") ?: ""
                            val memberCount = (convSnap.getLong("memberCount") ?: 1L).toInt()
                            val activityId = convSnap.getString("activityId") ?: ""
                            val hasUnread = lastMsgAtMs > lastReadMs && lastMsgAtMs > 0L

                            summaries += ConversationSummary(
                                id = cid,
                                type = type,
                                activityId = activityId,
                                title = title,
                                photoUrl = photoUrl,
                                memberCount = memberCount,
                                lastMessagePreview = lastPreview,
                                lastMessageAtEpochMs = lastMsgAtMs,
                                updatedAtEpochMs = updatedAtMs,
                                isMuted = muted,
                                hasUnread = hasUnread
                            )
                            cachedEntities += CachedConversationEntity(
                                id = cid,
                                type = type.firestoreValue,
                                activityId = activityId,
                                title = title,
                                photoUrl = photoUrl,
                                memberCount = memberCount,
                                lastMessagePreview = lastPreview,
                                lastMessageAtEpochMs = lastMsgAtMs,
                                updatedAtEpochMs = updatedAtMs
                            )
                        }
                        val sorted = sortConversations(summaries)
                        messagingCacheDao.upsertConversations(cachedEntities)
                        trySend(sorted)
                    }
                }
            awaitClose { reg.remove() }
        }
    }

    fun observeConversation(conversationId: String): Flow<ConversationSummary?> {
        if (!FirebaseProvider.isConfigured) return flowOf(null)
        return callbackFlow {
            val reg = FirebaseProvider.firestore()
                .collection("conversations")
                .document(conversationId)
                .addSnapshotListener { snap, err ->
                    if (err != null || snap == null || !snap.exists()) {
                        trySend(null)
                        return@addSnapshotListener
                    }
                    val type = ConversationType.fromFirestore(snap.getString("type") ?: "private")
                    trySend(
                        ConversationSummary(
                            id = snap.getString("id") ?: snap.id,
                            type = type,
                            activityId = snap.getString("activityId") ?: "",
                            title = snap.getString("title") ?: "Conversation",
                            photoUrl = snap.getString("photoUrl") ?: "",
                            memberCount = (snap.getLong("memberCount") ?: 1L).toInt(),
                            lastMessagePreview = snap.getString("lastMessagePreview") ?: "",
                            lastMessageAtEpochMs = snap.getTimestamp("lastMessageAt")?.toDate()?.time ?: 0L,
                            updatedAtEpochMs = snap.getTimestamp("updatedAt")?.toDate()?.time ?: 0L
                        )
                    )
                }
            awaitClose { reg.remove() }
        }
    }

    fun observeMembers(conversationId: String): Flow<List<ConversationMemberInfo>> {
        if (!FirebaseProvider.isConfigured) return flowOf(emptyList())
        return callbackFlow {
            val reg = FirebaseProvider.firestore()
                .collection("conversations")
                .document(conversationId)
                .collection("members")
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    val list = snap?.documents?.mapNotNull { doc ->
                        val uid = doc.getString("userId") ?: return@mapNotNull null
                        ConversationMemberInfo(
                            userId = uid,
                            conversationId = doc.getString("conversationId") ?: conversationId,
                            role = doc.getString("role") ?: "member",
                            joinedAtEpochMs = doc.getTimestamp("joinedAt")?.toDate()?.time ?: 0L,
                            lastReadAtEpochMs = doc.getTimestamp("lastReadAt")?.toDate()?.time ?: 0L,
                            muted = doc.getBoolean("muted") ?: false
                        )
                    } ?: emptyList()
                    trySend(list)
                }
            awaitClose { reg.remove() }
        }
    }

    fun observeCachedMessages(conversationId: String): Flow<List<ChatMessage>> =
        messagingCacheDao.observeMessages(conversationId, 60).map { rows ->
            rows.sortedBy { it.createdAtEpochMs }.map { row ->
                ChatMessage(
                    id = row.id,
                    conversationId = row.conversationId,
                    senderId = row.senderId,
                    type = MessageType.fromFirestore(row.type),
                    text = row.text,
                    mediaStoragePath = row.mediaStoragePath,
                    mediaUrl = row.mediaUrl,
                    localMediaPath = row.localMediaPath,
                    mediaDurationSec = row.mediaDurationSec,
                    mediaSizeBytes = row.mediaSizeBytes,
                    replyToMessageId = row.replyToMessageId,
                    status = MessageStatus.fromFirestore(row.status),
                    syncState = runCatching { SyncState.valueOf(row.syncState) }.getOrDefault(SyncState.SYNCED),
                    createdAtEpochMs = row.createdAtEpochMs
                )
            }
        }

    fun observeMessagesLiveSync(conversationId: String): Flow<List<ChatMessage>> {
        if (!FirebaseProvider.isConfigured) return observeCachedMessages(conversationId)
        return callbackFlow {
            val reg = FirebaseProvider.firestore()
                .collection("conversations")
                .document(conversationId)
                .collection("messages")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .addSnapshotListener { snap, err ->
                    if (err != null) return@addSnapshotListener
                    val docs = snap?.documents ?: emptyList()
                    repoScope.launch {
                        val entities = docs.mapNotNull { doc ->
                            val sender = doc.getString("senderId") ?: return@mapNotNull null
                            val id = doc.getString("id") ?: doc.id
                            val existing = messagingCacheDao.getMessageById(id)
                            CachedMessageEntity(
                                id = id,
                                conversationId = doc.getString("conversationId") ?: conversationId,
                                senderId = sender,
                                type = doc.getString("type") ?: MessageType.TEXT.firestoreValue,
                                text = doc.getString("text") ?: "",
                                mediaStoragePath = doc.getString("mediaStoragePath") ?: "",
                                mediaUrl = doc.getString("mediaUrl") ?: "",
                                localMediaPath = existing?.localMediaPath ?: "",
                                mediaDurationSec = (doc.getLong("mediaDurationSec") ?: 0L).toInt(),
                                mediaSizeBytes = doc.getLong("mediaSizeBytes") ?: 0L,
                                replyToMessageId = doc.getString("replyToMessageId") ?: "",
                                status = doc.getString("status") ?: MessageStatus.SENT.firestoreValue,
                                syncState = SyncState.SYNCED.name,
                                createdAtEpochMs = doc.getTimestamp("createdAt")?.toDate()?.time
                                    ?: existing?.createdAtEpochMs
                                    ?: System.currentTimeMillis()
                            )
                        }
                        messagingCacheDao.upsertMessages(entities)
                    }
                }
            awaitClose { reg.remove() }
        }
    }

    suspend fun startOrOpenPrivateConversation(
        myUid: String,
        otherProfile: UserPublicProfile
    ): Result<String> = runCatching {
        check(FirebaseProvider.isConfigured) { "Firebase non configuré." }
        require(myUid != otherProfile.uid) { "Impossible de créer une discussion avec vous-même." }

        val db = FirebaseProvider.firestore()
        val myMemberships = db.collectionGroup("members")
            .whereEqualTo("userId", myUid)
            .limit(50)
            .get()
            .await()

        for (mDoc in myMemberships.documents) {
            val cid = mDoc.getString("conversationId") ?: continue
            val convSnap = runCatching {
                db.collection("conversations").document(cid).get().await()
            }.getOrNull() ?: continue
            if (convSnap.getString("type") == ConversationType.PRIVATE.firestoreValue) {
                val otherMember = runCatching {
                    db.collection("conversations").document(cid)
                        .collection("members").document(otherProfile.uid).get().await()
                }.getOrNull()
                if (otherMember != null && otherMember.exists()) {
                    return@runCatching cid
                }
            }
        }

        val convId = "dm_${UUID.randomUUID().toString().replace("-", "").take(20)}"
        val convRef = db.collection("conversations").document(convId)
        val myMemberRef = convRef.collection("members").document(myUid)
        val otherMemberRef = convRef.collection("members").document(otherProfile.uid)

        val batch = db.batch()
        batch.set(
            convRef,
            mapOf(
                "id" to convId,
                "type" to ConversationType.PRIVATE.firestoreValue,
                "title" to otherProfile.displayName.take(100),
                "photoUrl" to otherProfile.photoUrl.take(500),
                "createdBy" to myUid,
                "memberCount" to 2,
                "lastMessagePreview" to "Nouvelle discussion",
                "lastMessageAt" to FieldValue.serverTimestamp(),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.set(
            myMemberRef,
            mapOf(
                "userId" to myUid,
                "conversationId" to convId,
                "role" to "admin",
                "joinedAt" to FieldValue.serverTimestamp(),
                "muted" to false
            )
        )
        batch.set(
            otherMemberRef,
            mapOf(
                "userId" to otherProfile.uid,
                "conversationId" to convId,
                "role" to "member",
                "joinedAt" to FieldValue.serverTimestamp(),
                "muted" to false
            )
        )
        batch.commit().await()
        convId
    }

    suspend fun sendTextMessage(
        conversationId: String,
        senderId: String,
        senderName: String,
        rawText: String,
        replyToMessageId: String,
        conversationType: ConversationType,
        recipientIds: List<String>
    ): Result<Unit> = runCatching {
        val cleanText = rawText.trim()
        require(cleanText.isNotEmpty() && cleanText.length <= 2000) {
            "Le message doit contenir entre 1 et 2000 caractères."
        }

        val messageId = "msg_${UUID.randomUUID().toString().replace("-", "").take(20)}"
        val now = System.currentTimeMillis()
        val optimistic = CachedMessageEntity(
            id = messageId,
            conversationId = conversationId,
            senderId = senderId,
            type = MessageType.TEXT.firestoreValue,
            text = cleanText,
            mediaStoragePath = "",
            mediaUrl = "",
            localMediaPath = "",
            mediaDurationSec = 0,
            mediaSizeBytes = 0L,
            replyToMessageId = replyToMessageId.take(128),
            status = MessageStatus.SENT.firestoreValue,
            syncState = SyncState.PENDING_UPLOAD.name,
            createdAtEpochMs = now
        )
        messagingCacheDao.upsertMessage(optimistic)

        val preview = buildMessagePreview(MessageType.TEXT, cleanText, 0)
        val commitResult = runCatching {
            commitMessageBatch(
                messageId = messageId,
                conversationId = conversationId,
                senderId = senderId,
                senderName = senderName,
                type = MessageType.TEXT,
                text = cleanText,
                mediaStoragePath = "",
                mediaUrl = "",
                mediaDurationSec = 0,
                mediaSizeBytes = 0L,
                replyToMessageId = replyToMessageId,
                preview = preview,
                conversationType = conversationType,
                recipientIds = recipientIds
            )
        }

        if (commitResult.isSuccess) {
            messagingCacheDao.updateSyncState(
                messageId = messageId,
                syncState = SyncState.SYNCED.name,
                status = MessageStatus.SENT.firestoreValue,
                mediaUrl = "",
                mediaStoragePath = ""
            )
        } else {
            OfflineSyncWorker.scheduleWhenConnected(appContext)
            throw commitResult.exceptionOrNull()!!
        }
    }

    suspend fun sendLocalMediaMessage(
        conversationId: String,
        senderId: String,
        senderName: String,
        type: MessageType,
        localFile: File,
        mimeType: String,
        durationSec: Int,
        caption: String,
        replyToMessageId: String,
        conversationType: ConversationType,
        recipientIds: List<String>
    ): Result<Unit> = runCatching {
        require(type == MessageType.IMAGE || type == MessageType.VOICE) { "Type média non pris en charge." }
        require(localFile.exists() && localFile.length() > 0L) { "Fichier média local manquant." }

        val messageId = "msg_${UUID.randomUUID().toString().replace("-", "").take(20)}"
        val now = System.currentTimeMillis()
        val sizeBytes = localFile.length()

        mediaCacheDao.upsert(
            CachedMediaEntity(
                mediaId = messageId,
                ownerId = senderId,
                storageTier = "CLOUD_PERMANENT",
                remoteUrl = "",
                remoteStoragePath = "",
                localFilePath = localFile.absolutePath,
                mimeType = mimeType,
                sizeBytes = sizeBytes,
                downloadProgress = 100,
                isAvailableOffline = true,
                isPinned = false,
                createdAtEpochMs = now,
                expiresAtEpochMs = null,
                lastAccessedAtEpochMs = now
            )
        )

        val cleanCaption = caption.trim().take(2000)
        val clampedDuration = durationSec.coerceIn(0, 300)
        messagingCacheDao.upsertMessage(
            CachedMessageEntity(
                id = messageId,
                conversationId = conversationId,
                senderId = senderId,
                type = type.firestoreValue,
                text = cleanCaption,
                mediaStoragePath = "",
                mediaUrl = "",
                localMediaPath = localFile.absolutePath,
                mediaDurationSec = clampedDuration,
                mediaSizeBytes = sizeBytes,
                replyToMessageId = replyToMessageId.take(128),
                status = MessageStatus.SENT.firestoreValue,
                syncState = SyncState.PENDING_UPLOAD.name,
                createdAtEpochMs = now
            )
        )

        pendingUploadDao.enqueue(
            PendingUploadEntity(
                uploadId = "up_$messageId",
                targetCollection = "conversations/$conversationId/messages",
                parentId = conversationId,
                targetDocId = messageId,
                localFilePath = localFile.absolutePath,
                mimeType = mimeType,
                sizeBytes = sizeBytes,
                attemptCount = 0,
                status = "PENDING",
                lastError = null,
                createdAtEpochMs = now
            )
        )

        val uploaded = MediaUploadService.uploadConversationMedia(
            conversationId = conversationId,
            senderId = senderId,
            messageId = messageId,
            localFile = localFile,
            mimeType = mimeType
        )

        if (uploaded.isFailure) {
            val err = uploaded.exceptionOrNull()
            OfflineSyncWorker.scheduleWhenConnected(appContext)
            throw IllegalStateException(
                "Média enregistré localement (envoi en attente : vérifiez le réseau ou l'activation de Firebase Storage dans votre console). Détail : ${err?.localizedMessage ?: ""}"
            )
        }

        val mediaResult = uploaded.getOrThrow()
        val preview = buildMessagePreview(type, cleanCaption, clampedDuration)
        commitMessageBatch(
            messageId = messageId,
            conversationId = conversationId,
            senderId = senderId,
            senderName = senderName,
            type = type,
            text = cleanCaption,
            mediaStoragePath = mediaResult.storagePath,
            mediaUrl = mediaResult.downloadUrl,
            mediaDurationSec = clampedDuration,
            mediaSizeBytes = mediaResult.sizeBytes,
            replyToMessageId = replyToMessageId,
            preview = preview,
            conversationType = conversationType,
            recipientIds = recipientIds
        )

        messagingCacheDao.updateSyncState(
            messageId = messageId,
            syncState = SyncState.SYNCED.name,
            status = MessageStatus.SENT.firestoreValue,
            mediaUrl = mediaResult.downloadUrl,
            mediaStoragePath = mediaResult.storagePath
        )
        pendingUploadDao.remove("up_$messageId")
    }

    suspend fun deleteMessage(conversationId: String, messageId: String): Result<Unit> = runCatching {
        check(FirebaseProvider.isConfigured) { "Firebase non configuré." }
        FirebaseProvider.firestore()
            .collection("conversations")
            .document(conversationId)
            .collection("messages")
            .document(messageId)
            .update(
                mapOf(
                    "status" to MessageStatus.DELETED.firestoreValue,
                    "text" to "Message supprimé",
                    "mediaUrl" to "",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            .await()
        Unit
    }

    suspend fun markConversationRead(
        conversationId: String,
        myUid: String,
        messages: List<ChatMessage>
    ) {
        if (!FirebaseProvider.isConfigured) return
        runCatching {
            val db = FirebaseProvider.firestore()
            val batch = db.batch()
            val memberRef = db.collection("conversations")
                .document(conversationId)
                .collection("members")
                .document(myUid)

            batch.update(memberRef, mapOf("lastReadAt" to FieldValue.serverTimestamp()))

            messages
                .filter {
                    it.senderId != myUid &&
                        it.syncState == SyncState.SYNCED &&
                        (it.status == MessageStatus.SENT || it.status == MessageStatus.DELIVERED)
                }
                .takeLast(15)
                .forEach { msg ->
                    val msgRef = db.collection("conversations")
                        .document(conversationId)
                        .collection("messages")
                        .document(msg.id)
                    batch.update(
                        msgRef,
                        mapOf(
                            "status" to MessageStatus.READ.firestoreValue,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            batch.commit().await()
        }
    }

    suspend fun toggleMute(conversationId: String, myUid: String, muted: Boolean): Result<Unit> =
        runCatching {
            FirebaseProvider.firestore()
                .collection("conversations")
                .document(conversationId)
                .collection("members")
                .document(myUid)
                .update(mapOf("muted" to muted))
                .await()
            Unit
        }

    suspend fun toggleMessageReaction(
        conversationId: String,
        messageId: String,
        userId: String,
        emoji: String
    ): Result<Unit> = runCatching {
        val db = FirebaseProvider.firestore()
        val reactionId = "message_${messageId}_${userId}"
        val ref = db.collection("reactions").document(reactionId)
        val snap = ref.get().await()
        if (snap.exists() && snap.getString("emoji") == emoji) {
            ref.delete().await()
        } else {
            if (snap.exists()) ref.delete().await()
            ref.set(
                mapOf(
                    "id" to reactionId,
                    "targetType" to "message",
                    "targetId" to messageId,
                    "parentId" to conversationId,
                    "userId" to userId,
                    "emoji" to emoji.take(16),
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        Unit
    }

    private suspend fun commitMessageBatch(
        messageId: String,
        conversationId: String,
        senderId: String,
        senderName: String,
        type: MessageType,
        text: String,
        mediaStoragePath: String,
        mediaUrl: String,
        mediaDurationSec: Int,
        mediaSizeBytes: Long,
        replyToMessageId: String,
        preview: String,
        conversationType: ConversationType,
        recipientIds: List<String>
    ) {
        val db = FirebaseProvider.firestore()
        val convRef = db.collection("conversations").document(conversationId)
        val msgRef = convRef.collection("messages").document(messageId)

        val msgPayload = hashMapOf<String, Any>(
            "id" to messageId,
            "conversationId" to conversationId,
            "senderId" to senderId,
            "type" to type.firestoreValue,
            "status" to MessageStatus.SENT.firestoreValue,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (text.isNotBlank()) msgPayload["text"] = text.take(2000)
        if (mediaStoragePath.isNotBlank()) msgPayload["mediaStoragePath"] = mediaStoragePath.take(400)
        if (mediaUrl.isNotBlank()) msgPayload["mediaUrl"] = mediaUrl.take(500)
        if (mediaDurationSec > 0) msgPayload["mediaDurationSec"] = mediaDurationSec.coerceIn(0, 300)
        if (mediaSizeBytes > 0L) msgPayload["mediaSizeBytes"] = mediaSizeBytes.coerceIn(0L, 26_214_400L)
        if (replyToMessageId.isNotBlank()) msgPayload["replyToMessageId"] = replyToMessageId.take(128)

        val batch = db.batch()
        batch.set(msgRef, msgPayload)
        batch.update(
            convRef,
            mapOf(
                "lastMessagePreview" to preview.take(200),
                "lastMessageAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )

        val notifType = if (conversationType == ConversationType.PRIVATE) "private_message" else "group_message"
        recipientIds
            .filter { it != senderId }
            .distinct()
            .take(10)
            .forEach { recipientUid ->
                val notifId = "notif_${UUID.randomUUID().toString().replace("-", "").take(20)}"
                val notifRef = db.collection("notifications").document(notifId)
                batch.set(
                    notifRef,
                    mapOf(
                        "id" to notifId,
                        "recipientId" to recipientUid,
                        "actorId" to senderId,
                        "type" to notifType,
                        "title" to "Nouveau message de ${senderName.take(40)}",
                        "body" to preview.take(250),
                        "targetType" to "conversation",
                        "targetId" to conversationId,
                        "isRead" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }

        batch.commit().await()
    }

    companion object {
        fun buildMessagePreview(type: MessageType, text: String, durationSec: Int): String =
            when (type) {
                MessageType.IMAGE -> if (text.isNotBlank()) "Photo : ${text.take(180)}" else "Photo partagée"
                MessageType.VOICE -> "Message vocal (${durationSec.coerceIn(1, 300)}s)"
                MessageType.VIDEO -> "Vidéo partagée"
                MessageType.SYSTEM -> text.take(200).ifBlank { "Info groupe" }
                MessageType.TEXT -> text.trim().take(200)
            }

        fun sortConversations(items: List<ConversationSummary>): List<ConversationSummary> =
            items.sortedByDescending { maxOf(it.lastMessageAtEpochMs, it.updatedAtEpochMs) }
    }
}
