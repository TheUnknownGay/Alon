package re.alon.sorties.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import re.alon.sorties.domain.model.ActivityCategory
import re.alon.sorties.domain.model.ActivityOuting
import re.alon.sorties.domain.model.OrganizerRatingSummary
import re.alon.sorties.domain.model.PostItem
import re.alon.sorties.domain.model.ProfileVisibility
import re.alon.sorties.domain.model.ReunionCommune
import re.alon.sorties.domain.model.ThemeMode
import re.alon.sorties.domain.model.UserPreferencesModel
import re.alon.sorties.domain.model.UserPublicProfile
import re.alon.sorties.ui.activities.ActivitiesViewModel
import re.alon.sorties.ui.activities.ActivityDetailScreen
import re.alon.sorties.ui.activities.ActivitySummaryCard
import re.alon.sorties.ui.activities.CreateOrEditActivityScreen
import re.alon.sorties.ui.activities.ExploreActivitiesScreen
import re.alon.sorties.ui.feed.AuthorStoryGroup
import re.alon.sorties.ui.feed.CommentsDialog
import re.alon.sorties.ui.feed.CreatePostDialog
import re.alon.sorties.ui.feed.CreateStoryDialog
import re.alon.sorties.ui.feed.FeedUiFeedback
import re.alon.sorties.ui.feed.FeedViewModel
import re.alon.sorties.ui.feed.PostCard
import re.alon.sorties.ui.feed.StoriesCarouselRow
import re.alon.sorties.ui.feed.StoryViewerDialog
import re.alon.sorties.ui.messaging.ChatRoomScreen
import re.alon.sorties.ui.messaging.ConversationsListScreen
import re.alon.sorties.ui.messaging.MessagingViewModel
import re.alon.sorties.ui.navigation.AlonRoutes
import re.alon.sorties.ui.navigation.MainTab
import re.alon.sorties.ui.notifications.NotificationsScreen
import re.alon.sorties.ui.profile.MemberProfileScreen
import re.alon.sorties.ui.reviews.ModerationCenterScreen
import re.alon.sorties.ui.reviews.OrganizerRatingBreakdownCard
import re.alon.sorties.ui.reviews.ReviewModerationViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlonMainScaffold(
    profile: UserPublicProfile,
    activities: List<ActivityOuting>,
    activitiesViewModel: ActivitiesViewModel,
    messagingViewModel: MessagingViewModel,
    feedViewModel: FeedViewModel,
    reviewModerationViewModel: ReviewModerationViewModel,
    preferences: UserPreferencesModel,
    cacheBytes: Long,
    pendingUploadsCount: Int,
    status: HomeStatusState,
    initialDeepLinkType: String? = null,
    initialDeepLinkId: String? = null,
    onRefresh: () -> Unit,
    onThemeChange: (ThemeMode) -> Unit,
    onUpdateProfile: (String, String, String, List<String>, List<String>, String, ProfileVisibility) -> Unit,
    onClearCache: () -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccount: () -> Unit
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val filteredActivities by activitiesViewModel.filteredActivities.collectAsStateWithLifecycle()
    val filter by activitiesViewModel.filter.collectAsStateWithLifecycle()
    val favoriteIds by activitiesViewModel.favoriteIds.collectAsStateWithLifecycle()
    val selectedActivity by activitiesViewModel.selectedActivity.collectAsStateWithLifecycle()
    val selectedParticipants by activitiesViewModel.selectedParticipants.collectAsStateWithLifecycle()
    val selectedMember by activitiesViewModel.selectedMemberProfile.collectAsStateWithLifecycle()
    val activityFeedback by activitiesViewModel.feedback.collectAsStateWithLifecycle()

    val conversations by messagingViewModel.conversations.collectAsStateWithLifecycle()
    val discoverableMembers by messagingViewModel.discoverableMembers.collectAsStateWithLifecycle()
    val selectedConversation by messagingViewModel.selectedConversation.collectAsStateWithLifecycle()
    val selectedMembers by messagingViewModel.selectedMembers.collectAsStateWithLifecycle()
    val memberNames by messagingViewModel.memberNames.collectAsStateWithLifecycle()
    val chatMessages by messagingViewModel.messages.collectAsStateWithLifecycle()
    val messagingFeedback by messagingViewModel.feedback.collectAsStateWithLifecycle()
    val voicePlayback by messagingViewModel.voicePlaybackState.collectAsStateWithLifecycle()
    val notifications by messagingViewModel.notifications.collectAsStateWithLifecycle()
    val unreadNotifCount by messagingViewModel.unreadNotificationsCount.collectAsStateWithLifecycle()
    val unreadMessagesCount = remember(conversations) { conversations.count { it.hasUnread } }

    val storyGroups by feedViewModel.storyGroups.collectAsStateWithLifecycle()
    val feedPosts by feedViewModel.posts.collectAsStateWithLifecycle()
    val likedPostIds by feedViewModel.likedPostIds.collectAsStateWithLifecycle()
    val authorProfiles by feedViewModel.authorProfiles.collectAsStateWithLifecycle()
    val selectedPostForComments by feedViewModel.selectedPostForComments.collectAsStateWithLifecycle()
    val selectedPostComments by feedViewModel.selectedPostComments.collectAsStateWithLifecycle()
    val activeStoryReactions by feedViewModel.activeStoryReactions.collectAsStateWithLifecycle()
    val selectedStoryViewers by feedViewModel.selectedStoryViewers.collectAsStateWithLifecycle()
    val feedFeedback by feedViewModel.feedback.collectAsStateWithLifecycle()

    val activityReviews by reviewModerationViewModel.activityReviews.collectAsStateWithLifecycle()
    val organizerReviews by reviewModerationViewModel.organizerReviews.collectAsStateWithLifecycle()
    val organizerRatingSummary by reviewModerationViewModel.organizerRatingSummary.collectAsStateWithLifecycle()
    val myRatingSummary by reviewModerationViewModel.myRatingSummary.collectAsStateWithLifecycle()
    val reviewerProfiles by reviewModerationViewModel.resolvedProfiles.collectAsStateWithLifecycle()
    val reviewFeedback by reviewModerationViewModel.feedback.collectAsStateWithLifecycle()
    val blockedUsers by reviewModerationViewModel.blockedUsers.collectAsStateWithLifecycle()
    val myReports by reviewModerationViewModel.mySubmittedReports.collectAsStateWithLifecycle()
    val isAdmin by reviewModerationViewModel.isAdmin.collectAsStateWithLifecycle()
    val adminReports by reviewModerationViewModel.adminReports.collectAsStateWithLifecycle()

    var showCreateStory by remember { mutableStateOf(false) }
    var showCreatePost by remember { mutableStateOf(false) }
    var viewingStoryAuthorId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(selectedActivity?.id) {
        reviewModerationViewModel.selectActivity(selectedActivity?.id)
    }
    LaunchedEffect(selectedMember?.uid) {
        reviewModerationViewModel.selectOrganizer(selectedMember?.uid)
    }

    val activityTitleMap = remember(activities) { activities.associate { it.id to it.title } }
    val activeViewingGroup = remember(viewingStoryAuthorId, storyGroups) {
        viewingStoryAuthorId?.let { aid -> storyGroups.firstOrNull { it.authorId == aid } }
    }

    LaunchedEffect(initialDeepLinkType, initialDeepLinkId) {
        if (!initialDeepLinkId.isNullOrBlank()) {
            when (initialDeepLinkType) {
                "conversation" -> {
                    messagingViewModel.selectConversation(initialDeepLinkId)
                    navController.navigate(AlonRoutes.CHAT_ROOM)
                }
                "activity" -> {
                    activitiesViewModel.selectActivity(initialDeepLinkId)
                    navController.navigate(AlonRoutes.ACTIVITY_DETAIL)
                }
                "post" -> {
                    feedPosts.firstOrNull { it.id == initialDeepLinkId }?.let { post ->
                        feedViewModel.openComments(post)
                    }
                }
            }
        }
    }

    LaunchedEffect(activityFeedback.lastCreatedActivityId) {
        val createdId = activityFeedback.lastCreatedActivityId ?: return@LaunchedEffect
        activitiesViewModel.selectActivity(createdId)
        activitiesViewModel.clearFeedback()
        navController.navigate(AlonRoutes.ACTIVITY_DETAIL)
    }

    val showMainChrome = currentRoute in MainTab.entries.map { it.route }

    Scaffold(
        topBar = {
            if (showMainChrome) {
                TopAppBar(
                    title = {
                        Column {
                            Text("Alon", style = MaterialTheme.typography.titleLarge)
                            Text(
                                text = profile.commune,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    actions = {
                        if (currentRoute == MainTab.ACCUEIL.route || currentRoute == MainTab.EXPLORER.route) {
                            IconButton(
                                onClick = {
                                    onRefresh()
                                    activitiesViewModel.refresh()
                                }
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = "Actualiser")
                            }
                        }
                        if (currentRoute == MainTab.ACCUEIL.route) {
                            IconButton(
                                onClick = { navController.navigate(AlonRoutes.NOTIFICATIONS) }
                            ) {
                                BadgedBox(
                                    badge = {
                                        if (unreadNotifCount > 0) {
                                            Badge { Text(unreadNotifCount.toString()) }
                                        }
                                    }
                                ) {
                                    Icon(
                                        Icons.Rounded.Notifications,
                                        contentDescription = "Centre de notifications"
                                    )
                                }
                            }
                        }
                    }
                )
            }
        },
        bottomBar = {
            if (showMainChrome) {
                NavigationBar {
                    MainTab.entries.forEach { tab ->
                        val selected = currentRoute == tab.route
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(tab.route) {
                                    popUpTo(MainTab.ACCUEIL.route) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = {
                                if (tab == MainTab.MESSAGES && unreadMessagesCount > 0) {
                                    BadgedBox(
                                        badge = { Badge { Text(unreadMessagesCount.toString()) } }
                                    ) {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.labelFr
                                        )
                                    }
                                } else {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.labelFr
                                    )
                                }
                            },
                            label = { Text(tab.labelFr) }
                        )
                    }
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = MainTab.ACCUEIL.route,
            modifier = Modifier.padding(padding)
        ) {
            composable(MainTab.ACCUEIL.route) {
                HomeFeedTab(
                    profile = profile,
                    activities = activities,
                    favoriteIds = favoriteIds,
                    storyGroups = storyGroups,
                    posts = feedPosts,
                    likedPostIds = likedPostIds,
                    authorProfiles = authorProfiles,
                    activityTitleMap = activityTitleMap,
                    feedFeedback = feedFeedback,
                    pendingUploadsCount = pendingUploadsCount,
                    status = status,
                    onCreateStory = { showCreateStory = true },
                    onCreatePost = { showCreatePost = true },
                    onOpenStoryGroup = { group -> viewingStoryAuthorId = group.authorId },
                    onTogglePostLike = feedViewModel::togglePostLike,
                    onOpenComments = feedViewModel::openComments,
                    onDeletePost = feedViewModel::deletePost,
                    onReportPost = { postId, reason, details ->
                        feedViewModel.reportContent("post", postId, reason, details)
                    },
                    onOpenMemberProfile = { uid ->
                        activitiesViewModel.loadMemberProfile(uid)
                        navController.navigate(AlonRoutes.MEMBER_PROFILE)
                    },
                    onToggleFavorite = activitiesViewModel::toggleFavorite,
                    onOpenActivity = { id ->
                        activitiesViewModel.selectActivity(id)
                        navController.navigate(AlonRoutes.ACTIVITY_DETAIL)
                    }
                )
            }
            composable(MainTab.EXPLORER.route) {
                ExploreActivitiesScreen(
                    activities = filteredActivities,
                    filter = filter,
                    favoriteIds = favoriteIds,
                    onFilterChange = activitiesViewModel::updateFilter,
                    onToggleFavorite = activitiesViewModel::toggleFavorite,
                    onOpenActivity = { id ->
                        activitiesViewModel.selectActivity(id)
                        navController.navigate(AlonRoutes.ACTIVITY_DETAIL)
                    }
                )
            }
            composable(MainTab.CREER.route) {
                CreateOrEditActivityScreen(
                    defaultCommune = profile.commune,
                    feedback = activityFeedback,
                    onSubmit = activitiesViewModel::createActivity
                )
            }
            composable(MainTab.MESSAGES.route) {
                ConversationsListScreen(
                    conversations = conversations,
                    discoverableMembers = discoverableMembers,
                    pendingUploadsCount = pendingUploadsCount,
                    onOpenConversation = { cid ->
                        messagingViewModel.selectConversation(cid)
                        navController.navigate(AlonRoutes.CHAT_ROOM)
                    },
                    onLoadMembersForNewDm = messagingViewModel::loadDiscoverableMembers,
                    onStartPrivateChat = { otherMember ->
                        messagingViewModel.startPrivateConversation(otherMember) {
                            navController.navigate(AlonRoutes.CHAT_ROOM)
                        }
                    }
                )
            }
            composable(MainTab.PROFIL.route) {
                val myPosts = remember(feedPosts, profile.uid) {
                    feedPosts.filter { it.authorId == profile.uid }
                }
                val myStoryGroup = remember(storyGroups, profile.uid) {
                    storyGroups.firstOrNull { it.authorId == profile.uid }
                }
                ProfileTab(
                    profile = profile,
                    myPosts = myPosts,
                    myStoryGroup = myStoryGroup,
                    myRatingSummary = myRatingSummary,
                    likedPostIds = likedPostIds,
                    activityTitleMap = activityTitleMap,
                    preferences = preferences,
                    cacheBytes = cacheBytes,
                    status = status,
                    onThemeChange = onThemeChange,
                    onUpdateProfile = onUpdateProfile,
                    onCreateStory = { showCreateStory = true },
                    onCreatePost = { showCreatePost = true },
                    onOpenMyStories = { group -> viewingStoryAuthorId = group.authorId },
                    onOpenActivity = { id ->
                        activitiesViewModel.selectActivity(id)
                        navController.navigate(AlonRoutes.ACTIVITY_DETAIL)
                    },
                    onTogglePostLike = feedViewModel::togglePostLike,
                    onOpenComments = feedViewModel::openComments,
                    onDeletePost = feedViewModel::deletePost,
                    onOpenModeration = { navController.navigate(AlonRoutes.MODERATION) },
                    onClearCache = onClearCache,
                    onSignOut = onSignOut,
                    onDeleteAccount = onDeleteAccount
                )
            }
            composable(AlonRoutes.NOTIFICATIONS) {
                NotificationsScreen(
                    notifications = notifications,
                    onBack = { navController.popBackStack() },
                    onMarkAllRead = messagingViewModel::markAllNotificationsRead,
                    onDeleteNotification = messagingViewModel::deleteNotification,
                    onOpenTarget = { item ->
                        if (!item.isRead) {
                            messagingViewModel.markNotificationRead(item.id)
                        }
                        when (item.targetType) {
                            "conversation" -> {
                                messagingViewModel.selectConversation(item.targetId)
                                navController.navigate(AlonRoutes.CHAT_ROOM)
                            }
                            "activity" -> {
                                activitiesViewModel.selectActivity(item.targetId)
                                navController.navigate(AlonRoutes.ACTIVITY_DETAIL)
                            }
                            "post" -> {
                                navController.popBackStack(MainTab.ACCUEIL.route, inclusive = false)
                                feedPosts.firstOrNull { it.id == item.targetId }?.let { post ->
                                    feedViewModel.openComments(post)
                                }
                            }
                        }
                    }
                )
            }
            composable(AlonRoutes.CHAT_ROOM) {
                ChatRoomScreen(
                    conversation = selectedConversation,
                    members = selectedMembers,
                    memberNames = memberNames,
                    messages = chatMessages,
                    currentUid = profile.uid,
                    feedback = messagingFeedback,
                    playbackState = voicePlayback,
                    onBack = {
                        messagingViewModel.selectConversation(null)
                        navController.popBackStack()
                    },
                    onMarkRead = messagingViewModel::markCurrentConversationRead,
                    onToggleMute = { currentlyMuted ->
                        selectedConversation?.id?.let { cid ->
                            messagingViewModel.toggleMute(cid, currentlyMuted)
                        }
                    },
                    onSendText = messagingViewModel::sendTextMessage,
                    onSendPhotoUri = messagingViewModel::sendPhotoUri,
                    onStartVoice = messagingViewModel::startVoiceRecording,
                    onStopAndSendVoice = messagingViewModel::stopAndSendVoiceRecording,
                    onCancelVoice = messagingViewModel::cancelVoiceRecording,
                    onTogglePlayVoice = messagingViewModel::toggleVoicePlayback,
                    onDeleteMessage = messagingViewModel::deleteMessage,
                    onReact = messagingViewModel::toggleReaction
                )
            }
            composable(AlonRoutes.ACTIVITY_DETAIL) {
                val outing = selectedActivity
                if (outing != null) {
                    ActivityDetailScreen(
                        activity = outing,
                        currentUid = profile.uid,
                        isFavorite = favoriteIds.contains(outing.id),
                        participants = selectedParticipants,
                        reviews = activityReviews,
                        reviewerProfiles = reviewerProfiles,
                        feedback = activityFeedback,
                        reviewFeedback = reviewFeedback,
                        onBack = { navController.popBackStack() },
                        onToggleFavorite = { activitiesViewModel.toggleFavorite(outing.id) },
                        onRequestJoin = { note -> activitiesViewModel.requestParticipation(outing, note) },
                        onAcceptParticipant = { p -> activitiesViewModel.acceptParticipant(outing, p) },
                        onRejectParticipant = { p -> activitiesViewModel.rejectParticipant(outing, p) },
                        onCancelParticipation = { p -> activitiesViewModel.cancelParticipation(outing, p) },
                        onEditActivity = { navController.navigate(AlonRoutes.ACTIVITY_EDIT) },
                        onCompleteActivity = {
                            activitiesViewModel.completeActivity(outing, selectedParticipants)
                        },
                        onCancelActivity = { activitiesViewModel.cancelActivity(outing.id) },
                        onSubmitReview = { overall, orga, comm, punct, acc, welcome, comment, onDone ->
                            reviewModerationViewModel.submitReview(
                                activity = outing,
                                overallRating = overall,
                                organizationRating = orga,
                                communicationRating = comm,
                                punctualityRating = punct,
                                accuracyRating = acc,
                                welcomeRating = welcome,
                                comment = comment,
                                onSubmitted = onDone
                            )
                        },
                        onReportReview = reviewModerationViewModel::reportReview,
                        onOpenMemberProfile = { uid ->
                            activitiesViewModel.loadMemberProfile(uid)
                            navController.navigate(AlonRoutes.MEMBER_PROFILE)
                        },
                        onOpenGroupChat = {
                            messagingViewModel.selectConversation(outing.conversationId)
                            navController.navigate(AlonRoutes.CHAT_ROOM)
                        },
                        onReportActivity = { reason, details ->
                            activitiesViewModel.submitReport("activity", outing.id, reason, details)
                        }
                    )
                }
            }
            composable(AlonRoutes.ACTIVITY_EDIT) {
                val outing = selectedActivity
                if (outing != null) {
                    CreateOrEditActivityScreen(
                        existingActivity = outing,
                        defaultCommune = outing.commune,
                        feedback = activityFeedback,
                        onBack = { navController.popBackStack() },
                        onSubmit = { draft ->
                            activitiesViewModel.updateActivity(outing.id, draft)
                            navController.popBackStack()
                        }
                    )
                }
            }
            composable(AlonRoutes.MEMBER_PROFILE) {
                val member = selectedMember
                if (member != null) {
                    val memberPosts = remember(feedPosts, member.uid) {
                        feedPosts.filter { it.authorId == member.uid }
                    }
                    val memberStoryGroup = remember(storyGroups, member.uid) {
                        storyGroups.firstOrNull { it.authorId == member.uid }
                    }
                    MemberProfileScreen(
                        member = member,
                        currentUid = profile.uid,
                        isSelf = member.uid == profile.uid,
                        memberPosts = memberPosts,
                        memberStoryGroup = memberStoryGroup,
                        likedPostIds = likedPostIds,
                        activityTitles = activityTitleMap,
                        ratingSummary = organizerRatingSummary,
                        organizerReviews = organizerReviews,
                        reviewerProfiles = reviewerProfiles,
                        onBack = {
                            activitiesViewModel.clearMemberProfile()
                            navController.popBackStack()
                        },
                        onSendMessage = {
                            messagingViewModel.startPrivateConversation(member) {
                                navController.navigate(AlonRoutes.CHAT_ROOM)
                            }
                        },
                        onOpenStories = { group -> viewingStoryAuthorId = group.authorId },
                        onOpenActivity = { id ->
                            activitiesViewModel.selectActivity(id)
                            navController.navigate(AlonRoutes.ACTIVITY_DETAIL)
                        },
                        onTogglePostLike = feedViewModel::togglePostLike,
                        onOpenPostComments = feedViewModel::openComments,
                        onDeletePost = feedViewModel::deletePost,
                        onReportPost = { postId, reason, details ->
                            feedViewModel.reportContent("post", postId, reason, details)
                        },
                        onReportReview = reviewModerationViewModel::reportReview,
                        onOpenReviewerProfile = { uid ->
                            activitiesViewModel.loadMemberProfile(uid)
                        },
                        onBlockUser = { uid ->
                            activitiesViewModel.blockUser(uid)
                            navController.popBackStack()
                        },
                        onReportUser = { uid, reason, details ->
                            activitiesViewModel.submitReport("user", uid, reason, details)
                        }
                    )
                }
            }
            composable(AlonRoutes.MODERATION) {
                ModerationCenterScreen(
                    blockedUsers = blockedUsers,
                    myReports = myReports,
                    isAdmin = isAdmin,
                    adminReports = adminReports,
                    feedback = reviewFeedback,
                    onBack = { navController.popBackStack() },
                    onUnblockUser = reviewModerationViewModel::unblockUser,
                    onUpdateReportStatus = reviewModerationViewModel::updateReportStatus,
                    onModerateTarget = reviewModerationViewModel::moderateReportedTarget
                )
            }
        }
    }

    if (showCreateStory) {
        CreateStoryDialog(
            defaultCommune = profile.commune,
            activities = activities,
            feedback = feedFeedback,
            onDismiss = {
                feedViewModel.clearFeedback()
                showCreateStory = false
            },
            onPublish = { uri, externalUrl, caption, emojis, commune, activityId ->
                feedViewModel.publishStory(
                    photoUri = uri,
                    externalImageUrl = externalUrl,
                    caption = caption,
                    emojis = emojis,
                    approximateCommune = commune,
                    activityId = activityId
                ) {
                    showCreateStory = false
                }
            }
        )
    }

    if (showCreatePost) {
        CreatePostDialog(
            defaultCommune = profile.commune,
            activities = activities,
            feedback = feedFeedback,
            onDismiss = {
                feedViewModel.clearFeedback()
                showCreatePost = false
            },
            onPublish = { desc, uris, externalUrl, commune, activityId ->
                feedViewModel.publishPost(
                    description = desc,
                    photoUris = uris,
                    externalPhotoUrl = externalUrl,
                    commune = commune,
                    activityId = activityId
                ) {
                    showCreatePost = false
                }
            }
        )
    }

    activeViewingGroup?.let { group ->
        StoryViewerDialog(
            group = group,
            currentUid = profile.uid,
            reactions = activeStoryReactions,
            viewers = selectedStoryViewers,
            authorProfiles = authorProfiles,
            onDismiss = {
                viewingStoryAuthorId = null
                feedViewModel.closeStoryViewer()
            },
            onStoryDisplayed = feedViewModel::onStoryDisplayed,
            onReact = feedViewModel::reactToStory,
            onDeleteStory = feedViewModel::deleteStory,
            onOpenProfile = { uid ->
                activitiesViewModel.loadMemberProfile(uid)
                navController.navigate(AlonRoutes.MEMBER_PROFILE)
            },
            onReportStory = feedViewModel::reportContent
        )
    }

    selectedPostForComments?.let { post ->
        CommentsDialog(
            post = post,
            comments = selectedPostComments,
            authorProfiles = authorProfiles,
            currentUid = profile.uid,
            onDismiss = { feedViewModel.openComments(null) },
            onSendComment = { text -> feedViewModel.addComment(post, text) },
            onDeleteComment = { commentId -> feedViewModel.deleteComment(post.id, commentId) },
            onOpenAuthor = { uid ->
                activitiesViewModel.loadMemberProfile(uid)
                navController.navigate(AlonRoutes.MEMBER_PROFILE)
            }
        )
    }
}

private enum class HomeFeedFilter(val labelFr: String) {
    ALL("Tout"),
    POSTS("Souvenirs"),
    OUTINGS("Sorties")
}

@Composable
private fun HomeFeedTab(
    profile: UserPublicProfile,
    activities: List<ActivityOuting>,
    favoriteIds: Set<String>,
    storyGroups: List<AuthorStoryGroup>,
    posts: List<PostItem>,
    likedPostIds: Set<String>,
    authorProfiles: Map<String, UserPublicProfile>,
    activityTitleMap: Map<String, String>,
    feedFeedback: FeedUiFeedback,
    pendingUploadsCount: Int,
    status: HomeStatusState,
    onCreateStory: () -> Unit,
    onCreatePost: () -> Unit,
    onOpenStoryGroup: (AuthorStoryGroup) -> Unit,
    onTogglePostLike: (PostItem) -> Unit,
    onOpenComments: (PostItem) -> Unit,
    onDeletePost: (String) -> Unit,
    onReportPost: (String, String, String) -> Unit,
    onOpenMemberProfile: (String) -> Unit,
    onToggleFavorite: (String) -> Unit,
    onOpenActivity: (String) -> Unit
) {
    var feedFilter by remember { mutableStateOf(HomeFeedFilter.ALL) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Spacer(modifier = Modifier.height(4.dp))
            status.isOfflineOrError?.let { msg ->
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
            feedFeedback.info?.let { info ->
                Spacer(modifier = Modifier.height(6.dp))
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = info,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
            if (pendingUploadsCount > 0) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    shape = MaterialTheme.shapes.medium,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "$pendingUploadsCount élément(s) en attente d'envoi dès le retour du réseau.",
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        item {
            Text(
                text = "Stories 24h",
                style = MaterialTheme.typography.titleMedium
            )
            Spacer(modifier = Modifier.height(6.dp))
            StoriesCarouselRow(
                currentProfile = profile,
                storyGroups = storyGroups,
                onCreateStory = onCreateStory,
                onOpenAuthorGroup = onOpenStoryGroup
            )
        }

        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = "Bienvenue ${profile.displayName}",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Partagez vos souvenirs de La Réunion ou rejoignez une sortie près de chez vous.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onCreatePost,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Publier un souvenir")
                        }
                        OutlinedButton(
                            onClick = onCreateStory,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Story 24h")
                        }
                    }
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HomeFeedFilter.entries.forEach { option ->
                    FilterChip(
                        selected = feedFilter == option,
                        onClick = { feedFilter = option },
                        label = { Text(option.labelFr) }
                    )
                }
            }
        }

        if (feedFilter != HomeFeedFilter.OUTINGS) {
            item {
                Text(
                    text = "Fil des souvenirs (${posts.size})",
                    style = MaterialTheme.typography.titleMedium
                )
            }
            if (posts.isEmpty()) {
                item {
                    Text(
                        text = "Aucun souvenir publié pour le moment. Soyez le premier à partager un moment !",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(posts, key = { "post_${it.id}" }) { post ->
                    PostCard(
                        post = post,
                        authorProfile = authorProfiles[post.authorId],
                        linkedActivityTitle = activityTitleMap[post.activityId],
                        currentUid = profile.uid,
                        isLiked = likedPostIds.contains(post.id),
                        onAuthorClick = onOpenMemberProfile,
                        onActivityClick = onOpenActivity,
                        onToggleLike = { onTogglePostLike(post) },
                        onOpenComments = { onOpenComments(post) },
                        onDeletePost = { onDeletePost(post.id) },
                        onReportPost = { reason, details -> onReportPost(post.id, reason, details) }
                    )
                }
            }
        }

        if (feedFilter != HomeFeedFilter.POSTS) {
            item {
                Text(
                    text = "Prochaines sorties (${activities.size})",
                    style = MaterialTheme.typography.titleMedium
                )
            }
            if (activities.isEmpty()) {
                item {
                    Text(
                        text = "Aucune sortie publiée pour le moment. Appuyez sur l'onglet Créer pour lancer la première sortie !",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                }
            } else {
                items(activities, key = { "act_${it.id}" }) { outing ->
                    ActivitySummaryCard(
                        outing = outing,
                        isFavorite = favoriteIds.contains(outing.id),
                        userLocation = null,
                        onToggleFavorite = { onToggleFavorite(outing.id) },
                        onClick = { onOpenActivity(outing.id) }
                    )
                }
            }
        }
        item { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ProfileTab(
    profile: UserPublicProfile,
    myPosts: List<PostItem>,
    myStoryGroup: AuthorStoryGroup?,
    myRatingSummary: OrganizerRatingSummary,
    likedPostIds: Set<String>,
    activityTitleMap: Map<String, String>,
    preferences: UserPreferencesModel,
    cacheBytes: Long,
    status: HomeStatusState,
    onThemeChange: (ThemeMode) -> Unit,
    onUpdateProfile: (String, String, String, List<String>, List<String>, String, ProfileVisibility) -> Unit,
    onCreateStory: () -> Unit,
    onCreatePost: () -> Unit,
    onOpenMyStories: (AuthorStoryGroup) -> Unit,
    onOpenActivity: (String) -> Unit,
    onTogglePostLike: (PostItem) -> Unit,
    onOpenComments: (PostItem) -> Unit,
    onDeletePost: (String) -> Unit,
    onOpenModeration: () -> Unit,
    onClearCache: () -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccount: () -> Unit
) {
    var displayName by remember(profile.displayName) { mutableStateOf(profile.displayName) }
    var commune by remember(profile.commune) { mutableStateOf(profile.commune) }
    var communeExpanded by remember { mutableStateOf(false) }
    var bio by remember(profile.bio) { mutableStateOf(profile.bio) }
    var photoUrl by remember(profile.photoUrl) { mutableStateOf(profile.photoUrl) }
    var visibility by remember(profile.profileVisibility) { mutableStateOf(profile.profileVisibility) }
    val interests = remember(profile.interests) {
        mutableStateListOf<String>().apply { addAll(profile.interests) }
    }
    val favoriteActivities = remember(profile.favoriteActivities) {
        mutableStateListOf<String>().apply { addAll(profile.favoriteActivities) }
    }
    var confirmDelete by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "@${profile.username}",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.primary
        )
        val effectiveAvg = if (myRatingSummary.reviewCount > 0) myRatingSummary.averageOverall else profile.averageRating
        val effectiveCount = if (myRatingSummary.reviewCount > 0) myRatingSummary.reviewCount else profile.reviewCount
        Text(
            text = "${profile.organizedCount} sortie(s) organisée(s) • ${profile.participationsCount} participation(s) • Note ${"%.1f".format(effectiveAvg)}/5 ($effectiveCount avis)",
            style = MaterialTheme.typography.bodyMedium
        )
        OrganizerRatingBreakdownCard(
            summary = myRatingSummary,
            title = "Ma réputation organisateur"
        )

        OutlinedTextField(
            value = displayName,
            onValueChange = { displayName = it },
            label = { Text("Nom d'affichage") },
            modifier = Modifier.fillMaxWidth()
        )
        ExposedDropdownMenuBox(
            expanded = communeExpanded,
            onExpandedChange = { communeExpanded = !communeExpanded }
        ) {
            OutlinedTextField(
                value = commune,
                onValueChange = {},
                readOnly = true,
                label = { Text("Commune (La Réunion)") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = communeExpanded) },
                modifier = Modifier
                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    .fillMaxWidth()
            )
            ExposedDropdownMenu(
                expanded = communeExpanded,
                onDismissRequest = { communeExpanded = false }
            ) {
                ReunionCommune.entries.forEach { item ->
                    DropdownMenuItem(
                        text = { Text("${item.displayName} (${item.sector})") },
                        onClick = {
                            commune = item.displayName
                            communeExpanded = false
                        }
                    )
                }
            }
        }
        OutlinedTextField(
            value = photoUrl,
            onValueChange = { photoUrl = it.take(500) },
            label = { Text("URL photo de profil (optionnel)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        OutlinedTextField(
            value = bio,
            onValueChange = { bio = it.take(300) },
            label = { Text("Biographie") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
        )

        Text("Centres d'intérêt", style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ActivityCategory.entries.forEach { cat ->
                val selected = interests.contains(cat.labelFr)
                FilterChip(
                    selected = selected,
                    onClick = {
                        if (selected) interests.remove(cat.labelFr)
                        else if (interests.size < 15) interests.add(cat.labelFr)
                    },
                    label = { Text(cat.labelFr) }
                )
            }
        }

        Text("Activités préférées", style = MaterialTheme.typography.titleMedium)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ActivityCategory.entries.take(8).forEach { cat ->
                val selected = favoriteActivities.contains(cat.labelFr)
                FilterChip(
                    selected = selected,
                    onClick = {
                        if (selected) favoriteActivities.remove(cat.labelFr)
                        else if (favoriteActivities.size < 12) favoriteActivities.add(cat.labelFr)
                    },
                    label = { Text(cat.labelFr) }
                )
            }
        }

        Text("Visibilité du profil", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ProfileVisibility.entries
                .filter { !profile.isMinorProtected || it != ProfileVisibility.PUBLIC }
                .forEach { option ->
                    FilterChip(
                        selected = visibility == option,
                        onClick = { visibility = option },
                        label = { Text(option.labelFr) }
                    )
                }
        }

        Button(
            onClick = {
                onUpdateProfile(
                    displayName,
                    commune,
                    bio,
                    interests.toList(),
                    favoriteActivities.toList(),
                    photoUrl,
                    visibility
                )
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Enregistrer les modifications")
        }

        Text("Apparence", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ThemeMode.entries.forEach { mode ->
                FilterChip(
                    selected = preferences.themeMode == mode,
                    onClick = { onThemeChange(mode) },
                    label = { Text(mode.labelFr) }
                )
            }
        }

        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text("Stockage local privé", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "Utilisé : ${cacheBytes / (1024 * 1024)} Mo / ${preferences.offlineCacheMaxMb} Mo max",
                    style = MaterialTheme.typography.bodyMedium
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(onClick = onClearCache) {
                    Text("Vider le cache local")
                }
            }
        }

        status.statusMessage?.let {
            Text(text = it, color = MaterialTheme.colorScheme.secondary)
        }
        status.isOfflineOrError?.let {
            Text(text = it, color = MaterialTheme.colorScheme.error)
        }

        Text(
            text = "Mes stories et souvenirs (${myPosts.size})",
            style = MaterialTheme.typography.titleMedium
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(
                onClick = onCreatePost,
                modifier = Modifier.weight(1f)
            ) {
                Text("Nouveau souvenir")
            }
            if (myStoryGroup != null && myStoryGroup.stories.isNotEmpty()) {
                OutlinedButton(
                    onClick = { onOpenMyStories(myStoryGroup) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Mes stories (${myStoryGroup.stories.size})")
                }
            } else {
                OutlinedButton(
                    onClick = onCreateStory,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Publier story 24h")
                }
            }
        }

        if (myPosts.isEmpty()) {
            Text(
                text = "Vous n'avez pas encore publié de souvenir.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            myPosts.forEach { post ->
                PostCard(
                    post = post,
                    authorProfile = profile,
                    linkedActivityTitle = activityTitleMap[post.activityId],
                    currentUid = profile.uid,
                    isLiked = likedPostIds.contains(post.id),
                    onAuthorClick = {},
                    onActivityClick = onOpenActivity,
                    onToggleLike = { onTogglePostLike(post) },
                    onOpenComments = { onOpenComments(post) },
                    onDeletePost = { onDeletePost(post.id) },
                    onReportPost = { _, _ -> }
                )
            }
        }

        OutlinedButton(
            onClick = onOpenModeration,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Sécurité, blocages et modération")
        }

        OutlinedButton(
            onClick = onSignOut,
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Se déconnecter")
        }

        TextButton(
            onClick = { confirmDelete = true },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("Supprimer mon compte", color = MaterialTheme.colorScheme.error)
        }
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text("Supprimer votre compte ?") },
            text = { Text("Cette action est définitive. Votre accès Firebase Authentication sera supprimé.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmDelete = false
                        onDeleteAccount()
                    }
                ) {
                    Text("Supprimer", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmDelete = false }) {
                    Text("Annuler")
                }
            }
        )
    }
}
