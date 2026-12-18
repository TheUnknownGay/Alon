package re.alon.sorties.ui.feed

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import re.alon.sorties.domain.model.ActivityOuting
import re.alon.sorties.domain.model.CommentItem
import re.alon.sorties.domain.model.PostItem
import re.alon.sorties.domain.model.ReactionItem
import re.alon.sorties.domain.model.ReunionCommune
import re.alon.sorties.domain.model.StoryItem
import re.alon.sorties.domain.model.StoryViewItem
import re.alon.sorties.domain.model.UserPublicProfile
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val STORY_MOOD_EMOJIS = listOf("🌴", "🌋", "🥾", "🏖️", "🌅", "🎶", "🍹", "✨")
private val STORY_QUICK_REACTIONS = listOf("🔥", "😍", "👏", "🌴", "🌋")

@Composable
fun StoriesCarouselRow(
    currentProfile: UserPublicProfile,
    storyGroups: List<AuthorStoryGroup>,
    onCreateStory: () -> Unit,
    onOpenAuthorGroup: (AuthorStoryGroup) -> Unit
) {
    val myGroup = storyGroups.firstOrNull { it.authorId == currentProfile.uid }
    val otherGroups = storyGroups.filter { it.authorId != currentProfile.uid }

    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(vertical = 4.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        item {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(72.dp)
                    .clickable {
                        if (myGroup != null) onOpenAuthorGroup(myGroup) else onCreateStory()
                    }
            ) {
                Box(contentAlignment = Alignment.BottomEnd) {
                    val ringModifier = if (myGroup != null) {
                        Modifier.border(
                            width = 2.5.dp,
                            brush = Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.tertiary
                                )
                            ),
                            shape = CircleShape
                        )
                    } else {
                        Modifier.border(
                            width = 1.5.dp,
                            color = MaterialTheme.colorScheme.outlineVariant,
                            shape = CircleShape
                        )
                    }
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(62.dp)
                            .clip(CircleShape)
                            .then(ringModifier)
                            .padding(4.dp)
                    ) {
                        if (currentProfile.photoUrl.isNotBlank()) {
                            AsyncImage(
                                model = currentProfile.photoUrl,
                                contentDescription = "Ma story",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                            )
                        } else {
                            Surface(
                                color = MaterialTheme.colorScheme.primaryContainer,
                                shape = CircleShape,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = currentProfile.displayName.take(1).uppercase(),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer
                                    )
                                }
                            }
                        }
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.primary,
                        shape = CircleShape,
                        border = BorderStroke(2.dp, MaterialTheme.colorScheme.surface),
                        modifier = Modifier
                            .size(22.dp)
                            .clickable { onCreateStory() }
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "Ajouter une story",
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (myGroup != null) "Ma story (${myGroup.stories.size})" else "Ajouter",
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }

        items(otherGroups, key = { it.authorId }) { group ->
            val authorName = group.authorProfile?.displayName ?: "Membre"
            val previewPhoto = group.stories.lastOrNull()?.mediaUrl
                ?: group.authorProfile?.photoUrl.orEmpty()
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .width(72.dp)
                    .clickable { onOpenAuthorGroup(group) }
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(62.dp)
                        .clip(CircleShape)
                        .border(
                            width = 2.5.dp,
                            brush = Brush.linearGradient(
                                listOf(
                                    MaterialTheme.colorScheme.primary,
                                    MaterialTheme.colorScheme.secondary
                                )
                            ),
                            shape = CircleShape
                        )
                        .padding(4.dp)
                ) {
                    if (previewPhoto.isNotBlank()) {
                        AsyncImage(
                            model = previewPhoto,
                            contentDescription = "Story de $authorName",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                        )
                    } else {
                        Surface(
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            shape = CircleShape,
                            modifier = Modifier.fillMaxSize()
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = authorName.take(1).uppercase(),
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = authorName,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun PostCard(
    post: PostItem,
    authorProfile: UserPublicProfile?,
    linkedActivityTitle: String?,
    currentUid: String,
    isLiked: Boolean,
    onAuthorClick: (String) -> Unit,
    onActivityClick: (String) -> Unit,
    onToggleLike: () -> Unit,
    onOpenComments: () -> Unit,
    onDeletePost: () -> Unit,
    onReportPost: (String, String) -> Unit
) {
    val dateFmt = remember { SimpleDateFormat("dd MMM à HH:mm", Locale.FRENCH) }
    var showReportDialog by remember { mutableStateOf(false) }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onAuthorClick(post.authorId) }
                ) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = CircleShape,
                        modifier = Modifier.size(40.dp)
                    ) {
                        val avatar = authorProfile?.photoUrl.orEmpty()
                        if (avatar.isNotBlank()) {
                            AsyncImage(
                                model = avatar,
                                contentDescription = authorProfile?.displayName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = (authorProfile?.displayName ?: "A").take(1).uppercase(),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = authorProfile?.displayName ?: "Membre Alon",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        val metaParts = buildList {
                            if (post.commune.isNotBlank()) add(post.commune)
                            if (post.createdAtEpochMs > 0L) add(dateFmt.format(Date(post.createdAtEpochMs)))
                        }
                        if (metaParts.isNotEmpty()) {
                            Text(
                                text = metaParts.joinToString(" • "),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                if (post.authorId == currentUid) {
                    IconButton(onClick = onDeletePost) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = "Supprimer le souvenir",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    IconButton(onClick = { showReportDialog = true }) {
                        Icon(
                            imageVector = Icons.Rounded.Flag,
                            contentDescription = "Signaler la publication",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (post.description.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = post.description,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            if (!linkedActivityTitle.isNullOrBlank() && post.activityId.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                AssistChip(
                    onClick = { onActivityClick(post.activityId) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = { Text("Sortie : $linkedActivityTitle") }
                )
            }

            if (post.mediaUrls.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                if (post.mediaUrls.size == 1) {
                    AsyncImage(
                        model = post.mediaUrls.first(),
                        contentDescription = "Photo du souvenir",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                } else {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(post.mediaUrls) { url ->
                            AsyncImage(
                                model = url,
                                contentDescription = "Photo souvenir",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .width(220.dp)
                                    .height(180.dp)
                                    .clip(RoundedCornerShape(12.dp))
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
            Spacer(modifier = Modifier.height(6.dp))

            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onToggleLike) {
                    Icon(
                        imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
                        contentDescription = "J'aime",
                        tint = if (isLiked) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("${post.likesCount}")
                }
                TextButton(onClick = onOpenComments) {
                    Icon(
                        imageVector = Icons.Rounded.ChatBubbleOutline,
                        contentDescription = "Commentaires",
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("${post.commentsCount} commentaire(s)")
                }
            }
        }
    }

    if (showReportDialog) {
        ReportReasonDialog(
            title = "Signaler cette publication",
            onDismiss = { showReportDialog = false },
            onSubmit = { reason, details ->
                showReportDialog = false
                onReportPost(reason, details)
            }
        )
    }
}

@Composable
fun StoryViewerDialog(
    group: AuthorStoryGroup,
    currentUid: String,
    reactions: List<ReactionItem>,
    viewers: List<StoryViewItem>,
    authorProfiles: Map<String, UserPublicProfile>,
    onDismiss: () -> Unit,
    onStoryDisplayed: (StoryItem) -> Unit,
    onReact: (StoryItem, String) -> Unit,
    onDeleteStory: (String) -> Unit,
    onOpenProfile: (String) -> Unit,
    onReportStory: (String, String, String, String) -> Unit
) {
    var index by remember(group.authorId) { mutableIntStateOf(0) }
    val stories = group.stories
    if (stories.isEmpty()) {
        onDismiss()
        return
    }
    val safeIndex = index.coerceIn(0, stories.lastIndex)
    val story = stories[safeIndex]
    var showViewersSheet by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }

    LaunchedEffect(story.id) {
        onStoryDisplayed(story)
    }

    val remainingLabel = remember(story.id, story.expiresAtEpochMs) {
        val remMs = story.remainingMsAt(System.currentTimeMillis())
        val totalMin = (remMs / 60_000L).coerceAtLeast(1L)
        if (totalMin >= 60L) "Expire dans ${totalMin / 60L}h" else "Expire dans ${totalMin} min"
    }
    val myReaction = reactions.firstOrNull { it.userId == currentUid }?.emoji

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = Color(0xFF101418),
            contentColor = Color.White,
            modifier = Modifier.fillMaxSize()
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                AsyncImage(
                    model = story.mediaUrl,
                    contentDescription = story.caption.ifBlank { "Story Alon" },
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize()
                )

                // Top progress bars + header
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Black.copy(alpha = 0.72f), Color.Transparent)
                            )
                        )
                        .padding(horizontal = 14.dp, vertical = 14.dp)
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        stories.forEachIndexed { idx, _ ->
                            LinearProgressIndicator(
                                progress = { if (idx <= safeIndex) 1f else 0f },
                                color = Color.White,
                                trackColor = Color.White.copy(alpha = 0.35f),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(3.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    onDismiss()
                                    onOpenProfile(story.authorId)
                                }
                        ) {
                            Text(
                                text = group.authorProfile?.displayName ?: "Membre Alon",
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = remainingLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                                if (story.approximateCommune.isNotBlank()) {
                                    Text(
                                        text = "• ${story.approximateCommune}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White.copy(alpha = 0.85f)
                                    )
                                }
                            }
                        }

                        if (story.authorId == currentUid) {
                            IconButton(
                                onClick = {
                                    onDeleteStory(story.id)
                                    if (stories.size <= 1) onDismiss()
                                }
                            ) {
                                Icon(
                                    Icons.Rounded.DeleteOutline,
                                    contentDescription = "Supprimer cette story",
                                    tint = Color.White
                                )
                            }
                        } else {
                            IconButton(onClick = { showReportDialog = true }) {
                                Icon(
                                    Icons.Rounded.Flag,
                                    contentDescription = "Signaler cette story",
                                    tint = Color.White
                                )
                            }
                        }

                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Rounded.Close, contentDescription = "Fermer", tint = Color.White)
                        }
                    }
                }

                // Prev / Next controls
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.Center)
                        .padding(horizontal = 8.dp)
                ) {
                    if (safeIndex > 0) {
                        Surface(
                            color = Color.Black.copy(alpha = 0.45f),
                            shape = CircleShape
                        ) {
                            IconButton(onClick = { index = safeIndex - 1 }) {
                                Icon(Icons.Rounded.ChevronLeft, contentDescription = "Précédente", tint = Color.White)
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.size(48.dp))
                    }
                    if (safeIndex < stories.lastIndex) {
                        Surface(
                            color = Color.Black.copy(alpha = 0.45f),
                            shape = CircleShape
                        ) {
                            IconButton(onClick = { index = safeIndex + 1 }) {
                                Icon(Icons.Rounded.ChevronRight, contentDescription = "Suivante", tint = Color.White)
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.size(48.dp))
                    }
                }

                // Bottom caption, mood emojis & reactions
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .align(Alignment.BottomCenter)
                        .background(
                            Brush.verticalGradient(
                                listOf(Color.Transparent, Color.Black.copy(alpha = 0.82f))
                            )
                        )
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (story.emojis.isNotEmpty()) {
                        Text(
                            text = story.emojis.joinToString(" "),
                            style = MaterialTheme.typography.headlineSmall
                        )
                    }
                    if (story.caption.isNotBlank()) {
                        Text(
                            text = story.caption,
                            style = MaterialTheme.typography.bodyLarge,
                            color = Color.White
                        )
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            STORY_QUICK_REACTIONS.forEach { emoji ->
                                val count = reactions.count { it.emoji == emoji }
                                val selected = myReaction == emoji
                                Surface(
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        Color.White.copy(alpha = 0.16f)
                                    },
                                    shape = RoundedCornerShape(18.dp),
                                    modifier = Modifier.clickable { onReact(story, emoji) }
                                ) {
                                    Text(
                                        text = if (count > 0) "$emoji $count" else emoji,
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelLarge,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        if (story.authorId == currentUid) {
                            Surface(
                                color = Color.White.copy(alpha = 0.18f),
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier.clickable { showViewersSheet = true }
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Visibility,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "${story.viewsCount}",
                                        color = Color.White,
                                        style = MaterialTheme.typography.labelLarge
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showViewersSheet) {
        AlertDialog(
            onDismissRequest = { showViewersSheet = false },
            title = { Text("Vues de votre story (${story.viewsCount})") },
            text = {
                if (viewers.isEmpty()) {
                    Text("Aucune vue enregistrée pour le moment.")
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        viewers.take(25).forEach { view ->
                            val profile = authorProfiles[view.viewerId]
                            Text(
                                text = profile?.displayName ?: "@${view.viewerId.take(8)}",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showViewersSheet = false }) { Text("Fermer") }
            }
        )
    }

    if (showReportDialog) {
        ReportReasonDialog(
            title = "Signaler cette story",
            onDismiss = { showReportDialog = false },
            onSubmit = { reason, details ->
                showReportDialog = false
                onReportStory("story", story.id, reason, details)
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CreateStoryDialog(
    defaultCommune: String,
    activities: List<ActivityOuting>,
    feedback: FeedUiFeedback,
    onDismiss: () -> Unit,
    onPublish: (Uri?, String, String, List<String>, String, String) -> Unit
) {
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var externalUrl by remember { mutableStateOf("") }
    var caption by remember { mutableStateOf("") }
    var commune by remember { mutableStateOf(defaultCommune) }
    var communeExpanded by remember { mutableStateOf(false) }
    var selectedActivityId by remember { mutableStateOf("") }
    var activityExpanded by remember { mutableStateOf(false) }
    val selectedEmojis = remember { mutableStateListOf<String>() }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) selectedUri = uri
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nouvelle story (24h)") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        picker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(if (selectedUri != null) "Changer la photo" else "Choisir une photo")
                }

                if (selectedUri != null) {
                    AsyncImage(
                        model = selectedUri,
                        contentDescription = "Aperçu story",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                }

                OutlinedTextField(
                    value = externalUrl,
                    onValueChange = { externalUrl = it.take(500) },
                    label = { Text("Ou lien photo HTTPS (mode gratuit)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = caption,
                    onValueChange = { caption = it.take(300) },
                    label = { Text("Légende") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Humeur / Emojis", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    STORY_MOOD_EMOJIS.forEach { emoji ->
                        val picked = selectedEmojis.contains(emoji)
                        FilterChip(
                            selected = picked,
                            onClick = {
                                if (picked) selectedEmojis.remove(emoji)
                                else if (selectedEmojis.size < 10) selectedEmojis.add(emoji)
                            },
                            label = { Text(emoji) }
                        )
                    }
                }

                ExposedDropdownMenuBox(
                    expanded = communeExpanded,
                    onExpandedChange = { communeExpanded = !communeExpanded }
                ) {
                    OutlinedTextField(
                        value = commune,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Commune approximative") },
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
                                text = { Text(item.displayName) },
                                onClick = {
                                    commune = item.displayName
                                    communeExpanded = false
                                }
                            )
                        }
                    }
                }

                if (activities.isNotEmpty()) {
                    val selectedTitle = activities.firstOrNull { it.id == selectedActivityId }?.title ?: "Aucune"
                    ExposedDropdownMenuBox(
                        expanded = activityExpanded,
                        onExpandedChange = { activityExpanded = !activityExpanded }
                    ) {
                        OutlinedTextField(
                            value = selectedTitle,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Sortie associée (optionnel)") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = activityExpanded) },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = activityExpanded,
                            onDismissRequest = { activityExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Aucune") },
                                onClick = {
                                    selectedActivityId = ""
                                    activityExpanded = false
                                }
                            )
                            activities.take(15).forEach { act ->
                                DropdownMenuItem(
                                    text = { Text("${act.title} (${act.commune})") },
                                    onClick = {
                                        selectedActivityId = act.id
                                        activityExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                feedback.error?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !feedback.isPublishing && (selectedUri != null || externalUrl.trim().startsWith("https://")),
                onClick = {
                    onPublish(
                        selectedUri,
                        externalUrl,
                        caption,
                        selectedEmojis.toList(),
                        commune,
                        selectedActivityId
                    )
                }
            ) {
                if (feedback.isPublishing) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                    Text("Publier (24h)")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annuler") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreatePostDialog(
    defaultCommune: String,
    activities: List<ActivityOuting>,
    feedback: FeedUiFeedback,
    onDismiss: () -> Unit,
    onPublish: (String, List<Uri>, String, String, String) -> Unit
) {
    var description by remember { mutableStateOf("") }
    var externalPhotoUrl by remember { mutableStateOf("") }
    var commune by remember { mutableStateOf(defaultCommune) }
    var communeExpanded by remember { mutableStateOf(false) }
    var selectedActivityId by remember { mutableStateOf("") }
    var activityExpanded by remember { mutableStateOf(false) }
    val selectedUris = remember { mutableStateListOf<Uri>() }

    val picker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 4)
    ) { uris ->
        if (uris.isNotEmpty()) {
            selectedUris.clear()
            selectedUris.addAll(uris.take(4))
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Partager un souvenir") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it.take(2000) },
                    label = { Text("Racontez votre sortie ou votre moment") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedButton(
                    onClick = {
                        picker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.PhotoLibrary, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        if (selectedUris.isEmpty()) "Ajouter jusqu'à 4 photos"
                        else "${selectedUris.size} photo(s) sélectionnée(s)"
                    )
                }

                if (selectedUris.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(selectedUris) { uri ->
                            AsyncImage(
                                model = uri,
                                contentDescription = "Aperçu",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(RoundedCornerShape(8.dp))
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = externalPhotoUrl,
                    onValueChange = { externalPhotoUrl = it.take(500) },
                    label = { Text("Ou lien photo HTTPS (optionnel)") },
                    singleLine = true,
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
                        label = { Text("Commune") },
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
                                text = { Text(item.displayName) },
                                onClick = {
                                    commune = item.displayName
                                    communeExpanded = false
                                }
                            )
                        }
                    }
                }

                if (activities.isNotEmpty()) {
                    val selectedTitle = activities.firstOrNull { it.id == selectedActivityId }?.title ?: "Aucune"
                    ExposedDropdownMenuBox(
                        expanded = activityExpanded,
                        onExpandedChange = { activityExpanded = !activityExpanded }
                    ) {
                        OutlinedTextField(
                            value = selectedTitle,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("Sortie associée (optionnel)") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = activityExpanded) },
                            modifier = Modifier
                                .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                                .fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = activityExpanded,
                            onDismissRequest = { activityExpanded = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Aucune") },
                                onClick = {
                                    selectedActivityId = ""
                                    activityExpanded = false
                                }
                            )
                            activities.take(15).forEach { act ->
                                DropdownMenuItem(
                                    text = { Text("${act.title} (${act.commune})") },
                                    onClick = {
                                        selectedActivityId = act.id
                                        activityExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                feedback.error?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !feedback.isPublishing &&
                    (description.trim().isNotEmpty() || selectedUris.isNotEmpty() || externalPhotoUrl.trim().startsWith("https://")),
                onClick = {
                    onPublish(
                        description,
                        selectedUris.toList(),
                        externalPhotoUrl,
                        commune,
                        selectedActivityId
                    )
                }
            ) {
                if (feedback.isPublishing) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                    Text("Publier")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annuler") }
        }
    )
}

@Composable
fun CommentsDialog(
    post: PostItem,
    comments: List<CommentItem>,
    authorProfiles: Map<String, UserPublicProfile>,
    currentUid: String,
    onDismiss: () -> Unit,
    onSendComment: (String) -> Unit,
    onDeleteComment: (String) -> Unit,
    onOpenAuthor: (String) -> Unit
) {
    var draft by remember { mutableStateOf("") }
    val fmt = remember { SimpleDateFormat("dd/MM HH:mm", Locale.FRENCH) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Commentaires (${comments.size})") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 120.dp, max = 300.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (comments.isEmpty()) {
                        item {
                            Text(
                                text = "Soyez le premier à commenter ce souvenir.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        items(comments, key = { it.id }) { comment ->
                            val author = authorProfiles[comment.authorId]
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    verticalAlignment = Alignment.Top,
                                    modifier = Modifier.padding(10.dp)
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Text(
                                                text = author?.displayName ?: "Membre",
                                                style = MaterialTheme.typography.labelLarge,
                                                fontWeight = FontWeight.SemiBold,
                                                modifier = Modifier.clickable {
                                                    onDismiss()
                                                    onOpenAuthor(comment.authorId)
                                                }
                                            )
                                            if (comment.createdAtEpochMs > 0L) {
                                                Text(
                                                    text = fmt.format(Date(comment.createdAtEpochMs)),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = comment.text,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                    }
                                    if (comment.authorId == currentUid) {
                                        IconButton(
                                            onClick = { onDeleteComment(comment.id) },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = "Supprimer le commentaire",
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = draft,
                        onValueChange = { draft = it.take(800) },
                        placeholder = { Text("Écrire un commentaire…") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        enabled = draft.trim().isNotEmpty(),
                        onClick = {
                            onSendComment(draft)
                            draft = ""
                        }
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Envoyer")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Fermer") }
        }
    )
}

@Composable
private fun ReportReasonDialog(
    title: String,
    onDismiss: () -> Unit,
    onSubmit: (String, String) -> Unit
) {
    var reason by remember { mutableStateOf("Contenu inapproprié") }
    var details by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it.take(120) },
                    label = { Text("Motif") }
                )
                OutlinedTextField(
                    value = details,
                    onValueChange = { details = it.take(500) },
                    label = { Text("Détails (optionnel)") }
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = reason.trim().length >= 3,
                onClick = { onSubmit(reason.trim(), details.trim()) }
            ) {
                Text("Signaler", color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annuler") }
        }
    )
}
