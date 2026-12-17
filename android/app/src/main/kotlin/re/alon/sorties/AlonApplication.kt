package re.alon.sorties

import android.app.Application
import org.osmdroid.config.Configuration
import re.alon.sorties.data.local.AlonDatabase
import re.alon.sorties.data.local.MediaCacheManager
import re.alon.sorties.data.local.OfflineSyncWorker
import re.alon.sorties.data.local.PreferencesDataStore
import re.alon.sorties.data.media.VoicePlayerHelper
import re.alon.sorties.data.media.VoiceRecorderHelper
import re.alon.sorties.data.remote.AlonNotificationChannels
import re.alon.sorties.data.remote.FirebaseProvider
import re.alon.sorties.data.repository.ActivityRepository
import re.alon.sorties.data.repository.AuthRepository
import re.alon.sorties.data.repository.FeedRepository
import re.alon.sorties.data.repository.MessagingRepository
import re.alon.sorties.data.repository.NotificationRepository
import re.alon.sorties.data.repository.ReviewRepository
import re.alon.sorties.data.repository.UserRepository
import java.io.File

class AppContainer(application: Application) {
    val database: AlonDatabase = AlonDatabase.getInstance(application)
    val preferencesDataStore: PreferencesDataStore = PreferencesDataStore(application)
    val mediaCacheManager: MediaCacheManager = MediaCacheManager(application, database.mediaCacheDao())
    val authRepository: AuthRepository = AuthRepository()
    val userRepository: UserRepository = UserRepository(preferencesDataStore)
    val activityRepository: ActivityRepository = ActivityRepository(database.activityCacheDao())
    val messagingRepository: MessagingRepository = MessagingRepository(
        appContext = application,
        messagingCacheDao = database.messagingCacheDao(),
        mediaCacheDao = database.mediaCacheDao(),
        pendingUploadDao = database.pendingUploadDao(),
        userRepository = userRepository
    )
    val feedRepository: FeedRepository = FeedRepository(
        appContext = application,
        mediaCacheManager = mediaCacheManager
    )
    val reviewRepository: ReviewRepository = ReviewRepository()
    val notificationRepository: NotificationRepository = NotificationRepository()
    val voiceRecorderHelper: VoiceRecorderHelper = VoiceRecorderHelper(application)
    val voicePlayerHelper: VoicePlayerHelper = VoicePlayerHelper()
}

class AlonApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        Configuration.getInstance().apply {
            userAgentValue = BuildConfig.APPLICATION_ID
            osmdroidBasePath = File(cacheDir, "osmdroid").apply { mkdirs() }
            osmdroidTileCache = File(osmdroidBasePath, "tiles").apply { mkdirs() }
        }
        AlonNotificationChannels.ensureCreated(this)
        FirebaseProvider.initialize(this)
        container = AppContainer(this)
        OfflineSyncWorker.scheduleWhenConnected(this)
    }
}
