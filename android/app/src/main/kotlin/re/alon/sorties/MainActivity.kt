package re.alon.sorties

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import re.alon.sorties.data.repository.AuthSessionState
import re.alon.sorties.domain.model.InputSanitizers
import re.alon.sorties.ui.activities.ActivitiesViewModel
import re.alon.sorties.ui.auth.AuthGatewayScreen
import re.alon.sorties.ui.auth.AuthViewModel
import re.alon.sorties.ui.auth.EmailVerificationScreen
import re.alon.sorties.ui.auth.FirebaseUnconfiguredScreen
import re.alon.sorties.ui.auth.ProfileOnboardingScreen
import re.alon.sorties.ui.feed.FeedViewModel
import re.alon.sorties.ui.home.AlonMainScaffold
import re.alon.sorties.ui.home.HomeViewModel
import re.alon.sorties.ui.messaging.MessagingViewModel
import re.alon.sorties.ui.reviews.ReviewModerationViewModel
import re.alon.sorties.ui.theme.AlonTheme

class MainActivity : ComponentActivity() {
    private val deepLinkState = mutableStateOf<Pair<String, String>?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val container = (application as AlonApplication).container
        deepLinkState.value = InputSanitizers.sanitizeDeepLink(
            intent?.getStringExtra("targetType"),
            intent?.getStringExtra("targetId")
        )

        setContent {
            val authViewModel: AuthViewModel = viewModel(
                factory = simpleFactory {
                    AuthViewModel(container.authRepository, container.userRepository)
                }
            )
            val homeViewModel: HomeViewModel = viewModel(
                factory = simpleFactory {
                    HomeViewModel(
                        activityRepository = container.activityRepository,
                        userRepository = container.userRepository,
                        authRepository = container.authRepository,
                        preferencesDataStore = container.preferencesDataStore,
                        mediaCacheManager = container.mediaCacheManager,
                        mediaCacheDao = container.database.mediaCacheDao(),
                        pendingUploadDao = container.database.pendingUploadDao()
                    )
                }
            )

            val sessionState by authViewModel.sessionState.collectAsStateWithLifecycle()
            val profile by authViewModel.userProfile.collectAsStateWithLifecycle()
            val authUiState by authViewModel.uiState.collectAsStateWithLifecycle()
            val preferences by homeViewModel.preferences.collectAsStateWithLifecycle()

            AlonTheme(themeMode = preferences.themeMode) {
                when (val session = sessionState) {
                    AuthSessionState.Unconfigured -> FirebaseUnconfiguredScreen()
                    AuthSessionState.SignedOut -> AuthGatewayScreen(
                        uiState = authUiState,
                        onSignIn = authViewModel::signInWithEmail,
                        onSignUp = authViewModel::signUpWithEmail,
                        onGoogleToken = authViewModel::signInWithGoogleToken,
                        onResetPassword = authViewModel::sendPasswordReset,
                        onClearMessages = authViewModel::clearMessages
                    )
                    is AuthSessionState.EmailVerificationRequired -> EmailVerificationScreen(
                        email = session.user.email ?: "",
                        uiState = authUiState,
                        onRefreshStatus = authViewModel::refreshVerificationStatus,
                        onResendEmail = authViewModel::resendVerificationEmail,
                        onSignOut = authViewModel::signOut
                    )
                    is AuthSessionState.SignedIn -> {
                        val currentProfile = profile
                        if (currentProfile == null) {
                            ProfileOnboardingScreen(
                                uiState = authUiState,
                                onSubmitProfile = { displayName, username, commune, birthYear, bio, interests ->
                                    authViewModel.createInitialProfile(
                                        uid = session.user.uid,
                                        email = session.user.email ?: "",
                                        emailVerified = session.user.isEmailVerified,
                                        displayName = displayName,
                                        username = username,
                                        commune = commune,
                                        birthYear = birthYear,
                                        bio = bio,
                                        interests = interests
                                    )
                                },
                                onSignOut = authViewModel::signOut
                            )
                        } else {
                            val activitiesViewModel: ActivitiesViewModel = viewModel(
                                key = "activities_${currentProfile.uid}",
                                factory = simpleFactory {
                                    ActivitiesViewModel(
                                        currentUid = currentProfile.uid,
                                        activityRepository = container.activityRepository,
                                        userRepository = container.userRepository
                                    )
                                }
                            )
                            val messagingViewModel: MessagingViewModel = viewModel(
                                key = "messaging_${currentProfile.uid}",
                                factory = simpleFactory {
                                    MessagingViewModel(
                                        appContext = applicationContext,
                                        currentUid = currentProfile.uid,
                                        currentDisplayName = currentProfile.displayName,
                                        messagingRepository = container.messagingRepository,
                                        notificationRepository = container.notificationRepository,
                                        userRepository = container.userRepository,
                                        mediaCacheManager = container.mediaCacheManager,
                                        voiceRecorderHelper = container.voiceRecorderHelper,
                                        voicePlayerHelper = container.voicePlayerHelper
                                    )
                                }
                            )
                            val feedViewModel: FeedViewModel = viewModel(
                                key = "feed_${currentProfile.uid}",
                                factory = simpleFactory {
                                    FeedViewModel(
                                        appContext = applicationContext,
                                        currentUid = currentProfile.uid,
                                        currentDisplayName = currentProfile.displayName,
                                        feedRepository = container.feedRepository,
                                        activityRepository = container.activityRepository,
                                        userRepository = container.userRepository,
                                        mediaCacheManager = container.mediaCacheManager
                                    )
                                }
                            )
                            val reviewModerationViewModel: ReviewModerationViewModel = viewModel(
                                key = "reviews_${currentProfile.uid}",
                                factory = simpleFactory {
                                    ReviewModerationViewModel(
                                        currentUid = currentProfile.uid,
                                        currentDisplayName = currentProfile.displayName,
                                        reviewRepository = container.reviewRepository,
                                        userRepository = container.userRepository
                                    )
                                }
                            )
                            val activities by homeViewModel.activities.collectAsStateWithLifecycle()
                            val cacheBytes by homeViewModel.cacheBytes.collectAsStateWithLifecycle()
                            val pendingUploads by homeViewModel.pendingUploadsCount.collectAsStateWithLifecycle()
                            val homeStatus by homeViewModel.status.collectAsStateWithLifecycle()

                            val deepLink = deepLinkState.value

                            AlonMainScaffold(
                                profile = currentProfile,
                                activities = activities,
                                activitiesViewModel = activitiesViewModel,
                                messagingViewModel = messagingViewModel,
                                feedViewModel = feedViewModel,
                                reviewModerationViewModel = reviewModerationViewModel,
                                preferences = preferences,
                                cacheBytes = cacheBytes,
                                pendingUploadsCount = pendingUploads,
                                status = homeStatus,
                                initialDeepLinkType = deepLink?.first,
                                initialDeepLinkId = deepLink?.second,
                                onRefresh = {
                                    homeViewModel.refreshActivities()
                                    feedViewModel.refreshPurge()
                                },
                                onThemeChange = { mode ->
                                    homeViewModel.setThemeMode(currentProfile.uid, mode)
                                },
                                onUpdateProfile = { name, commune, bio, interests, favs, photoUrl, visibility ->
                                    homeViewModel.updateProfile(
                                        currentProfile.uid,
                                        name,
                                        commune,
                                        bio,
                                        interests,
                                        favs,
                                        photoUrl,
                                        visibility
                                    )
                                },
                                onClearCache = homeViewModel::clearLocalMediaCache,
                                onSignOut = homeViewModel::signOut,
                                onDeleteAccount = {
                                    homeViewModel.deleteAccount(currentProfile.uid, currentProfile.username)
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        InputSanitizers.sanitizeDeepLink(
            intent.getStringExtra("targetType"),
            intent.getStringExtra("targetId")
        )?.let { sanitized ->
            deepLinkState.value = sanitized
        }
    }
}

private inline fun <reified VM : ViewModel> simpleFactory(crossinline creator: () -> VM): ViewModelProvider.Factory {
    return object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T = creator() as T
    }
}
