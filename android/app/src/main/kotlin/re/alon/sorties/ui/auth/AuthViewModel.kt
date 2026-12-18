package re.alon.sorties.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import re.alon.sorties.data.repository.AuthRepository
import re.alon.sorties.data.repository.AuthSessionState
import re.alon.sorties.data.repository.UserRepository
import re.alon.sorties.domain.model.UserPublicProfile

data class AuthUiState(
    val isBusy: Boolean = false,
    val errorMessage: String? = null,
    val infoMessage: String? = null
)

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class AuthViewModel(
    private val authRepository: AuthRepository,
    private val userRepository: UserRepository
) : ViewModel() {

    val sessionState: StateFlow<AuthSessionState> = authRepository.sessionStateFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), AuthSessionState.SignedOut)

    val userProfile: StateFlow<UserPublicProfile?> = sessionState
        .flatMapLatest { state ->
            when (state) {
                is AuthSessionState.SignedIn -> userRepository.observeMyProfile(state.user.uid)
                else -> flowOf(null)
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    fun clearMessages() {
        _uiState.update { it.copy(errorMessage = null, infoMessage = null) }
    }

    fun signInWithEmail(email: String, password: String) {
        if (email.isBlank() || password.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Veuillez saisir votre email et mot de passe.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null, infoMessage = null) }
            authRepository.signInWithEmail(email, password)
                .onSuccess { _uiState.update { it.copy(isBusy = false) } }
                .onFailure { err ->
                    _uiState.update { it.copy(isBusy = false, errorMessage = readableAuthError(err)) }
                }
        }
    }

    fun signUpWithEmail(email: String, password: String, confirmPassword: String) {
        if (email.isBlank() || password.length < 8) {
            _uiState.update {
                it.copy(errorMessage = "Saisissez un email valide et un mot de passe d'au moins 8 caractères.")
            }
            return
        }
        if (password != confirmPassword) {
            _uiState.update { it.copy(errorMessage = "Les mots de passe ne correspondent pas.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null, infoMessage = null) }
            authRepository.signUpWithEmail(email, password)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            infoMessage = "Un email de vérification vient d'être envoyé."
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isBusy = false, errorMessage = readableAuthError(err)) }
                }
        }
    }

    fun signInWithGoogleToken(idToken: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null, infoMessage = null) }
            authRepository.signInWithGoogleIdToken(idToken)
                .onSuccess { _uiState.update { it.copy(isBusy = false) } }
                .onFailure { err ->
                    _uiState.update { it.copy(isBusy = false, errorMessage = err.localizedMessage) }
                }
        }
    }

    fun sendPasswordReset(email: String) {
        if (email.isBlank()) {
            _uiState.update { it.copy(errorMessage = "Indiquez votre adresse email.") }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null, infoMessage = null) }
            authRepository.sendPasswordReset(email)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            infoMessage = "Email de réinitialisation envoyé à $email."
                        )
                    }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isBusy = false, errorMessage = readableAuthError(err)) }
                }
        }
    }

    fun resendVerificationEmail() {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null, infoMessage = null) }
            authRepository.resendEmailVerification()
                .onSuccess {
                    _uiState.update {
                        it.copy(isBusy = false, infoMessage = "Lien de vérification renvoyé.")
                    }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isBusy = false, errorMessage = err.localizedMessage) }
                }
        }
    }

    fun refreshVerificationStatus() {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null) }
            authRepository.reloadCurrentUser()
                .onSuccess { state ->
                    val message = if (state is AuthSessionState.EmailVerificationRequired) {
                        "Adresse email pas encore confirmée."
                    } else null
                    _uiState.update { it.copy(isBusy = false, errorMessage = message) }
                }
                .onFailure { err ->
                    _uiState.update { it.copy(isBusy = false, errorMessage = err.localizedMessage) }
                }
        }
    }

    fun createInitialProfile(
        uid: String,
        email: String,
        emailVerified: Boolean,
        displayName: String,
        username: String,
        commune: String,
        birthYear: Int,
        bio: String,
        interests: List<String>
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isBusy = true, errorMessage = null, infoMessage = null) }
            userRepository.createInitialProfile(
                uid = uid,
                email = email,
                emailVerified = emailVerified,
                displayName = displayName,
                rawUsername = username,
                commune = commune,
                birthYear = birthYear,
                bio = bio,
                interests = interests
            )
                .onSuccess { _uiState.update { it.copy(isBusy = false) } }
                .onFailure { err ->
                    _uiState.update { it.copy(isBusy = false, errorMessage = err.localizedMessage) }
                }
        }
    }

    fun signOut() {
        authRepository.signOut()
    }

    private fun readableAuthError(err: Throwable): String {
        val raw = err.localizedMessage.orEmpty()
        return when {
            raw.contains("CONFIGURATION_NOT_FOUND", ignoreCase = true) ||
                raw.contains("OPERATION_NOT_ALLOWED", ignoreCase = true) ->
                "Activez « Adresse e-mail / Mot de passe » dans Firebase Console > Authentication > Sign-in method."
            raw.contains("EMAIL_ALREADY_IN_USE", ignoreCase = true) ->
                "Un compte existe déjà avec cette adresse email."
            raw.contains("INVALID_LOGIN_CREDENTIALS", ignoreCase = true) ||
                raw.contains("INVALID_CREDENTIAL", ignoreCase = true) ||
                raw.contains("WRONG_PASSWORD", ignoreCase = true) ||
                raw.contains("USER_NOT_FOUND", ignoreCase = true) ->
                "Email ou mot de passe incorrect."
            raw.contains("NETWORK", ignoreCase = true) ->
                "Connexion Internet indisponible pour contacter Firebase."
            else -> raw.ifBlank { "Erreur d'authentification." }
        }
    }
}
