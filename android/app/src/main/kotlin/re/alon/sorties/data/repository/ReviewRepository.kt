package re.alon.sorties.data.repository

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.tasks.await
import re.alon.sorties.data.remote.FirebaseProvider
import re.alon.sorties.domain.model.ActivityOuting
import re.alon.sorties.domain.model.ActivityParticipant
import re.alon.sorties.domain.model.ActivityStatus
import re.alon.sorties.domain.model.OrganizerRatingSummary
import re.alon.sorties.domain.model.ParticipationStatus
import re.alon.sorties.domain.model.ReportItem
import re.alon.sorties.domain.model.ReportStatus
import re.alon.sorties.domain.model.ReviewItem
import java.util.UUID

class ReviewRepository {

    fun observeActivityReviews(activityId: String): Flow<List<ReviewItem>> {
        if (!FirebaseProvider.isConfigured) return flowOf(emptyList())
        return callbackFlow {
            val reg = FirebaseProvider.firestore()
                .collection("reviews")
                .whereEqualTo("activityId", activityId)
                .whereEqualTo("status", "published")
                .limit(100)
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    val list = snap?.documents
                        ?.mapNotNull { it.toReviewItem() }
                        ?.sortedByDescending { it.createdAtEpochMs }
                        ?: emptyList()
                    trySend(list)
                }
            awaitClose { reg.remove() }
        }
    }

    fun observeOrganizerReviews(organizerId: String, limit: Long = 50L): Flow<List<ReviewItem>> {
        if (!FirebaseProvider.isConfigured) return flowOf(emptyList())
        return callbackFlow {
            val reg = FirebaseProvider.firestore()
                .collection("reviews")
                .whereEqualTo("organizerId", organizerId)
                .whereEqualTo("status", "published")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(limit)
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    val list = snap?.documents?.mapNotNull { it.toReviewItem() } ?: emptyList()
                    trySend(list)
                }
            awaitClose { reg.remove() }
        }
    }

    suspend fun submitVerifiedReview(
        activity: ActivityOuting,
        reviewerId: String,
        reviewerName: String,
        overallRating: Int,
        organizationRating: Int,
        communicationRating: Int,
        punctualityRating: Int,
        accuracyRating: Int,
        welcomeRating: Int,
        comment: String
    ): Result<ReviewItem> = runCatching {
        check(FirebaseProvider.isConfigured) { "Firebase non configuré." }
        require(activity.status == ActivityStatus.COMPLETED) {
            "L'évaluation est disponible uniquement lorsque la sortie est terminée."
        }
        require(reviewerId != activity.organizerId) {
            "L'organisateur ne peut pas s'évaluer lui-même."
        }
        val ratings = listOf(
            overallRating,
            organizationRating,
            communicationRating,
            punctualityRating,
            accuracyRating,
            welcomeRating
        )
        require(ratings.all { it in 1..5 }) { "Toutes les notes doivent être comprises entre 1 et 5." }

        val cleanComment = comment.trim().take(1000)
        val reviewId = "${activity.id}_${reviewerId}"
        val db = FirebaseProvider.firestore()
        val reviewRef = db.collection("reviews").document(reviewId)
        val existing = reviewRef.get().await()
        require(!existing.exists()) { "Vous avez déjà publié un avis pour cette sortie." }

        val payload = hashMapOf<String, Any>(
            "id" to reviewId,
            "activityId" to activity.id,
            "organizerId" to activity.organizerId,
            "reviewerId" to reviewerId,
            "overallRating" to overallRating,
            "organizationRating" to organizationRating,
            "communicationRating" to communicationRating,
            "punctualityRating" to punctualityRating,
            "accuracyRating" to accuracyRating,
            "welcomeRating" to welcomeRating,
            "status" to "published",
            "createdAt" to FieldValue.serverTimestamp()
        )
        if (cleanComment.isNotEmpty()) {
            payload["comment"] = cleanComment
        }

        val notifId = "notif_${UUID.randomUUID().toString().replace("-", "").take(20)}"
        val notifRef = db.collection("notifications").document(notifId)

        val batch = db.batch()
        batch.set(reviewRef, payload)
        batch.set(
            notifRef,
            mapOf(
                "id" to notifId,
                "recipientId" to activity.organizerId,
                "actorId" to reviewerId,
                "type" to "activity_updated",
                "title" to "Nouvel avis de ${reviewerName.take(40)} ($overallRating/5)",
                "body" to (cleanComment.ifBlank { "Évaluation sur \"${activity.title.take(60)}\"" }).take(250),
                "targetType" to "activity",
                "targetId" to activity.id,
                "isRead" to false,
                "createdAt" to FieldValue.serverTimestamp()
            )
        )
        batch.commit().await()

        ReviewItem(
            id = reviewId,
            activityId = activity.id,
            organizerId = activity.organizerId,
            reviewerId = reviewerId,
            overallRating = overallRating,
            comment = cleanComment,
            organizationRating = organizationRating,
            communicationRating = communicationRating,
            punctualityRating = punctualityRating,
            accuracyRating = accuracyRating,
            welcomeRating = welcomeRating,
            status = "published",
            createdAtEpochMs = System.currentTimeMillis()
        )
    }

    // -------------------------------------------------------------------------
    // Signalements & Modération
    // -------------------------------------------------------------------------

    fun observeMySubmittedReports(uid: String): Flow<List<ReportItem>> {
        if (!FirebaseProvider.isConfigured) return flowOf(emptyList())
        return callbackFlow {
            val reg = FirebaseProvider.firestore()
                .collection("reports")
                .whereEqualTo("reporterId", uid)
                .limit(50)
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    val list = snap?.documents
                        ?.mapNotNull { it.toReportItem() }
                        ?.sortedByDescending { it.createdAtEpochMs }
                        ?: emptyList()
                    trySend(list)
                }
            awaitClose { reg.remove() }
        }
    }

    suspend fun isAdmin(uid: String): Boolean {
        if (!FirebaseProvider.isConfigured || uid.isBlank()) return false
        return runCatching {
            FirebaseProvider.firestore()
                .collection("admins")
                .document(uid)
                .get()
                .await()
                .exists()
        }.getOrDefault(false)
    }

    fun observeAllReportsForAdmin(): Flow<List<ReportItem>> {
        if (!FirebaseProvider.isConfigured) return flowOf(emptyList())
        return callbackFlow {
            val reg = FirebaseProvider.firestore()
                .collection("reports")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(100)
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    trySend(snap?.documents?.mapNotNull { it.toReportItem() } ?: emptyList())
                }
            awaitClose { reg.remove() }
        }
    }

    suspend fun updateReportStatus(reportId: String, newStatus: ReportStatus): Result<Unit> = runCatching {
        check(FirebaseProvider.isConfigured) { "Firebase non configuré." }
        FirebaseProvider.firestore()
            .collection("reports")
            .document(reportId)
            .update(mapOf("status" to newStatus.firestoreValue))
            .await()
        Unit
    }

    suspend fun moderateTarget(targetType: String, targetId: String): Result<Unit> = runCatching {
        check(FirebaseProvider.isConfigured) { "Firebase non configuré." }
        val db = FirebaseProvider.firestore()
        when (targetType) {
            "post" -> db.collection("posts").document(targetId).update(
                mapOf("status" to "hidden", "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            "story" -> db.collection("stories").document(targetId).update(
                mapOf("status" to "deleted")
            ).await()
            "review" -> db.collection("reviews").document(targetId).update(
                mapOf("status" to "removed")
            ).await()
            "activity" -> db.collection("activities").document(targetId).update(
                mapOf("status" to "cancelled", "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            "user" -> db.collection("users").document(targetId).update(
                mapOf("accountStatus" to "suspended", "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            else -> throw IllegalArgumentException("Type modérable non pris en charge directement : $targetType")
        }
        Unit
    }

    private fun DocumentSnapshot.toReviewItem(): ReviewItem? {
        val activityId = getString("activityId") ?: return null
        val organizerId = getString("organizerId") ?: return null
        val reviewerId = getString("reviewerId") ?: return null
        return ReviewItem(
            id = getString("id") ?: id,
            activityId = activityId,
            organizerId = organizerId,
            reviewerId = reviewerId,
            overallRating = (getLong("overallRating") ?: 5L).toInt().coerceIn(1, 5),
            comment = getString("comment") ?: "",
            organizationRating = (getLong("organizationRating") ?: 5L).toInt().coerceIn(1, 5),
            communicationRating = (getLong("communicationRating") ?: 5L).toInt().coerceIn(1, 5),
            punctualityRating = (getLong("punctualityRating") ?: 5L).toInt().coerceIn(1, 5),
            accuracyRating = (getLong("accuracyRating") ?: 5L).toInt().coerceIn(1, 5),
            welcomeRating = (getLong("welcomeRating") ?: 5L).toInt().coerceIn(1, 5),
            status = getString("status") ?: "published",
            createdAtEpochMs = getTimestamp("createdAt")?.toDate()?.time ?: 0L
        )
    }

    private fun DocumentSnapshot.toReportItem(): ReportItem? {
        val reporterId = getString("reporterId") ?: return null
        val targetType = getString("targetType") ?: return null
        val targetId = getString("targetId") ?: return null
        return ReportItem(
            id = getString("id") ?: id,
            reporterId = reporterId,
            targetType = targetType,
            targetId = targetId,
            reason = getString("reason") ?: "",
            details = getString("details") ?: "",
            status = ReportStatus.fromFirestore(getString("status") ?: "open"),
            createdAtEpochMs = getTimestamp("createdAt")?.toDate()?.time ?: 0L
        )
    }

    companion object {
        fun computeSummary(reviews: List<ReviewItem>): OrganizerRatingSummary {
            val published = reviews.filter { it.status == "published" }
            if (published.isEmpty()) return OrganizerRatingSummary()
            val count = published.size.toDouble()
            return OrganizerRatingSummary(
                reviewCount = published.size,
                averageOverall = published.sumOf { it.overallRating } / count,
                averageOrganization = published.sumOf { it.organizationRating } / count,
                averageCommunication = published.sumOf { it.communicationRating } / count,
                averagePunctuality = published.sumOf { it.punctualityRating } / count,
                averageAccuracy = published.sumOf { it.accuracyRating } / count,
                averageWelcome = published.sumOf { it.welcomeRating } / count
            )
        }

        fun canUserReview(
            activity: ActivityOuting,
            myParticipation: ActivityParticipant?,
            currentUid: String,
            existingActivityReviews: List<ReviewItem>
        ): Boolean {
            if (activity.status != ActivityStatus.COMPLETED) return false
            if (activity.organizerId == currentUid) return false
            if (myParticipation?.status != ParticipationStatus.ACCEPTED) return false
            return existingActivityReviews.none { it.reviewerId == currentUid }
        }
    }
}
