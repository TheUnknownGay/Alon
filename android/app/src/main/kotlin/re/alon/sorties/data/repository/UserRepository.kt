package re.alon.sorties.data.repository

import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.tasks.await
import re.alon.sorties.data.local.PreferencesDataStore
import re.alon.sorties.data.remote.FirebaseProvider
import re.alon.sorties.domain.model.AccountStatus
import re.alon.sorties.domain.model.InputSanitizers
import re.alon.sorties.domain.model.ProfileVisibility
import re.alon.sorties.domain.model.ThemeMode
import re.alon.sorties.domain.model.UserPublicProfile
import java.util.Calendar
import java.util.UUID

class UserRepository(
    private val preferencesDataStore: PreferencesDataStore
) {
    fun observeMyProfile(uid: String): Flow<UserPublicProfile?> {
        if (!FirebaseProvider.isConfigured) return flowOf(null)
        return callbackFlow {
            val reg = FirebaseProvider.firestore()
                .collection("users")
                .document(uid)
                .addSnapshotListener { snapshot, error ->
                    if (error != null) {
                        trySend(null)
                        return@addSnapshotListener
                    }
                    trySend(snapshot?.takeIf { it.exists() }?.toUserPublicProfile())
                }
            awaitClose { reg.remove() }
        }
    }

    suspend fun fetchPublicProfile(uid: String): Result<UserPublicProfile> = runCatching {
        check(FirebaseProvider.isConfigured) { "Firebase non configuré." }
        val snap = FirebaseProvider.firestore()
            .collection("users")
            .document(uid)
            .get()
            .await()
        require(snap.exists()) { "Profil introuvable ou privé." }
        snap.toUserPublicProfile()
    }

    suspend fun fetchDiscoverableMembers(excludeUid: String, limit: Long = 30L): Result<List<UserPublicProfile>> =
        runCatching {
            check(FirebaseProvider.isConfigured) { "Firebase non configuré." }
            val snap = FirebaseProvider.firestore()
                .collection("users")
                .whereEqualTo("accountStatus", "active")
                .whereEqualTo("profileVisibility", "public")
                .limit(limit)
                .get()
                .await()
            snap.documents
                .mapNotNull { doc -> runCatching { doc.toUserPublicProfile() }.getOrNull() }
                .filter { it.uid != excludeUid }
        }

    suspend fun isUsernameAvailable(rawUsername: String): Result<Boolean> = runCatching {
        val normalized = normalizeUsername(rawUsername)
        require(isValidUsername(normalized)) {
            "Le pseudonyme doit contenir 3 à 30 caractères (lettres minuscules, chiffres, . ou _)."
        }
        val doc = FirebaseProvider.firestore()
            .collection("usernames")
            .document(normalized)
            .get()
            .await()
        !doc.exists()
    }

    suspend fun createInitialProfile(
        uid: String,
        email: String,
        emailVerified: Boolean,
        displayName: String,
        rawUsername: String,
        commune: String,
        birthYear: Int,
        bio: String,
        interests: List<String>
    ): Result<Unit> = runCatching {
        val db = FirebaseProvider.firestore()
        val normalizedUsername = normalizeUsername(rawUsername)
        require(isValidUsername(normalizedUsername)) {
            "Pseudonyme invalide (3 à 30 caractères : a-z, 0-9, ., _)."
        }
        val cleanName = displayName.trim()
        require(cleanName.length in 2..60) {
            "Le nom d'affichage doit comporter entre 2 et 60 caractères."
        }

        val currentYear = Calendar.getInstance().get(Calendar.YEAR)
        val age = currentYear - birthYear
        require(age >= 13) {
            "L'application n'est pas accessible aux moins de 13 ans."
        }
        val isMinor = age < 18

        val usernameRef = db.collection("usernames").document(normalizedUsername)
        val existingHandle = usernameRef.get().await()
        require(!existingHandle.exists()) {
            "Ce pseudonyme est déjà utilisé."
        }

        val batch = db.batch()
        val userRef = db.collection("users").document(uid)
        val privateRef = userRef.collection("private").document("account")
        val prefsRef = db.collection("userPreferences").document(uid)

        val publicData = hashMapOf(
            "uid" to uid,
            "displayName" to cleanName,
            "username" to normalizedUsername,
            "bio" to bio.trim().take(300),
            "commune" to commune.trim(),
            "interests" to interests.take(15),
            "favoriteActivities" to emptyList<String>(),
            "photoUrl" to "",
            "joinedAt" to FieldValue.serverTimestamp(),
            "organizedCount" to 0,
            "participationsCount" to 0,
            "averageRating" to 0.0,
            "reviewCount" to 0,
            "profileVisibility" to if (isMinor) ProfileVisibility.MEMBERS_ONLY.firestoreValue else ProfileVisibility.PUBLIC.firestoreValue,
            "accountStatus" to AccountStatus.ACTIVE.firestoreValue,
            "isMinorProtected" to isMinor,
            "updatedAt" to FieldValue.serverTimestamp()
        )

        val privateData = hashMapOf(
            "uid" to uid,
            "email" to email.trim(),
            "emailVerified" to emailVerified,
            "birthYear" to birthYear,
            "isMinor" to isMinor,
            "agePolicyAcceptedAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp()
        )

        val usernameData = hashMapOf(
            "uid" to uid,
            "username" to normalizedUsername,
            "createdAt" to FieldValue.serverTimestamp()
        )

        val prefsData = hashMapOf(
            "userId" to uid,
            "themeMode" to ThemeMode.SYSTEM.firestoreValue,
            "notifyPrivateMessages" to true,
            "notifyGroupMessages" to true,
            "notifyActivityRequests" to true,
            "notifyCommentsReactions" to true,
            "notifyStories" to true,
            "notifyActivityReminders" to true,
            "offlineCacheMaxMb" to 250,
            "autoDownloadOnWifiOnly" to true,
            "updatedAt" to FieldValue.serverTimestamp()
        )

        batch.set(usernameRef, usernameData)
        batch.set(userRef, publicData)
        batch.set(privateRef, privateData)
        batch.set(prefsRef, prefsData)
        batch.commit().await()
    }

    suspend fun updateProfile(
        uid: String,
        displayName: String,
        commune: String,
        bio: String,
        interests: List<String>,
        favoriteActivities: List<String>,
        photoUrl: String,
        visibility: ProfileVisibility
    ): Result<Unit> = runCatching {
        val cleanName = displayName.trim()
        require(cleanName.length in 2..60) { "Nom d'affichage invalide (2 à 60 caractères)." }
        val cleanPhoto = photoUrl.trim()
        require(InputSanitizers.isValidHttpsUrl(cleanPhoto, allowBlank = true)) {
            "L'URL de photo doit commencer par https:// (500 caractères max)."
        }

        FirebaseProvider.firestore()
            .collection("users")
            .document(uid)
            .update(
                mapOf(
                    "displayName" to cleanName,
                    "commune" to commune.trim(),
                    "bio" to bio.trim().take(300),
                    "interests" to interests.take(15),
                    "favoriteActivities" to favoriteActivities.take(12),
                    "photoUrl" to photoUrl.trim().take(500),
                    "profileVisibility" to visibility.firestoreValue,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            .await()
        Unit
    }

    fun observeBlockedUserIds(myUid: String): Flow<Set<String>> {
        if (!FirebaseProvider.isConfigured) return flowOf(emptySet())
        return callbackFlow {
            val reg = FirebaseProvider.firestore()
                .collection("blockedUsers")
                .whereEqualTo("blockerId", myUid)
                .limit(100)
                .addSnapshotListener { snap, err ->
                    if (err != null) {
                        trySend(emptySet())
                        return@addSnapshotListener
                    }
                    val ids = snap?.documents?.mapNotNull { it.getString("blockedId") }?.toSet()
                        ?: emptySet()
                    trySend(ids)
                }
            awaitClose { reg.remove() }
        }
    }

    suspend fun blockUser(myUid: String, targetUid: String): Result<Unit> = runCatching {
        require(myUid != targetUid) { "Action invalide." }
        val blockId = "${myUid}_${targetUid}"
        FirebaseProvider.firestore()
            .collection("blockedUsers")
            .document(blockId)
            .set(
                mapOf(
                    "id" to blockId,
                    "blockerId" to myUid,
                    "blockedId" to targetUid,
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            .await()
        Unit
    }

    suspend fun unblockUser(myUid: String, targetUid: String): Result<Unit> = runCatching {
        val blockId = "${myUid}_${targetUid}"
        FirebaseProvider.firestore()
            .collection("blockedUsers")
            .document(blockId)
            .delete()
            .await()
        Unit
    }

    suspend fun submitReport(
        reporterId: String,
        targetType: String,
        targetId: String,
        reason: String,
        details: String
    ): Result<Unit> = runCatching {
        val cleanReason = reason.trim()
        require(cleanReason.length in 3..120) { "Motif requis (3 à 120 caractères)." }
        val reportId = "rep_${UUID.randomUUID().toString().replace("-", "").take(20)}"
        FirebaseProvider.firestore()
            .collection("reports")
            .document(reportId)
            .set(
                mapOf(
                    "id" to reportId,
                    "reporterId" to reporterId,
                    "targetType" to targetType,
                    "targetId" to targetId,
                    "reason" to cleanReason,
                    "details" to details.trim().take(1000),
                    "status" to "open",
                    "createdAt" to FieldValue.serverTimestamp()
                )
            )
            .await()
        Unit
    }

    suspend fun syncThemePreference(uid: String, themeMode: ThemeMode) {
        preferencesDataStore.updateThemeMode(themeMode)
        if (!FirebaseProvider.isConfigured || uid.isBlank()) return
        runCatching {
            FirebaseProvider.firestore()
                .collection("userPreferences")
                .document(uid)
                .update(
                    mapOf(
                        "themeMode" to themeMode.firestoreValue,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
                .await()
        }
    }

    suspend fun cleanupPersonalDataBeforeDelete(uid: String, username: String?) {
        if (!FirebaseProvider.isConfigured || uid.isBlank()) return
        val db = FirebaseProvider.firestore()
        runCatching {
            db.collection("users").document(uid).collection("private").document("account").delete().await()
        }
        runCatching {
            db.collection("userPreferences").document(uid).delete().await()
        }
        if (!username.isNullOrBlank()) {
            runCatching {
                db.collection("usernames").document(username).delete().await()
            }
        }
    }

    private fun DocumentSnapshot.toUserPublicProfile(): UserPublicProfile {
        @Suppress("UNCHECKED_CAST")
        val interests = (get("interests") as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
        @Suppress("UNCHECKED_CAST")
        val favorites = (get("favoriteActivities") as? List<*>)?.mapNotNull { it as? String } ?: emptyList()

        return UserPublicProfile(
            uid = getString("uid") ?: id,
            displayName = getString("displayName") ?: "",
            username = getString("username") ?: "",
            bio = getString("bio") ?: "",
            commune = getString("commune") ?: "Saint-Denis",
            interests = interests,
            favoriteActivities = favorites,
            photoUrl = getString("photoUrl") ?: "",
            joinedAtEpochMs = getTimestamp("joinedAt")?.toDate()?.time ?: 0L,
            organizedCount = (getLong("organizedCount") ?: 0L).toInt(),
            participationsCount = (getLong("participationsCount") ?: 0L).toInt(),
            averageRating = getDouble("averageRating") ?: 0.0,
            reviewCount = (getLong("reviewCount") ?: 0L).toInt(),
            profileVisibility = ProfileVisibility.fromFirestore(getString("profileVisibility") ?: "public"),
            accountStatus = AccountStatus.fromFirestore(getString("accountStatus") ?: "active"),
            isMinorProtected = getBoolean("isMinorProtected") ?: false
        )
    }

    companion object {
        private val USERNAME_REGEX = Regex("^[a-z0-9_.]{3,30}$")

        fun normalizeUsername(raw: String): String = raw.trim().lowercase()

        fun isValidUsername(username: String): Boolean = USERNAME_REGEX.matches(username)
    }
}
