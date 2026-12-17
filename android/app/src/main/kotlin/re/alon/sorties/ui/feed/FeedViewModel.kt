package re.alon.sorties.ui.feed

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
import re.alon.sorties.data.repository.ActivityRepository
import re.alon.sorties.data.repository.FeedRepository
import re.alon.sorties.data.repository.UserRepository
import re.alon.sorties.domain.model.CommentItem
import re.alon.sorties.domain.model.PostItem
import re.alon.sorties.domain.model.ReactionItem
import re.alon.sorties.domain.model.StoryItem
import re.alon.sorties.domain.model.StoryViewItem
import re.alon.sorties.domain.model.UserPublicProfile
import java.io.File
import java.util.UUID

data class FeedUiFeedback(
    val isPublishing: Boolean = false,
    val error: String? = null,
    val info: String? = null
)

data class AuthorStoryGroup(
    val authorId: String,
    val authorProfile: UserPublicProfile?,
    val stories: List<StoryItem>
)

@OptIn(ExperimentalCoroutinesApi::class)
class FeedViewModel(
    private val appContext: Context,
    private val currentUid: String,
    private val currentDisplayName: String,
    private val feedRepository: FeedRepository,
    private val activityRepository: ActivityRepository,
    private val userRepository: UserRepository,
    private val mediaCacheManager: MediaCacheManager
) : ViewModel() {

    private val _feedback = MutableStateFlow(FeedUiFeedback())
    val feedback: StateFlow<FeedUiFeedback> = _feedback.asStateFlow()

    private val _authorProfiles = MutableStateFlow<Map<String, UserPublicProfile>>(emptyMap())
    val authorProfiles: StateFlow<Map<String, UserPublicProfile>> = _authorProfiles.asStateFlow()

    private val _selectedPostForComments = MutableStateFlow<PostItem?>(null)
    val selectedPostForComments: StateFlow<PostItem?> = _selectedPostForComments.asStateFlow()

    private val _activeStoryId = MutableStateFlow<String?>(null)

    private val _selectedStoryViewers = MutableStateFlow<List<StoryViewItem>>(emptyList())
    val selectedStoryViewers: StateFlow<List<StoryViewItem>> = _selectedStoryViewers.asStateFlow()

    private val blockedIds = userRepository.observeBlockedUserIds(currentUid)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    private val rawStories = feedRepository.observeActiveStories()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val activeStories: StateFlow<List<StoryItem>> = combine(rawStories, blockedIds) { list, blocked ->
        FeedRepository.filterActiveStories(list, blocked)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val storyGroups: StateFlow<List<AuthorStoryGroup>> = combine(
        activeStories,
        authorProfiles
    ) { stories, profiles ->
        stories.groupBy { it.authorId }
            .entries
            .sortedWith(compareByDescending<Map.Entry<String, List<StoryItem>>> { it.key == currentUid }
                .thenByDescending { entry -> entry.value.maxOfOrNull { it.createdAtEpochMs } ?: 0L })
            .map { (authorId, items) ->
                AuthorStoryGroup(
                    authorId = authorId,
                    authorProfile = profiles[authorId],
                    stories = items.sortedBy { it.createdAtEpochMs }
                )
            }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val rawPosts = feedRepository.observeFeedPosts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val posts: StateFlow<List<PostItem>> = combine(rawPosts, blockedIds) { list, blocked ->
        FeedRepository.filterVisiblePosts(list, blocked)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val likedPostIds: StateFlow<Set<String>> = feedRepository.observeMyLikedPostIds(currentUid)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    val selectedPostComments: StateFlow<List<CommentItem>> = _selectedPostForComments
        .flatMapLatest { post ->
            if (post == null) flowOf(emptyList()) else feedRepository.observeComments(post.id)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val activeStoryReactions: StateFlow<List<ReactionItem>> = _activeStoryId
        .flatMapLatest { storyId ->
            if (storyId == null) flowOf(emptyList()) else feedRepository.observeStoryReactions(storyId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        viewModelScope.launch {
            feedRepository.purgeExpiredLocalStories()
        }
        viewModelScope.launch {
            activeStories.collect { list ->
                ensureProfilesLoaded(list.map { it.authorId })
            }
        }
        viewModelScope.launch {
            posts.collect { list ->
                ensureProfilesLoaded(list.map { it.authorId })
            }
        }
        viewModelScope.launch {
            selectedPostComments.collect { list ->
                ensureProfilesLoaded(list.map { it.authorId })
            }
        }
        viewModelScope.launch {
            _selectedStoryViewers.collect { list ->
                ensureProfilesLoaded(list.map { it.viewerId })
            }
        }
    }

    private fun ensureProfilesLoaded(uids: List<String>) {
        val missing = uids.distinct().filter { it.isNotBlank() && !_authorProfiles.value.containsKey(it) }
        if (missing.isEmpty()) return
        viewModelScope.launch {
            val updated = _authorProfiles.value.toMutableMap()
            missing.forEach { uid ->
                userRepository.fetchPublicProfile(uid).onSuccess { prof ->
                    updated[uid] = prof
                }
            }
            _authorProfiles.value = updated
        }
    }

    fun refreshPurge() {
        viewModelScope.launch {
            feedRepository.purgeExpiredLocalStories()
        }
    }

    fun publishStory(
        photoUri: Uri?,
        externalImageUrl: String,
        caption: String,
        emojis: List<String>,
        approximateCommune: String,
        activityId: String,
        onPublished: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _feedback.update { it.copy(isPublishing = true, error = null, info = null) }
            val localFile: File? = if (photoUri != null) {
                val target = mediaCacheManager.resolveLocalFile(
                    mediaId = "story_${UUID.randomUUID().toString().replace("-", "").take(16)}",
                    extension = "jpg",
                    isTemporaryStory = true
                )
                val compressed = LocalImageHelper.copyAndCompressToPrivateFile(appContext, photoUri, target)
                if (compressed.isFailure) {
                    _feedback.update {
                        it.copy(isPublishing = false, error = compressed.exceptionOrNull()?.localizedMessage)
                    }
                    return@launch
                }
                compressed.getOrNull()
            } else {
                null
            }

            feedRepository.createStory(
                authorId = currentUid,
                localFile = localFile,
                externalImageUrl = externalImageUrl,
                caption = caption,
                emojis = emojis,
                approximateCommune = approximateCommune,
                activityId = activityId
            ).onSuccess {
                _feedback.update { it.copy(isPublishing = false, info = "Story publiée pour 24h !") }
                onPublished()
            }.onFailure { err ->
                _feedback.update { it.copy(isPublishing = false, error = err.localizedMessage) }
            }
        }
    }

    fun onStoryDisplayed(story: StoryItem) {
        _activeStoryId.value = story.id
        viewModelScope.launch {
            feedRepository.markStoryViewed(story, currentUid)
            if (story.authorId == currentUid) {
                feedRepository.fetchStoryViewers(story.id)
                    .onSuccess { _selectedStoryViewers.value = it }
            } else {
                _selectedStoryViewers.value = emptyList()
            }
        }
    }

    fun closeStoryViewer() {
        _activeStoryId.value = null
        _selectedStoryViewers.value = emptyList()
    }

    fun reactToStory(story: StoryItem, emoji: String) {
        viewModelScope.launch {
            feedRepository.reactToStory(story, currentUid, emoji)
                .onFailure { err -> _feedback.update { it.copy(error = err.localizedMessage) } }
        }
    }

    fun deleteStory(storyId: String) {
        viewModelScope.launch {
            feedRepository.deleteStory(storyId)
                .onSuccess {
                    _feedback.update { it.copy(info = "Story supprimée.") }
                }
                .onFailure { err -> _feedback.update { it.copy(error = err.localizedMessage) } }
        }
    }

    fun publishPost(
        description: String,
        photoUris: List<Uri>,
        externalPhotoUrl: String,
        commune: String,
        activityId: String,
        onPublished: () -> Unit = {}
    ) {
        viewModelScope.launch {
            _feedback.update { it.copy(isPublishing = true, error = null, info = null) }
            val localFiles = mutableListOf<File>()
            for (uri in photoUris.take(4)) {
                val target = mediaCacheManager.resolveLocalFile(
                    mediaId = "post_${UUID.randomUUID().toString().replace("-", "").take(16)}",
                    extension = "jpg",
                    isTemporaryStory = false
                )
                val compressed = LocalImageHelper.copyAndCompressToPrivateFile(appContext, uri, target)
                if (compressed.isFailure) {
                    _feedback.update {
                        it.copy(isPublishing = false, error = compressed.exceptionOrNull()?.localizedMessage)
                    }
                    return@launch
                }
                compressed.getOrNull()?.let { localFiles += it }
            }

            feedRepository.createPost(
                authorId = currentUid,
                description = description,
                localPhotoFiles = localFiles,
                externalPhotoUrl = externalPhotoUrl,
                commune = commune,
                activityId = activityId
            ).onSuccess {
                _feedback.update { it.copy(isPublishing = false, info = "Souvenir publié !") }
                onPublished()
            }.onFailure { err ->
                _feedback.update { it.copy(isPublishing = false, error = err.localizedMessage) }
            }
        }
    }

    fun togglePostLike(post: PostItem) {
        viewModelScope.launch {
            feedRepository.togglePostLike(post, currentUid, currentDisplayName)
                .onFailure { err -> _feedback.update { it.copy(error = err.localizedMessage) } }
        }
    }

    fun deletePost(postId: String) {
        viewModelScope.launch {
            feedRepository.deletePost(postId)
                .onSuccess {
                    if (_selectedPostForComments.value?.id == postId) {
                        _selectedPostForComments.value = null
                    }
                    _feedback.update { it.copy(info = "Publication supprimée.") }
                }
                .onFailure { err -> _feedback.update { it.copy(error = err.localizedMessage) } }
        }
    }

    fun openComments(post: PostItem?) {
        _selectedPostForComments.value = post
    }

    fun addComment(post: PostItem, rawText: String) {
        viewModelScope.launch {
            feedRepository.addComment(post, currentUid, currentDisplayName, rawText)
                .onFailure { err -> _feedback.update { it.copy(error = err.localizedMessage) } }
        }
    }

    fun deleteComment(postId: String, commentId: String) {
        viewModelScope.launch {
            feedRepository.deleteComment(postId, commentId)
                .onFailure { err -> _feedback.update { it.copy(error = err.localizedMessage) } }
        }
    }

    fun reportContent(targetType: String, targetId: String, reason: String, details: String) {
        viewModelScope.launch {
            userRepository.submitReport(currentUid, targetType, targetId, reason, details)
                .onSuccess {
                    _feedback.update { it.copy(info = "Signalement envoyé à la modération.") }
                }
                .onFailure { err -> _feedback.update { it.copy(error = err.localizedMessage) } }
        }
    }

    fun clearFeedback() {
        _feedback.update { it.copy(error = null, info = null) }
    }
}
