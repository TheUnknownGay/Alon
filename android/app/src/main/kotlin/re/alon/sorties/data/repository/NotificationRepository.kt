package re.alon.sorties.data.repository

import com.google.firebase.firestore.Query
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.tasks.await
import re.alon.sorties.data.remote.FirebaseProvider
import re.alon.sorties.domain.model.NotificationItemModel
import re.alon.sorties.domain.model.NotificationType

class NotificationRepository {
    fun observeMyNotifications(uid: String): Flow<List<NotificationItemModel>> {
        if (!FirebaseProvider.isConfigured) return flowOf(emptyList())
        return callbackFlow {
            val reg = FirebaseProvider.firestore()
                .collection("notifications")
                .whereEqualTo("recipientId", uid)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(50)
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        trySend(emptyList())
                        return@addSnapshotListener
                    }
                    val list = snap?.documents?.mapNotNull { doc ->
                        NotificationItemModel(
                            id = doc.getString("id") ?: doc.id,
                            recipientId = doc.getString("recipientId") ?: uid,
                            actorId = doc.getString("actorId") ?: "",
                            type = NotificationType.fromFirestore(doc.getString("type") ?: "activity_reminder"),
                            title = doc.getString("title") ?: "Notification",
                            body = doc.getString("body") ?: "",
                            targetType = doc.getString("targetType") ?: "activity",
                            targetId = doc.getString("targetId") ?: "",
                            isRead = doc.getBoolean("isRead") ?: false,
                            createdAtEpochMs = doc.getTimestamp("createdAt")?.toDate()?.time ?: 0L
                        )
                    } ?: emptyList()
                    trySend(list)
                }
            awaitClose { reg.remove() }
        }
    }

    suspend fun markAsRead(notificationId: String): Result<Unit> = runCatching {
        check(FirebaseProvider.isConfigured) { "Firebase non configuré." }
        FirebaseProvider.firestore()
            .collection("notifications")
            .document(notificationId)
            .update(mapOf("isRead" to true))
            .await()
        Unit
    }

    suspend fun markAllAsRead(notifications: List<NotificationItemModel>): Result<Unit> = runCatching {
        val unread = notifications.filter { !it.isRead }
        if (unread.isEmpty()) return@runCatching
        val db = FirebaseProvider.firestore()
        val batch = db.batch()
        unread.take(100).forEach { item ->
            batch.update(
                db.collection("notifications").document(item.id),
                mapOf("isRead" to true)
            )
        }
        batch.commit().await()
    }

    suspend fun deleteNotification(notificationId: String): Result<Unit> = runCatching {
        check(FirebaseProvider.isConfigured) { "Firebase non configuré." }
        FirebaseProvider.firestore()
            .collection("notifications")
            .document(notificationId)
            .delete()
            .await()
        Unit
    }
}
