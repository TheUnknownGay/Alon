package re.alon.sorties.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.tasks.await
import re.alon.sorties.data.remote.FirebaseProvider

sealed interface AuthSessionState {
    data object Unconfigured : AuthSessionState
    data object SignedOut : AuthSessionState
    data class EmailVerificationRequired(val user: FirebaseUser) : AuthSessionState
    data class SignedIn(val user: FirebaseUser) : AuthSessionState
}

class AuthRepository {

    val sessionStateFlow: Flow<AuthSessionState>
        get() {
            val auth = FirebaseProvider.auth() ?: return flowOf(AuthSessionState.Unconfigured)
            return callbackFlow {
                val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
                    val user = firebaseAuth.currentUser
                    trySend(mapUserToState(user))
                }
                auth.addAuthStateListener(listener)
                trySend(mapUserToState(auth.currentUser))
                awaitClose { auth.removeAuthStateListener(listener) }
            }
        }

    private fun mapUserToState(user: FirebaseUser?): AuthSessionState {
        return when {
            user == null -> AuthSessionState.SignedOut
            !user.isEmailVerified -> AuthSessionState.EmailVerificationRequired(user)
            else -> AuthSessionState.SignedIn(user)
        }
    }

    suspend fun signUpWithEmail(email: String, password: String): Result<FirebaseUser> = runCatching {
        val auth = requireAuth()
        val result = auth.createUserWithEmailAndPassword(email.trim(), password).await()
        val user = result.user ?: error("Impossible de créer le compte utilisateur.")
        user.sendEmailVerification().await()
        user
    }

    suspend fun signInWithEmail(email: String, password: String): Result<FirebaseUser> = runCatching {
        val auth = requireAuth()
        val result = auth.signInWithEmailAndPassword(email.trim(), password).await()
        result.user ?: error("Connexion échouée.")
    }

    suspend fun signInWithGoogleIdToken(idToken: String): Result<FirebaseUser> = runCatching {
        val auth = requireAuth()
        val credential = GoogleAuthProvider.getCredential(idToken, null)
        val result = auth.signInWithCredential(credential).await()
        result.user ?: error("Connexion Google échouée.")
    }

    suspend fun sendPasswordReset(email: String): Result<Unit> = runCatching {
        val auth = requireAuth()
        auth.sendPasswordResetEmail(email.trim()).await()
        Unit
    }

    suspend fun resendEmailVerification(): Result<Unit> = runCatching {
        val user = requireAuth().currentUser ?: error("Aucun utilisateur connecté.")
        user.sendEmailVerification().await()
        Unit
    }

    suspend fun reloadCurrentUser(): Result<AuthSessionState> = runCatching {
        val auth = requireAuth()
        val user = auth.currentUser ?: return@runCatching AuthSessionState.SignedOut
        user.reload().await()
        mapUserToState(auth.currentUser)
    }

    fun signOut() {
        FirebaseProvider.auth()?.signOut()
    }

    fun hasRecentSignIn(maxAgeMs: Long = 240_000L): Boolean {
        val lastSignIn = FirebaseProvider.auth()?.currentUser?.metadata?.lastSignInTimestamp ?: return false
        return (System.currentTimeMillis() - lastSignIn) <= maxAgeMs
    }

    suspend fun deleteAccount(): Result<Unit> = runCatching {
        val user = requireAuth().currentUser ?: error("Aucun utilisateur connecté.")
        user.delete().await()
        Unit
    }

    private fun requireAuth(): FirebaseAuth =
        FirebaseProvider.auth()
            ?: error("Firebase n'est pas encore configuré (google-services.json manquant).")
}
