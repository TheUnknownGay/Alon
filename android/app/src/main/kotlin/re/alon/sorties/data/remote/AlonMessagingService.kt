package re.alon.sorties.data.remote

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.google.firebase.firestore.FieldValue
import com.google.firebase.messaging.FirebaseMessaging
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import re.alon.sorties.MainActivity
import re.alon.sorties.R
import re.alon.sorties.data.local.PreferencesDataStore

object AlonNotificationChannels {
    const val CHANNEL_MESSAGES = "alon_messages"
    const val CHANNEL_ACTIVITIES = "alon_activities"

    fun ensureCreated(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val messagesChannel = NotificationChannel(
            CHANNEL_MESSAGES,
            "Messages et groupes",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Messages privés et discussions de sorties Alon"
        }
        val activitiesChannel = NotificationChannel(
            CHANNEL_ACTIVITIES,
            "Sorties et communauté",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Demandes de participation, rappels et réactions"
        }
        manager.createNotificationChannel(messagesChannel)
        manager.createNotificationChannel(activitiesChannel)
    }

    suspend fun syncCurrentFcmToken(uid: String) {
        if (!FirebaseProvider.hasNativeGoogleServices || uid.isBlank()) return
        runCatching {
            val token = FirebaseMessaging.getInstance().token.await()
            if (token.isNotBlank()) {
                FirebaseProvider.firestore()
                    .collection("users")
                    .document(uid)
                    .collection("private")
                    .document("account")
                    .update(
                        mapOf(
                            "fcmToken" to token,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    .await()
            }
        }
    }
}

class AlonMessagingService : FirebaseMessagingService() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        val auth = FirebaseProvider.auth() ?: return
        val uid = auth.currentUser?.uid ?: return
        if (!FirebaseProvider.isConfigured) return

        serviceScope.launch {
            runCatching {
                FirebaseProvider.firestore()
                    .collection("users")
                    .document(uid)
                    .collection("private")
                    .document("account")
                    .update(
                        mapOf(
                            "fcmToken" to token,
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                    .await()
            }
        }
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        val type = message.data["type"] ?: "activity_reminder"
        val title = message.notification?.title ?: message.data["title"] ?: "Alon"
        val body = message.notification?.body ?: message.data["body"] ?: "Nouvelle activité sur Alon."

        serviceScope.launch {
            val prefs = PreferencesDataStore(applicationContext).preferencesFlow.first()
            val allowed = when (type) {
                "private_message" -> prefs.notifyPrivateMessages
                "group_message" -> prefs.notifyGroupMessages
                "join_request", "request_accepted", "request_rejected", "invitation" -> prefs.notifyActivityRequests
                "comment", "reaction" -> prefs.notifyCommentsReactions
                "new_story" -> prefs.notifyStories
                else -> prefs.notifyActivityReminders
            }
            if (!allowed) return@launch

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val perm = ContextCompat.checkSelfPermission(
                    applicationContext,
                    Manifest.permission.POST_NOTIFICATIONS
                )
                if (perm != PackageManager.PERMISSION_GRANTED) return@launch
            }

            AlonNotificationChannels.ensureCreated(applicationContext)
            val channelId = if (type == "private_message" || type == "group_message") {
                AlonNotificationChannels.CHANNEL_MESSAGES
            } else {
                AlonNotificationChannels.CHANNEL_ACTIVITIES
            }

            val launchIntent = Intent(applicationContext, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                putExtra("targetType", message.data["targetType"] ?: "")
                putExtra("targetId", message.data["targetId"] ?: "")
            }
            val pendingIntent = PendingIntent.getActivity(
                applicationContext,
                (System.currentTimeMillis() and 0xFFFFFF).toInt(),
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(applicationContext, channelId)
                .setSmallIcon(R.drawable.ic_stat_alon)
                .setContentTitle(title)
                .setContentText(body)
                .setAutoCancel(true)
                .setContentIntent(pendingIntent)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .build()

            NotificationManagerCompat.from(applicationContext)
                .notify((System.currentTimeMillis() % Int.MAX_VALUE).toInt(), notification)
        }
    }
}
