package re.alon.sorties.ui.messaging

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import re.alon.sorties.data.local.MediaCacheManager
import re.alon.sorties.data.media.LocalImageHelper
import re.alon.sorties.data.media.VoicePlayerHelper
import re.alon.sorties.data.media.VoiceRecorderHelper
import re.alon.sorties.data.media.VoicePlaybackState
import re.alon.sorties.data.remote.AlonNotificationChannels
import re.alon.sorties.data.repository.MessagingRepository
import re.alon.sorties.data.repository.NotificationRepository
import re.alon.sorties.data.repository.UserRepository
import re.alon.sorties.domain.model.ChatMessage
import re.alon.sorties.domain.model.ConversationMemberInfo
import re.alon.sorties.domain.model.ConversationSummary
import re.alon.sorties.domain.model.ConversationType
import re.alon.sorties.domain.model.MessageType
import re.alon.sorties.domain.model.NotificationItemModel
import re.alon.sorties.domain.model.UserPublicProfile
import java.util.UUID

data class MessagingUiFeedback(
    val isSending: Boolean = false,
    val isRecordingVoice: Boolean = false,
    val error: String? = null,
    val info: String? = null
)

@OptIn(ExperimentalCoroutinesApi::class)
class MessagingViewModel(
    private val appContext: Context,
    private val currentUid: String,
    private val currentDisplayName: String,
    private val messagingRepository: MessagingRepository,
    private val notificationRepository: NotificationRepository,
    private val userRepository: UserRepository,
    private val mediaCacheManager: MediaCacheManager,
    private val voiceRecorderHelper: VoiceRecorderHelper,
    private val voicePlayerHelper: VoicePlayerHelper
) : ViewModel() {

    private val _selectedConversationId = MutableStateFlow<String?>(null)
    val selectedConversationId: StateFlow<String?> = _selectedConversationId.asStateFlow()

    private val _feedback = MutableStateFlow(MessagingUiFeedback())
    val feedback: StateFlow<MessagingUiFeedback> = _feedback.asStateFlow()

    private val _discoverableMembers = MutableStateFlow<List<UserPublicProfile>>(emptyList())
    val discoverableMembers: StateFlow<List<UserPublicProfile>> = _discoverableMembers.asStateFlow()

    private val _memberNames = MutableStateFlow<Map<String, String>>(emptyMap())
    val memberNames: StateFlow<Map<String, String>> = _memberNames.asStateFlow()

    private val liveConversations = messagingRepository.observeMyConversationsLive(currentUid)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val cachedConversations = messagingRepository.observeCachedConversations()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val conversations: StateFlow<List<ConversationSummary>> = combine(
        liveConversations,
        cachedConversations
    ) { live, cached ->
        if (live.isNotEmpty()) live else cached
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val notifications: StateFlow<List<NotificationItemModel>> = notificationRepository
        .observeMyNotifications(currentUid)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val unreadNotificationsCount: StateFlow<Int> = notifications
        .combine(flowOf(Unit)) { list, _ -> list.count { !it.isRead } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val selectedConversation: StateFlow<ConversationSummary?> = _selectedConversationId
        .flatMapLatest { cid ->
            if (cid == null) flowOf(null) else messagingRepository.observeConversation(cid)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val selectedMembers: StateFlow<List<ConversationMemberInfo>> = _selectedConversationId
        .flatMapLatest { cid ->
            if (cid == null) flowOf(emptyList()) else messagingRepository.observeMembers(cid)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val liveMessageSync = _selectedConversationId
        .flatMapLatest { cid ->
            if (cid == null) flowOf(emptyList()) else messagingRepository.observeMessagesLiveSync(cid)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val messages: StateFlow<List<ChatMessage>> = _selectedConversationId
        .flatMapLatest { cid ->
            if (cid == null) flowOf(emptyList()) else messagingRepository.observeCachedMessages(cid)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val voicePlaybackState: StateFlow<VoicePlaybackState> = voicePlayerHelper.playbackState

    init {
        viewModelScope.launch {
            AlonNotificationChannels.syncCurrentFcmToken(currentUid)
        }
        viewModelScope.launch {
            liveMessageSync.collect {}
        }
        viewModelScope.launch {
            selectedMembers.collect { members ->
                val missing = members.map { it.userId }.filter { !_memberNames.value.containsKey(it) }
                if (missing.isNotEmpty()) {
                    val resolved = _memberNames.value.toMutableMap()
                    missing.forEach { uid ->
                        userRepository.fetchPublicProfile(uid).onSuccess { prof ->
                            resolved[uid] = prof.displayName
                        }
                    }
                    _memberNames.value = resolved
                }
            }
        }
    }

    fun selectConversation(conversationId: String?) {
        _selectedConversationId.value = conversationId
        if (conversationId == null) {
            voicePlayerHelper.stop()
        } else {
            viewModelScope.launch {
                messagingRepository.markConversationRead(conversationId, currentUid, messages.value)
            }
        }
    }

    fun markCurrentConversationRead() {
        val cid = _selectedConversationId.value ?: return
        viewModelScope.launch {
            messagingRepository.markConversationRead(cid, currentUid, messages.value)
        }
    }

    fun loadDiscoverableMembers() {
        viewModelScope.launch {
            userRepository.fetchDiscoverableMembers(currentUid)
                .onSuccess { _discoverableMembers.value = it }
                .onFailure { err -> _feedback.update { it.copy(error = err.localizedMessage) } }
        }
    }

    fun startPrivateConversation(otherProfile: UserPublicProfile, onOpened: (String) -> Unit) {
        viewModelScope.launch {
            _feedback.update { it.copy(isSending = true, error = null) }
            messagingRepository.startOrOpenPrivateConversation(currentUid, otherProfile)
                .onSuccess { cid ->
                    _selectedConversationId.value = cid
                    _feedback.update { it.copy(isSending = false) }
                    onOpened(cid)
                }
                .onFailure { err ->
                    _feedback.update { it.copy(isSending = false, error = err.localizedMessage) }
                }
        }
    }

    fun sendTextMessage(rawText: String, replyToMessageId: String) {
        val cid = _selectedConversationId.value ?: return
        val convType = selectedConversation.value?.type ?: ConversationType.ACTIVITY_GROUP
        val recipients = selectedMembers.value.map { it.userId }
        viewModelScope.launch {
            _feedback.update { it.copy(isSending = true, error = null, info = null) }
            messagingRepository.sendTextMessage(
                conversationId = cid,
                senderId = currentUid,
                senderName = currentDisplayName,
                rawText = rawText,
                replyToMessageId = replyToMessageId,
                conversationType = convType,
                recipientIds = recipients
            ).onSuccess {
                _feedback.update { it.copy(isSending = false) }
            }.onFailure { err ->
                _feedback.update {
                    it.copy(
                        isSending = false,
                        error = err.localizedMessage ?: "Envoi mis en file d'attente hors connexion."
                    )
                }
            }
        }
    }

    fun sendPhotoUri(uri: Uri, caption: String, replyToMessageId: String) {
        val cid = _selectedConversationId.value ?: return
        val convType = selectedConversation.value?.type ?: ConversationType.ACTIVITY_GROUP
        val recipients = selectedMembers.value.map { it.userId }
        viewModelScope.launch {
            _feedback.update { it.copy(isSending = true, error = null, info = null) }
            val destFile = mediaCacheManager.resolveLocalFile(
                mediaId = "img_${UUID.randomUUID().toString().replace("-", "").take(16)}",
                extension = "jpg",
                isTemporaryStory = false
            )
            val copied = LocalImageHelper.copyAndCompressToPrivateFile(appContext, uri, destFile)
            if (copied.isFailure) {
                _feedback.update {
                    it.copy(isSending = false, error = copied.exceptionOrNull()?.localizedMessage)
                }
                return@launch
            }
            messagingRepository.sendLocalMediaMessage(
                conversationId = cid,
                senderId = currentUid,
                senderName = currentDisplayName,
                type = MessageType.IMAGE,
                localFile = copied.getOrThrow(),
                mimeType = "image/jpeg",
                durationSec = 0,
                caption = caption,
                replyToMessageId = replyToMessageId,
                conversationType = convType,
                recipientIds = recipients
            ).onSuccess {
                _feedback.update { it.copy(isSending = false) }
            }.onFailure { err ->
                _feedback.update { it.copy(isSending = false, error = err.localizedMessage) }
            }
        }
    }

    fun startVoiceRecording() {
        val destFile = mediaCacheManager.resolveLocalFile(
            mediaId = "voice_${UUID.randomUUID().toString().replace("-", "").take(16)}",
            extension = "m4a",
            isTemporaryStory = false
        )
        voiceRecorderHelper.startRecording(destFile)
            .onSuccess {
                _feedback.update { it.copy(isRecordingVoice = true, error = null) }
            }
            .onFailure { err ->
                _feedback.update {
                    it.copy(
                        isRecordingVoice = false,
                        error = err.localizedMessage ?: "Impossible de démarrer le micro."
                    )
                }
            }
    }

    fun stopAndSendVoiceRecording(replyToMessageId: String) {
        val cid = _selectedConversationId.value ?: return
        val convType = selectedConversation.value?.type ?: ConversationType.ACTIVITY_GROUP
        val recipients = selectedMembers.value.map { it.userId }
        val clipResult = voiceRecorderHelper.stopAndFinalize()
        _feedback.update { it.copy(isRecordingVoice = false) }
        if (clipResult.isFailure) {
            _feedback.update { it.copy(error = clipResult.exceptionOrNull()?.localizedMessage) }
            return
        }
        val clip = clipResult.getOrThrow()
        viewModelScope.launch {
            _feedback.update { it.copy(isSending = true, error = null) }
            messagingRepository.sendLocalMediaMessage(
                conversationId = cid,
                senderId = currentUid,
                senderName = currentDisplayName,
                type = MessageType.VOICE,
                localFile = clip.file,
                mimeType = "audio/mp4",
                durationSec = clip.durationSec,
                caption = "",
                replyToMessageId = replyToMessageId,
                conversationType = convType,
                recipientIds = recipients
            ).onSuccess {
                _feedback.update { it.copy(isSending = false) }
            }.onFailure { err ->
                _feedback.update { it.copy(isSending = false, error = err.localizedMessage) }
            }
        }
    }

    fun cancelVoiceRecording() {
        voiceRecorderHelper.cancelRecording()
        _feedback.update { it.copy(isRecordingVoice = false) }
    }

    fun toggleVoicePlayback(message: ChatMessage) {
        val source = message.localMediaPath.ifBlank { message.mediaUrl }
        voicePlayerHelper.togglePlay(message.id, source)
    }

    fun deleteMessage(messageId: String) {
        val cid = _selectedConversationId.value ?: return
        viewModelScope.launch {
            messagingRepository.deleteMessage(cid, messageId)
                .onFailure { err -> _feedback.update { it.copy(error = err.localizedMessage) } }
        }
    }

    fun toggleReaction(messageId: String, emoji: String) {
        val cid = _selectedConversationId.value ?: return
        viewModelScope.launch {
            messagingRepository.toggleMessageReaction(cid, messageId, currentUid, emoji)
                .onFailure { err -> _feedback.update { it.copy(error = err.localizedMessage) } }
        }
    }

    fun toggleMute(conversationId: String, currentlyMuted: Boolean) {
        viewModelScope.launch {
            messagingRepository.toggleMute(conversationId, currentUid, !currentlyMuted)
                .onSuccess {
                    _feedback.update {
                        it.copy(
                            info = if (!currentlyMuted) "Notifications de cette discussion coupées." else "Notifications réactivées."
                        )
                    }
                }
                .onFailure { err -> _feedback.update { it.copy(error = err.localizedMessage) } }
        }
    }

    fun markNotificationRead(notificationId: String) {
        viewModelScope.launch {
            notificationRepository.markAsRead(notificationId)
        }
    }

    fun markAllNotificationsRead() {
        viewModelScope.launch {
            notificationRepository.markAllAsRead(notifications.value)
        }
    }

    fun deleteNotification(notificationId: String) {
        viewModelScope.launch {
            notificationRepository.deleteNotification(notificationId)
        }
    }

    fun clearFeedback() {
        _feedback.update { it.copy(error = null, info = null) }
    }

    override fun onCleared() {
        super.onCleared()
        voiceRecorderHelper.cancelRecording()
        voicePlayerHelper.stop()
    }
}
