package re.alon.sorties.data.repository

import android.content.Context
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.tasks.await
import re.alon.sorties.data.local.MediaCacheManager
import re.alon.sorties.data.remote.FirebaseProvider
import re.alon.sorties.data.remote.MediaUploadService
import re.alon.sorties.domain.model.CommentItem
import re.alon.sorties.domain.model.PostItem
import re.alon.sorties.domain.model.ReactionItem
import re.alon.sorties.domain.model.StoryItem
import re.alon.sorties.domain.model.StoryViewItem
import java.io.File
import java.util.Date
import java.util.UUID

class FeedRepository(
    private val appContext: Context,
    private val mediaCacheManager: MediaCacheManager
) {
    // -------------------------------------------------------------------------
    // Stories (Strict 24h Ephemeral Window)
    // -------------------------------------------------------------------------

    fun observeActiveStories(limit: Long = 50L): Flow<List<StoryItem>> {
        if (!FirebaseProvider.isConfigured) return flowOf(emptyList())
        return callbackFlow {
            // Slight buffer ahead of local clock prevents edge mismatches with server request.time.
            val threshold = Timestamp(Date(System.currentTimeMillis() + 5_000L))
            val reg = FirebaseProvider.firestore()
                .collection("stories")
                .whereEqualTo("status", "active")
                .whereGreaterThan("expiresAt", threshold)
                .orderBy("expiresAt", Query.Direction.ASCENDING)
                .limit(limit)
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    val now = System.currentTimeMillis()
                    val list = snap?.documents
                        ?.mapNotNull { it.toStoryItem() }
                        ?.filter { !it.isExpiredAt(now) }
                        ?.sortedByDescending { it.createdAtEpochMs }
                        ?: emptyList()
                    trySend(list)
                }
            awaitClose { reg.remove() }
        }
    }

    suspend fun createStory(
        authorId: String,
        localFile: File?,
        externalImageUrl: String,
        caption: String,
        emojis: List<String>,
        approximateCommune: String,
        activityId: String
    ): Result<StoryItem> = runCatching {
        check(FirebaseProvider.isConfigured) { "Firebase non configuré." }
        val storyId = "story_${UUID.randomUUID().toString().replace("-", "").take(20)}"
        val nowMs = System.currentTimeMillis()
        val expiresMs = nowMs + TWENTY_FOUR_HOURS_MS

        var finalUrl = externalImageUrl.trim()
        var finalStoragePath = "external_https/$storyId"
        var sizeBytes = 0L
        var localPath = ""

        if (localFile != null && localFile.exists()) {
            val upload = MediaUploadService.uploadStoryMedia(
                userId = authorId,
                storyId = storyId,
                localFile = localFile,
                mimeType = "image/jpeg"
            )
            if (upload.isFailure) {
                val errMsg = upload.exceptionOrNull()?.localizedMessage ?: ""
                if (finalUrl.isBlank()) {
                    throw IllegalStateException(
                        "Envoi photo impossible (Firebase Storage non activé ou réseau indisponible). Vous pouvez aussi renseigner une URL HTTPS d'image. Détail : $errMsg"
                    )
                }
            } else {
                val res = upload.getOrThrow()
                finalUrl = res.downloadUrl
                finalStoragePath = res.storagePath
                sizeBytes = res.sizeBytes
                localPath = localFile.absolutePath
            }
        }

        require(finalUrl.startsWith("https://") && finalUrl.length <= 500) {
            "Sélectionnez une photo ou fournissez une URL d'image HTTPS valide (500 caractères max)."
        }

        val cleanEmojis = emojis.map { it.trim() }.filter { it.isNotEmpty() && it.length <= 80 }.distinct().take(10)
        val cleanCaption = caption.trim().take(300)
        val cleanCommune = approximateCommune.trim().take(60)
        val cleanActivityId = activityId.trim().take(128)

        val payload = hashMapOf<String, Any>(
            "id" to storyId,
            "authorId" to authorId,
            "mediaType" to "image",
            "mediaUrl" to finalUrl,
            "storagePath" to finalStoragePath.take(400),
            "emojis" to cleanEmojis,
            "status" to "active",
            "viewsCount" to 0,
            "createdAt" to FieldValue.serverTimestamp(),
            "expiresAt" to Timestamp(Date(expiresMs))
        )
        if (cleanCaption.isNotEmpty()) payload["caption"] = cleanCaption
        if (cleanCommune.isNotEmpty()) payload["approximateCommune"] = cleanCommune
        if (cleanActivityId.isNotEmpty()) payload["activityId"] = cleanActivityId

        FirebaseProvider.firestore()
            .collection("stories")
            .document(storyId)
            .set(payload)
            .await()

        mediaCacheManager.registerTemporaryStoryMedia(
            storyId = storyId,
            ownerId = authorId,
            remoteUrl = finalUrl,
            remoteStoragePath = finalStoragePath,
            localFilePath = localPath,
            mimeType = "image/jpeg",
            sizeBytes = sizeBytes,
            createdAtEpochMs = nowMs,
            expiresAtEpochMs = expiresMs
        )

        StoryItem(
            id = storyId,
            authorId = authorId,
            mediaType = "image",
            mediaUrl = finalUrl,
            storagePath = finalStoragePath,
            caption = cleanCaption,
            emojis = cleanEmojis,
            approximateCommune = cleanCommune,
            activityId = cleanActivityId,
            createdAtEpochMs = nowMs,
            expiresAtEpochMs = expiresMs,
            viewsCount = 0,
            status = "active"
        )
    }

    suspend fun markStoryViewed(story: StoryItem, viewerUid: String): Result<Boolean> = runCatching {
        if (!FirebaseProvider.isConfigured) return@runCatching false
        if (story.authorId == viewerUid) return@runCatching false
        if (story.isExpiredAt(System.currentTimeMillis())) return@runCatching false

        val db = FirebaseProvider.firestore()
        val storyRef = db.collection("stories").document(story.id)
        val viewRef = storyRef.collection("views").document(viewerUid)
        val existingView = viewRef.get().await()
        if (existingView.exists()) return@runCatching false

        val batch = db.batch()
        batch.set(
            viewRef,
            mapOf(
                "viewerId" to viewerUid,
                "storyId" to story.id,
                "viewedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.update(storyRef, mapOf("viewsCount" to FieldValue.increment(1)))
        batch.commit().await()
        true
    }

    suspend fun fetchStoryViewers(storyId: String): Result<List<StoryViewItem>> = runCatching {
        check(FirebaseProvider.isConfigured) { "Firebase non configuré." }
        val snap = FirebaseProvider.firestore()
            .collection("stories")
            .document(storyId)
            .collection("views")
            .get()
            .await()

        snap.documents.mapNotNull { doc ->
            val vid = doc.getString("viewerId") ?: doc.id
            StoryViewItem(
                viewerId = vid,
                storyId = doc.getString("storyId") ?: storyId,
                viewedAtEpochMs = doc.getTimestamp("viewedAt")?.toDate()?.time ?: 0L
            )
        }.sortedByDescending { it.viewedAtEpochMs }
    }

    suspend fun reactToStory(
        story: StoryItem,
        userId: String,
        emoji: String
    ): Result<Unit> = runCatching {
        check(FirebaseProvider.isConfigured) { "Firebase non configuré." }
        val cleanEmoji = emoji.trim().take(16)
        require(cleanEmoji.isNotEmpty()) { "Emoji invalide." }
        val db = FirebaseProvider.firestore()
        val reactionId = "story_${story.id}_${userId}"
        val ref = db.collection("reactions").document(reactionId)
        val snap = ref.get().await()
        if (snap.exists() && snap.getString("emoji") == cleanEmoji) {
            ref.delete().await()
        } else {
            if (snap.exists()) ref.delete().await()
            ref.set(
                mapOf(
                    "id" to reactionId,
                    "targetType" to "story",
                    "targetId" to story.id,
                    "userId" to userId,
                    "emoji" to cleanEmoji,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            ).await()
        }
        Unit
    }

    fun observeStoryReactions(storyId: String): Flow<List<ReactionItem>> {
        if (!FirebaseProvider.isConfigured) return flowOf(emptyList())
        return callbackFlow {
            val reg = FirebaseProvider.firestore()
                .collection("reactions")
                .whereEqualTo("targetType", "story")
                .whereEqualTo("targetId", storyId)
                .limit(100)
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    trySend(snap?.documents?.mapNotNull { it.toReactionItem() } ?: emptyList())
                }
            awaitClose { reg.remove() }
        }
    }

    suspend fun deleteStory(storyId: String): Result<Unit> = runCatching {
        check(FirebaseProvider.isConfigured) { "Firebase non configuré." }
        FirebaseProvider.firestore()
            .collection("stories")
            .document(storyId)
            .update(mapOf("status" to "deleted"))
            .await()
        Unit
    }

    suspend fun purgeExpiredLocalStories(): Int = mediaCacheManager.purgeExpiredStories()

    // -------------------------------------------------------------------------
    // Posts / Souvenirs Permanents, Likes & Commentaires
    // -------------------------------------------------------------------------

    fun observeFeedPosts(limit: Long = 50L): Flow<List<PostItem>> {
        if (!FirebaseProvider.isConfigured) return flowOf(emptyList())
        return callbackFlow {
            val reg = FirebaseProvider.firestore()
                .collection("posts")
                .whereEqualTo("status", "active")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(limit)
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    trySend(snap?.documents?.mapNotNull { it.toPostItem() } ?: emptyList())
                }
            awaitClose { reg.remove() }
        }
    }

    fun observeUserPosts(authorId: String, limit: Long = 30L): Flow<List<PostItem>> {
        if (!FirebaseProvider.isConfigured) return flowOf(emptyList())
        return callbackFlow {
            val reg = FirebaseProvider.firestore()
                .collection("posts")
                .whereEqualTo("authorId", authorId)
                .whereEqualTo("status", "active")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(limit)
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    trySend(snap?.documents?.mapNotNull { it.toPostItem() } ?: emptyList())
                }
            awaitClose { reg.remove() }
        }
    }

    fun observeMyLikedPostIds(uid: String): Flow<Set<String>> {
        if (!FirebaseProvider.isConfigured) return flowOf(emptySet())
        return callbackFlow {
            val reg = FirebaseProvider.firestore()
                .collection("reactions")
                .whereEqualTo("targetType", "post")
                .whereEqualTo("userId", uid)
                .limit(200)
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        trySend(emptySet())
                        return@addSnapshotListener
                    }
                    val ids = snap?.documents
                        ?.mapNotNull { it.getString("targetId") }
                        ?.toSet()
                        ?: emptySet()
                    trySend(ids)
                }
            awaitClose { reg.remove() }
        }
    }

    suspend fun createPost(
        authorId: String,
        description: String,
        localPhotoFiles: List<File>,
        externalPhotoUrl: String,
        commune: String,
        activityId: String
    ): Result<PostItem> = runCatching {
        check(FirebaseProvider.isConfigured) { "Firebase non configuré." }
        val cleanDesc = description.trim().take(2000)
        val cleanExternalUrl = externalPhotoUrl.trim()
        require(cleanDesc.isNotEmpty() || localPhotoFiles.isNotEmpty() || cleanExternalUrl.isNotEmpty()) {
            "Ajoutez un texte souvenir ou une photo avant de publier."
        }

        val postId = "post_${UUID.randomUUID().toString().replace("-", "").take(20)}"
        val nowMs = System.currentTimeMillis()
        val finalUrls = mutableListOf<String>()
        val finalTypes = mutableListOf<String>()

        localPhotoFiles.take(4).forEachIndexed { index, file ->
            if (file.exists() && file.length() > 0L) {
                val upload = MediaUploadService.uploadPostMedia(
                    userId = authorId,
                    postId = postId,
                    mediaIndex = index,
                    localFile = file,
                    mimeType = "image/jpeg"
                )
                if (upload.isFailure) {
                    val errMsg = upload.exceptionOrNull()?.localizedMessage ?: ""
                    throw IllegalStateException(
                        "Envoi photo impossible (Firebase Storage non activé ou réseau indisponible). Publiez sans photo ou utilisez une URL HTTPS. Détail : $errMsg"
                    )
                }
                val res = upload.getOrThrow()
                finalUrls += res.downloadUrl
                finalTypes += "image"
                mediaCacheManager.registerPermanentMedia(
                    mediaId = "${postId}_$index",
                    ownerId = authorId,
                    remoteUrl = res.downloadUrl,
                    remoteStoragePath = res.storagePath,
                    localFilePath = file.absolutePath,
                    mimeType = "image/jpeg",
                    sizeBytes = res.sizeBytes,
                    createdAtEpochMs = nowMs
                )
            }
        }

        if (cleanExternalUrl.isNotEmpty()) {
            require(cleanExternalUrl.startsWith("https://") && cleanExternalUrl.length <= 500) {
                "L'URL de l'image doit commencer par https:// et faire 500 caractères max."
            }
            if (finalUrls.size < 10) {
                finalUrls += cleanExternalUrl
                finalTypes += "image"
            }
        }

        val cleanCommune = commune.trim().take(60)
        val cleanActivityId = activityId.trim().take(128)
        val payload = hashMapOf<String, Any>(
            "id" to postId,
            "authorId" to authorId,
            "mediaUrls" to finalUrls,
            "mediaTypes" to finalTypes,
            "likesCount" to 0,
            "commentsCount" to 0,
            "status" to "active",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )
        if (cleanDesc.isNotEmpty()) payload["description"] = cleanDesc
        if (cleanCommune.isNotEmpty()) payload["commune"] = cleanCommune
        if (cleanActivityId.isNotEmpty()) payload["activityId"] = cleanActivityId

        FirebaseProvider.firestore()
            .collection("posts")
            .document(postId)
            .set(payload)
            .await()

        PostItem(
            id = postId,
            authorId = authorId,
            description = cleanDesc,
            mediaUrls = finalUrls,
            mediaTypes = finalTypes,
            activityId = cleanActivityId,
            commune = cleanCommune,
            likesCount = 0,
            commentsCount = 0,
            status = "active",
            createdAtEpochMs = nowMs,
            updatedAtEpochMs = nowMs
        )
    }

    suspend fun togglePostLike(
        post: PostItem,
        userId: String,
        actorName: String
    ): Result<Boolean> = runCatching {
        check(FirebaseProvider.isConfigured) { "Firebase non configuré." }
        val db = FirebaseProvider.firestore()
        val reactionId = "post_${post.id}_${userId}"
        val reactionRef = db.collection("reactions").document(reactionId)
        val postRef = db.collection("posts").document(post.id)

        val existing = reactionRef.get().await()
        val batch = db.batch()
        val nowLiked: Boolean
        if (existing.exists()) {
            batch.delete(reactionRef)
            batch.update(
                postRef,
                mapOf(
                    "likesCount" to FieldValue.increment(-1),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            nowLiked = false
        } else {
            batch.set(
                reactionRef,
                mapOf(
                    "id" to reactionId,
                    "targetType" to "post",
                    "targetId" to post.id,
                    "userId" to userId,
                    "emoji" to "❤️",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            batch.update(
                postRef,
                mapOf(
                    "likesCount" to FieldValue.increment(1),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            if (post.authorId != userId) {
                val notifId = "notif_${UUID.randomUUID().toString().replace("-", "").take(20)}"
                batch.set(
                    db.collection("notifications").document(notifId),
                    mapOf(
                        "id" to notifId,
                        "recipientId" to post.authorId,
                        "actorId" to userId,
                        "type" to "reaction",
                        "title" to "${actorName.take(40)} a aimé votre souvenir",
                        "body" to post.description.ifBlank { "Publication photo" }.take(200),
                        "targetType" to "post",
                        "targetId" to post.id,
                        "isRead" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
            nowLiked = true
        }
        batch.commit().await()
        nowLiked
    }

    suspend fun deletePost(postId: String): Result<Unit> = runCatching {
        check(FirebaseProvider.isConfigured) { "Firebase non configuré." }
        FirebaseProvider.firestore()
            .collection("posts")
            .document(postId)
            .update(
                mapOf(
                    "status" to "deleted",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            .await()
        Unit
    }

    fun observeComments(postId: String, limit: Long = 100L): Flow<List<CommentItem>> {
        if (!FirebaseProvider.isConfigured) return flowOf(emptyList())
        return callbackFlow {
            val reg = FirebaseProvider.firestore()
                .collection("comments")
                .whereEqualTo("postId", postId)
                .whereEqualTo("status", "active")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .limit(limit)
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    trySend(snap?.documents?.mapNotNull { it.toCommentItem() } ?: emptyList())
                }
            awaitClose { reg.remove() }
        }
    }

    suspend fun addComment(
        post: PostItem,
        authorId: String,
        authorName: String,
        rawText: String
    ): Result<CommentItem> = runCatching {
        check(FirebaseProvider.isConfigured) { "Firebase non configuré." }
        val cleanText = rawText.trim()
        require(cleanText.isNotEmpty() && cleanText.length <= 800) {
            "Le commentaire doit contenir entre 1 et 800 caractères."
        }

        val db = FirebaseProvider.firestore()
        val commentId = "com_${UUID.randomUUID().toString().replace("-", "").take(20)}"
        val commentRef = db.collection("comments").document(commentId)
        val postRef = db.collection("posts").document(post.id)

        val batch = db.batch()
        batch.set(
            commentRef,
            mapOf(
                "id" to commentId,
                "postId" to post.id,
                "authorId" to authorId,
                "text" to cleanText,
                "status" to "active",
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        batch.update(
            postRef,
            mapOf(
                "commentsCount" to FieldValue.increment(1),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        if (post.authorId != authorId) {
            val notifId = "notif_${UUID.randomUUID().toString().replace("-", "").take(20)}"
            batch.set(
                db.collection("notifications").document(notifId),
                mapOf(
                    "id" to notifId,
                    "recipientId" to post.authorId,
                    "actorId" to authorId,
                    "type" to "comment",
                    "title" to "${authorName.take(40)} a commenté",
                    "body" to cleanText.take(250),
                    "targetType" to "post",
                    "targetId" to post.id,
                    "isRead" to false,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
        }
        batch.commit().await()

        CommentItem(
            id = commentId,
            postId = post.id,
            authorId = authorId,
            text = cleanText,
            status = "active",
            createdAtEpochMs = System.currentTimeMillis()
        )
    }

    suspend fun deleteComment(postId: String, commentId: String): Result<Unit> = runCatching {
        check(FirebaseProvider.isConfigured) { "Firebase non configuré." }
        val db = FirebaseProvider.firestore()
        val batch = db.batch()
        batch.update(
            db.collection("comments").document(commentId),
            mapOf("status" to "deleted")
        )
        batch.update(
            db.collection("posts").document(postId),
            mapOf(
                "commentsCount" to FieldValue.increment(-1),
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
        Unit
    }

    private fun DocumentSnapshot.toStoryItem(): StoryItem? {
        val authorId = getString("authorId") ?: return null
        val createdMs = getTimestamp("createdAt")?.toDate()?.time ?: return null
        val expiresMs = getTimestamp("expiresAt")?.toDate()?.time ?: return null
        val rawEmojis = (get("emojis") as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
        return StoryItem(
            id = getString("id") ?: id,
            authorId = authorId,
            mediaType = getString("mediaType") ?: "image",
            mediaUrl = getString("mediaUrl") ?: return null,
            storagePath = getString("storagePath") ?: "",
            caption = getString("caption") ?: "",
            emojis = rawEmojis,
            approximateCommune = getString("approximateCommune") ?: "",
            activityId = getString("activityId") ?: "",
            createdAtEpochMs = createdMs,
            expiresAtEpochMs = expiresMs,
            viewsCount = (getLong("viewsCount") ?: 0L).toInt(),
            status = getString("status") ?: "active"
        )
    }

    private fun DocumentSnapshot.toPostItem(): PostItem? {
        val authorId = getString("authorId") ?: return null
        val urls = (get("mediaUrls") as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
        val types = (get("mediaTypes") as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
        return PostItem(
            id = getString("id") ?: id,
            authorId = authorId,
            description = getString("description") ?: "",
            mediaUrls = urls,
            mediaTypes = types,
            activityId = getString("activityId") ?: "",
            commune = getString("commune") ?: "",
            likesCount = (getLong("likesCount") ?: 0L).toInt(),
            commentsCount = (getLong("commentsCount") ?: 0L).toInt(),
            status = getString("status") ?: "active",
            createdAtEpochMs = getTimestamp("createdAt")?.toDate()?.time ?: 0L,
            updatedAtEpochMs = getTimestamp("updatedAt")?.toDate()?.time ?: 0L
        )
    }

    private fun DocumentSnapshot.toCommentItem(): CommentItem? {
        val authorId = getString("authorId") ?: return null
        val postId = getString("postId") ?: return null
        return CommentItem(
            id = getString("id") ?: id,
            postId = postId,
            authorId = authorId,
            text = getString("text") ?: return null,
            status = getString("status") ?: "active",
            createdAtEpochMs = getTimestamp("createdAt")?.toDate()?.time ?: 0L
        )
    }

    private fun DocumentSnapshot.toReactionItem(): ReactionItem? {
        val uid = getString("userId") ?: return null
        val targetId = getString("targetId") ?: return null
        val emoji = getString("emoji") ?: return null
        return ReactionItem(
            id = getString("id") ?: id,
            targetType = getString("targetType") ?: "post",
            targetId = targetId,
            parentId = getString("parentId") ?: "",
            userId = uid,
            emoji = emoji,
            createdAtEpochMs = getTimestamp("createdAt")?.toDate()?.time ?: 0L
        )
    }

    companion object {
        const val TWENTY_FOUR_HOURS_MS: Long = 24L * 60L * 60L * 1000L

        fun filterVisiblePosts(
            posts: List<PostItem>,
            blockedUserIds: Set<String>
        ): List<PostItem> = posts.filter { post ->
            post.status == "active" && !blockedUserIds.contains(post.authorId)
        }

        fun filterActiveStories(
            stories: List<StoryItem>,
            blockedUserIds: Set<String>,
            nowEpochMs: Long = System.currentTimeMillis()
        ): List<StoryItem> = stories.filter { story ->
            !story.isExpiredAt(nowEpochMs) && !blockedUserIds.contains(story.authorId)
        }
    }
}
