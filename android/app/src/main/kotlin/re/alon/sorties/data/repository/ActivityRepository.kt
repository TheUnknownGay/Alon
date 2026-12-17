package re.alon.sorties.data.repository

import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import re.alon.sorties.data.local.ActivityCacheDao
import re.alon.sorties.data.local.CachedActivityEntity
import re.alon.sorties.data.remote.FirebaseProvider
import re.alon.sorties.domain.model.ActivityCategory
import re.alon.sorties.domain.model.ActivityFilter
import re.alon.sorties.domain.model.ActivityOuting
import re.alon.sorties.domain.model.ActivityParticipant
import re.alon.sorties.domain.model.ActivityStatus
import re.alon.sorties.domain.model.BudgetFilterOption
import re.alon.sorties.domain.model.DateFilterOption
import re.alon.sorties.domain.model.InputSanitizers
import re.alon.sorties.domain.model.ParticipationStatus
import java.util.Calendar
import java.util.Date
import java.util.UUID

data class ActivityDraft(
    val title: String,
    val description: String,
    val category: ActivityCategory,
    val coverImageUrl: String,
    val startTimeEpochMs: Long,
    val endTimeEpochMs: Long,
    val commune: String,
    val meetingPlace: String,
    val latitude: Double,
    val longitude: Double,
    val maxParticipants: Int,
    val estimatedBudgetEur: Double,
    val additionalInfo: String,
    val conditions: String
)

class ActivityRepository(
    private val activityCacheDao: ActivityCacheDao
) {
    fun observeCachedActivities(limit: Int = 50): Flow<List<ActivityOuting>> =
        activityCacheDao.observeActivities(limit).map { entities ->
            entities.map { entity ->
                ActivityOuting(
                    id = entity.id,
                    organizerId = entity.organizerId,
                    title = entity.title,
                    description = entity.description,
                    category = ActivityCategory.fromFirestore(entity.category),
                    coverImageUrl = entity.coverImageUrl,
                    startTimeEpochMs = entity.startTimeEpochMs,
                    endTimeEpochMs = entity.endTimeEpochMs,
                    commune = entity.commune,
                    meetingPlace = entity.meetingPlace,
                    latitude = entity.latitude,
                    longitude = entity.longitude,
                    maxParticipants = entity.maxParticipants,
                    acceptedCount = entity.acceptedCount,
                    estimatedBudgetEur = entity.estimatedBudgetEur,
                    additionalInfo = entity.additionalInfo,
                    conditions = entity.conditions,
                    status = ActivityStatus.fromFirestore(entity.status),
                    conversationId = entity.conversationId
                )
            }
        }

    fun observeActivity(activityId: String): Flow<ActivityOuting?> {
        if (!FirebaseProvider.isConfigured) return flowOf(null)
        return callbackFlow {
            val reg = FirebaseProvider.firestore()
                .collection("activities")
                .document(activityId)
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        trySend(null)
                        return@addSnapshotListener
                    }
                    trySend(snap?.takeIf { it.exists() }?.toActivityOuting())
                }
            awaitClose { reg.remove() }
        }
    }

    suspend fun refreshPublishedActivities(limit: Long = 50L): Result<Int> = runCatching {
        check(FirebaseProvider.isConfigured) { "Firebase non configuré." }
        val snapshot = FirebaseProvider.firestore()
            .collection("activities")
            .whereIn(
                "status",
                listOf(
                    ActivityStatus.PUBLISHED.firestoreValue,
                    ActivityStatus.FULL.firestoreValue,
                    ActivityStatus.COMPLETED.firestoreValue
                )
            )
            .orderBy("startTime", Query.Direction.ASCENDING)
            .limit(limit)
            .get()
            .await()

        val now = System.currentTimeMillis()
        val entities = snapshot.documents.mapNotNull { doc ->
            val startMs = doc.getTimestamp("startTime")?.toDate()?.time ?: return@mapNotNull null
            val endMs = doc.getTimestamp("endTime")?.toDate()?.time ?: return@mapNotNull null
            CachedActivityEntity(
                id = doc.getString("id") ?: doc.id,
                organizerId = doc.getString("organizerId") ?: "",
                title = doc.getString("title") ?: "",
                description = doc.getString("description") ?: "",
                category = doc.getString("category") ?: ActivityCategory.AUTRES.firestoreValue,
                coverImageUrl = doc.getString("coverImageUrl") ?: "",
                startTimeEpochMs = startMs,
                endTimeEpochMs = endMs,
                commune = doc.getString("commune") ?: "",
                meetingPlace = doc.getString("meetingPlace") ?: "",
                latitude = doc.getDouble("latitude") ?: -21.1151,
                longitude = doc.getDouble("longitude") ?: 55.5364,
                maxParticipants = (doc.getLong("maxParticipants") ?: 2L).toInt(),
                acceptedCount = (doc.getLong("acceptedCount") ?: 1L).toInt(),
                estimatedBudgetEur = doc.getDouble("estimatedBudgetEur") ?: 0.0,
                additionalInfo = doc.getString("additionalInfo") ?: "",
                conditions = doc.getString("conditions") ?: "",
                status = doc.getString("status") ?: ActivityStatus.PUBLISHED.firestoreValue,
                conversationId = doc.getString("conversationId") ?: "",
                cachedAtEpochMs = now
            )
        }
        activityCacheDao.upsertAll(entities)
        entities.size
    }

    /**
     * Crée atomiquement la sortie + la conversation de groupe associée + le membre organisateur admin.
     */
    suspend fun createActivity(organizerId: String, draft: ActivityDraft): Result<String> = runCatching {
        check(FirebaseProvider.isConfigured) { "Firebase non configuré." }
        validateDraft(draft)

        val db = FirebaseProvider.firestore()
        val activityId = "act_${UUID.randomUUID().toString().replace("-", "").take(20)}"
        val conversationId = "conv_${UUID.randomUUID().toString().replace("-", "").take(20)}"

        val activityRef = db.collection("activities").document(activityId)
        val convRef = db.collection("conversations").document(conversationId)
        val memberRef = convRef.collection("members").document(organizerId)

        val activityData = hashMapOf(
            "id" to activityId,
            "organizerId" to organizerId,
            "title" to draft.title.trim(),
            "description" to draft.description.trim(),
            "category" to draft.category.firestoreValue,
            "coverImageUrl" to draft.coverImageUrl.trim().take(500),
            "startTime" to Timestamp(Date(draft.startTimeEpochMs)),
            "endTime" to Timestamp(Date(draft.endTimeEpochMs)),
            "commune" to draft.commune.trim(),
            "meetingPlace" to draft.meetingPlace.trim(),
            "latitude" to draft.latitude,
            "longitude" to draft.longitude,
            "maxParticipants" to draft.maxParticipants,
            "acceptedCount" to 1,
            "estimatedBudgetEur" to draft.estimatedBudgetEur,
            "additionalInfo" to draft.additionalInfo.trim().take(1000),
            "conditions" to draft.conditions.trim().take(500),
            "status" to ActivityStatus.PUBLISHED.firestoreValue,
            "conversationId" to conversationId,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        val conversationData = hashMapOf(
            "id" to conversationId,
            "type" to "activity_group",
            "activityId" to activityId,
            "title" to draft.title.trim().take(100),
            "photoUrl" to draft.coverImageUrl.trim().take(500),
            "createdBy" to organizerId,
            "memberCount" to 1,
            "lastMessagePreview" to "Groupe de sortie créé",
            "lastMessageAt" to FieldValue.serverTimestamp(),
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        val memberData = hashMapOf(
            "userId" to organizerId,
            "conversationId" to conversationId,
            "role" to "admin",
            "joinedAt" to FieldValue.serverTimestamp(),
            "muted" to false
        )

        val batch = db.batch()
        batch.set(convRef, conversationData)
        batch.set(memberRef, memberData)
        batch.set(activityRef, activityData)
        batch.commit().await()

        refreshPublishedActivities()
        activityId
    }

    suspend fun updateActivity(activityId: String, draft: ActivityDraft): Result<Unit> = runCatching {
        check(FirebaseProvider.isConfigured) { "Firebase non configuré." }
        validateDraft(draft)

        FirebaseProvider.firestore()
            .collection("activities")
            .document(activityId)
            .update(
                mapOf(
                    "title" to draft.title.trim(),
                    "description" to draft.description.trim(),
                    "category" to draft.category.firestoreValue,
                    "coverImageUrl" to draft.coverImageUrl.trim().take(500),
                    "startTime" to Timestamp(Date(draft.startTimeEpochMs)),
                    "endTime" to Timestamp(Date(draft.endTimeEpochMs)),
                    "commune" to draft.commune.trim(),
                    "meetingPlace" to draft.meetingPlace.trim(),
                    "latitude" to draft.latitude,
                    "longitude" to draft.longitude,
                    "maxParticipants" to draft.maxParticipants,
                    "estimatedBudgetEur" to draft.estimatedBudgetEur,
                    "additionalInfo" to draft.additionalInfo.trim().take(1000),
                    "conditions" to draft.conditions.trim().take(500),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            .await()
        refreshPublishedActivities()
        Unit
    }

    suspend fun cancelActivity(activityId: String): Result<Unit> = runCatching {
        check(FirebaseProvider.isConfigured) { "Firebase non configuré." }
        FirebaseProvider.firestore()
            .collection("activities")
            .document(activityId)
            .update(
                mapOf(
                    "status" to ActivityStatus.CANCELLED.firestoreValue,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            .await()
        refreshPublishedActivities()
        Unit
    }

    suspend fun completeActivity(
        activity: ActivityOuting,
        acceptedParticipantIds: List<String>
    ): Result<Unit> = runCatching {
        check(FirebaseProvider.isConfigured) { "Firebase non configuré." }
        val db = FirebaseProvider.firestore()
        val batch = db.batch()
        batch.update(
            db.collection("activities").document(activity.id),
            mapOf(
                "status" to ActivityStatus.COMPLETED.firestoreValue,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        acceptedParticipantIds
            .filter { it != activity.organizerId }
            .distinct()
            .take(50)
            .forEach { recipientId ->
                val notifId = "notif_${UUID.randomUUID().toString().replace("-", "").take(20)}"
                batch.set(
                    db.collection("notifications").document(notifId),
                    mapOf(
                        "id" to notifId,
                        "recipientId" to recipientId,
                        "actorId" to activity.organizerId,
                        "type" to "activity_updated",
                        "title" to "Sortie terminée : donnez votre avis",
                        "body" to "Évaluez \"${activity.title.take(60)}\" et son organisateur.",
                        "targetType" to "activity",
                        "targetId" to activity.id,
                        "isRead" to false,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                )
            }
        batch.commit().await()
        refreshPublishedActivities()
        Unit
    }

    fun observeParticipants(activityId: String): Flow<List<ActivityParticipant>> {
        if (!FirebaseProvider.isConfigured) return flowOf(emptyList())
        return callbackFlow {
            val reg = FirebaseProvider.firestore()
                .collection("activityParticipants")
                .whereEqualTo("activityId", activityId)
                .limit(100)
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    val list = snap?.documents?.mapNotNull { doc ->
                        ActivityParticipant(
                            id = doc.getString("id") ?: doc.id,
                            activityId = doc.getString("activityId") ?: activityId,
                            userId = doc.getString("userId") ?: return@mapNotNull null,
                            organizerId = doc.getString("organizerId") ?: "",
                            status = ParticipationStatus.fromFirestore(doc.getString("status") ?: "pending"),
                            requestNote = doc.getString("requestNote") ?: "",
                            requestedAtEpochMs = doc.getTimestamp("requestedAt")?.toDate()?.time ?: 0L
                        )
                    }?.sortedByDescending { it.requestedAtEpochMs } ?: emptyList()
                    trySend(list)
                }
            awaitClose { reg.remove() }
        }
    }

    suspend fun requestParticipation(
        activity: ActivityOuting,
        userId: String,
        note: String
    ): Result<Unit> = runCatching {
        require(activity.organizerId != userId) { "Vous êtes l'organisateur de cette sortie." }
        require(activity.status == ActivityStatus.PUBLISHED && activity.remainingSpots > 0) {
            "Cette sortie n'accepte plus de nouvelles demandes."
        }

        val db = FirebaseProvider.firestore()
        val partId = "${activity.id}_${userId}"
        val partRef = db.collection("activityParticipants").document(partId)
        val existingSnap = partRef.get().await()
        val notifId = "notif_${UUID.randomUUID().toString().replace("-", "").take(20)}"
        val notifRef = db.collection("notifications").document(notifId)

        val batch = db.batch()
        if (existingSnap.exists()) {
            val prevStatus = existingSnap.getString("status")
            require(prevStatus == ParticipationStatus.CANCELLED.firestoreValue) {
                "Une demande existe déjà pour cette sortie."
            }
            batch.update(
                partRef,
                mapOf(
                    "status" to ParticipationStatus.PENDING.firestoreValue,
                    "requestNote" to note.trim().take(300),
                    "requestedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        } else {
            batch.set(
                partRef,
                mapOf(
                    "id" to partId,
                    "activityId" to activity.id,
                    "userId" to userId,
                    "organizerId" to activity.organizerId,
                    "status" to ParticipationStatus.PENDING.firestoreValue,
                    "requestNote" to note.trim().take(300),
                    "requestedAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
        }
        batch.set(
            notifRef,
            mapOf(
                "id" to notifId,
                "recipientId" to activity.organizerId,
                "actorId" to userId,
                "type" to "join_request",
                "title" to "Nouvelle demande de participation",
                "body" to "Un membre souhaite rejoindre \"${activity.title.take(60)}\".",
                "targetType" to "activity",
                "targetId" to activity.id,
                "isRead" to false,
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
    }

    suspend fun acceptParticipant(
        activity: ActivityOuting,
        participant: ActivityParticipant
    ): Result<Unit> = runCatching {
        require(activity.acceptedCount < activity.maxParticipants) { "Sortie déjà complète." }
        val db = FirebaseProvider.firestore()
        val newCount = activity.acceptedCount + 1
        val newStatus = if (newCount >= activity.maxParticipants) {
            ActivityStatus.FULL.firestoreValue
        } else {
            ActivityStatus.PUBLISHED.firestoreValue
        }

        val partRef = db.collection("activityParticipants").document(participant.id)
        val actRef = db.collection("activities").document(activity.id)
        val convRef = db.collection("conversations").document(activity.conversationId)
        val memberRef = convRef.collection("members").document(participant.userId)
        val notifId = "notif_${UUID.randomUUID().toString().replace("-", "").take(20)}"
        val notifRef = db.collection("notifications").document(notifId)

        val batch = db.batch()
        batch.update(
            partRef,
            mapOf(
                "status" to ParticipationStatus.ACCEPTED.firestoreValue,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.update(
            actRef,
            mapOf(
                "acceptedCount" to newCount,
                "status" to newStatus,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.set(
            memberRef,
            mapOf(
                "userId" to participant.userId,
                "conversationId" to activity.conversationId,
                "role" to "member",
                "joinedAt" to FieldValue.serverTimestamp(),
                "muted" to false
            )
        )
        batch.update(
            convRef,
            mapOf(
                "memberCount" to newCount,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.set(
            notifRef,
            mapOf(
                "id" to notifId,
                "recipientId" to participant.userId,
                "actorId" to activity.organizerId,
                "type" to "request_accepted",
                "title" to "Demande acceptée !",
                "body" to "Vous participez désormais à \"${activity.title.take(60)}\".",
                "targetType" to "activity",
                "targetId" to activity.id,
                "isRead" to false,
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
    }

    suspend fun rejectParticipant(
        activity: ActivityOuting,
        participant: ActivityParticipant
    ): Result<Unit> = runCatching {
        val db = FirebaseProvider.firestore()
        val partRef = db.collection("activityParticipants").document(participant.id)
        val notifId = "notif_${UUID.randomUUID().toString().replace("-", "").take(20)}"
        val notifRef = db.collection("notifications").document(notifId)

        val batch = db.batch()
        batch.update(
            partRef,
            mapOf(
                "status" to ParticipationStatus.REJECTED.firestoreValue,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.set(
            notifRef,
            mapOf(
                "id" to notifId,
                "recipientId" to participant.userId,
                "actorId" to activity.organizerId,
                "type" to "request_rejected",
                "title" to "Demande non retenue",
                "body" to "Votre demande pour \"${activity.title.take(60)}\" n'a pas été retenue.",
                "targetType" to "activity",
                "targetId" to activity.id,
                "isRead" to false,
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
    }

    suspend fun cancelParticipation(
        activity: ActivityOuting,
        participant: ActivityParticipant
    ): Result<Unit> = runCatching {
        val db = FirebaseProvider.firestore()
        val partRef = db.collection("activityParticipants").document(participant.id)

        if (participant.status != ParticipationStatus.ACCEPTED) {
            partRef.update(
                mapOf(
                    "status" to ParticipationStatus.CANCELLED.firestoreValue,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            return@runCatching
        }

        val newCount = (activity.acceptedCount - 1).coerceAtLeast(1)
        val actRef = db.collection("activities").document(activity.id)
        val convRef = db.collection("conversations").document(activity.conversationId)
        val memberRef = convRef.collection("members").document(participant.userId)

        val batch = db.batch()
        batch.update(
            partRef,
            mapOf(
                "status" to ParticipationStatus.CANCELLED.firestoreValue,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.update(
            actRef,
            mapOf(
                "acceptedCount" to newCount,
                "status" to ActivityStatus.PUBLISHED.firestoreValue,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.delete(memberRef)
        batch.update(
            convRef,
            mapOf(
                "memberCount" to newCount,
                "updatedAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()
    }

    fun observeMyFavoriteIds(uid: String): Flow<Set<String>> {
        if (!FirebaseProvider.isConfigured) return flowOf(emptySet())
        return callbackFlow {
            val reg = FirebaseProvider.firestore()
                .collection("activityFavorites")
                .whereEqualTo("userId", uid)
                .limit(100)
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        trySend(emptySet())
                        return@addSnapshotListener
                    }
                    val ids = snap?.documents?.mapNotNull { it.getString("activityId") }?.toSet()
                        ?: emptySet()
                    trySend(ids)
                }
            awaitClose { reg.remove() }
        }
    }

    suspend fun toggleFavorite(uid: String, activityId: String, currentlyFavorite: Boolean): Result<Unit> =
        runCatching {
            val docId = "${uid}_${activityId}"
            val ref = FirebaseProvider.firestore().collection("activityFavorites").document(docId)
            if (currentlyFavorite) {
                ref.delete().await()
            } else {
                ref.set(
                    mapOf(
                        "id" to docId,
                        "userId" to uid,
                        "activityId" to activityId,
                        "createdAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Unit
        }

    private fun validateDraft(draft: ActivityDraft) {
        require(draft.title.trim().length in 3..100) { "Titre requis (3 à 100 caractères)." }
        require(draft.description.trim().length in 10..2000) { "Description requise (10 à 2000 caractères)." }
        require(draft.meetingPlace.trim().length in 2..160) { "Lieu de rendez-vous requis." }
        require(draft.maxParticipants in 2..500) { "Participants max entre 2 et 500." }
        require(draft.estimatedBudgetEur in 0.0..10000.0) { "Budget invalide." }
        require(InputSanitizers.isValidHttpsUrl(draft.coverImageUrl, allowBlank = true)) {
            "L'URL de couverture doit commencer par https:// (500 caractères max)."
        }
        require(draft.endTimeEpochMs > draft.startTimeEpochMs) {
            "L'heure de fin doit être postérieure à l'heure de début."
        }
    }

    private fun DocumentSnapshot.toActivityOuting(): ActivityOuting? {
        val startMs = getTimestamp("startTime")?.toDate()?.time ?: return null
        val endMs = getTimestamp("endTime")?.toDate()?.time ?: return null
        return ActivityOuting(
            id = getString("id") ?: id,
            organizerId = getString("organizerId") ?: "",
            title = getString("title") ?: "",
            description = getString("description") ?: "",
            category = ActivityCategory.fromFirestore(getString("category") ?: "autres"),
            coverImageUrl = getString("coverImageUrl") ?: "",
            startTimeEpochMs = startMs,
            endTimeEpochMs = endMs,
            commune = getString("commune") ?: "",
            meetingPlace = getString("meetingPlace") ?: "",
            latitude = getDouble("latitude") ?: -21.1151,
            longitude = getDouble("longitude") ?: 55.5364,
            maxParticipants = (getLong("maxParticipants") ?: 2L).toInt(),
            acceptedCount = (getLong("acceptedCount") ?: 1L).toInt(),
            estimatedBudgetEur = getDouble("estimatedBudgetEur") ?: 0.0,
            additionalInfo = getString("additionalInfo") ?: "",
            conditions = getString("conditions") ?: "",
            status = ActivityStatus.fromFirestore(getString("status") ?: "published"),
            conversationId = getString("conversationId") ?: ""
        )
    }

    companion object {
        fun applyFilter(
            activities: List<ActivityOuting>,
            filter: ActivityFilter,
            favoriteIds: Set<String>,
            blockedUserIds: Set<String>,
            nowEpochMs: Long = System.currentTimeMillis()
        ): List<ActivityOuting> {
            val q = filter.query.trim().lowercase()
            val endOfToday = Calendar.getInstance().apply {
                timeInMillis = nowEpochMs
                set(Calendar.HOUR_OF_DAY, 23)
                set(Calendar.MINUTE, 59)
                set(Calendar.SECOND, 59)
            }.timeInMillis

            val endOfWeek = nowEpochMs + 7L * 24L * 3600L * 1000L
            val endOfMonth = nowEpochMs + 30L * 24L * 3600L * 1000L

            return activities.filter { outing ->
                if (blockedUserIds.contains(outing.organizerId)) return@filter false
                if (filter.favoritesOnly && !favoriteIds.contains(outing.id)) return@filter false
                if (filter.commune != null && !outing.commune.equals(filter.commune, ignoreCase = true)) {
                    return@filter false
                }
                if (filter.category != null && outing.category != filter.category) return@filter false
                val maxBudget = filter.budgetOption.maxEur
                if (maxBudget != null && outing.estimatedBudgetEur > maxBudget) return@filter false

                when (filter.dateOption) {
                    DateFilterOption.ALL -> Unit
                    DateFilterOption.TODAY -> if (outing.startTimeEpochMs > endOfToday) return@filter false
                    DateFilterOption.THIS_WEEK -> if (outing.startTimeEpochMs > endOfWeek) return@filter false
                    DateFilterOption.UPCOMING_MONTH -> if (outing.startTimeEpochMs > endOfMonth) return@filter false
                }

                if (q.isNotEmpty()) {
                    val haystack = "${outing.title} ${outing.description} ${outing.commune} ${outing.meetingPlace}".lowercase()
                    if (!haystack.contains(q)) return@filter false
                }
                true
            }
        }
    }
}
