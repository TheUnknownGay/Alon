package re.alon.sorties.ui.profile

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import re.alon.sorties.domain.model.OrganizerRatingSummary
import re.alon.sorties.domain.model.PostItem
import re.alon.sorties.domain.model.ReviewItem
import re.alon.sorties.domain.model.UserPublicProfile
import re.alon.sorties.ui.feed.AuthorStoryGroup
import re.alon.sorties.ui.feed.PostCard
import re.alon.sorties.ui.reviews.OrganizerRatingBreakdownCard
import re.alon.sorties.ui.reviews.ReviewCard

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MemberProfileScreen(
    member: UserPublicProfile,
    currentUid: String,
    isSelf: Boolean,
    memberPosts: List<PostItem> = emptyList(),
    memberStoryGroup: AuthorStoryGroup? = null,
    likedPostIds: Set<String> = emptySet(),
    activityTitles: Map<String, String> = emptyMap(),
    ratingSummary: OrganizerRatingSummary = OrganizerRatingSummary(),
    organizerReviews: List<ReviewItem> = emptyList(),
    reviewerProfiles: Map<String, UserPublicProfile> = emptyMap(),
    onBack: () -> Unit,
    onSendMessage: () -> Unit,
    onOpenStories: (AuthorStoryGroup) -> Unit = {},
    onOpenActivity: (String) -> Unit = {},
    onTogglePostLike: (PostItem) -> Unit = {},
    onOpenPostComments: (PostItem) -> Unit = {},
    onDeletePost: (String) -> Unit = {},
    onReportPost: (String, String, String) -> Unit = { _, _, _ -> },
    onReportReview: (String, String, String) -> Unit = { _, _, _ -> },
    onOpenReviewerProfile: (String) -> Unit = {},
    onBlockUser: (String) -> Unit,
    onReportUser: (String, String, String) -> Unit
) {
    var showReportDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("@${member.username}") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Retour")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(text = member.displayName, style = MaterialTheme.typography.headlineSmall)
            Text(
                text = "Commune : ${member.commune}",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.secondary
            )

            if (memberStoryGroup != null && memberStoryGroup.stories.isNotEmpty()) {
                OutlinedButton(
                    onClick = { onOpenStories(memberStoryGroup) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Voir sa story (${memberStoryGroup.stories.size} active(s))")
                }
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("${member.organizedCount}", style = MaterialTheme.typography.titleLarge)
                        Text("Organisées", style = MaterialTheme.typography.labelMedium)
                    }
                    Column {
                        Text("${member.participationsCount}", style = MaterialTheme.typography.titleLarge)
                        Text("Participations", style = MaterialTheme.typography.labelMedium)
                    }
                    Column {
                        val avg = if (ratingSummary.reviewCount > 0) ratingSummary.averageOverall else member.averageRating
                        val cnt = if (ratingSummary.reviewCount > 0) ratingSummary.reviewCount else member.reviewCount
                        Text("${"%.1f".format(avg)}/5", style = MaterialTheme.typography.titleLarge)
                        Text("$cnt avis", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            OrganizerRatingBreakdownCard(
                summary = ratingSummary,
                title = "Fiabilité organisateur"
            )

            if (member.bio.isNotBlank()) {
                Text("À propos", style = MaterialTheme.typography.titleMedium)
                Text(member.bio, style = MaterialTheme.typography.bodyMedium)
            }

            if (member.interests.isNotEmpty()) {
                Text("Centres d'intérêt", style = MaterialTheme.typography.titleMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    member.interests.forEach { tag ->
                        AssistChip(onClick = {}, label = { Text(tag) })
                    }
                }
            }

            if (member.favoriteActivities.isNotEmpty()) {
                Text("Activités préférées", style = MaterialTheme.typography.titleMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    member.favoriteActivities.forEach { tag ->
                        AssistChip(onClick = {}, label = { Text(tag) })
                    }
                }
            }

            if (!isSelf) {
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = onSendMessage,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Envoyer un message privé")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { onBlockUser(member.uid) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Bloquer")
                    }
                    OutlinedButton(
                        onClick = { showReportDialog = true },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Signaler", color = MaterialTheme.colorScheme.error)
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Publications (${memberPosts.size})",
                style = MaterialTheme.typography.titleMedium
            )
            if (memberPosts.isEmpty()) {
                Text(
                    text = "Aucune publication pour le moment.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                memberPosts.forEach { post ->
                    PostCard(
                        post = post,
                        authorProfile = member,
                        linkedActivityTitle = activityTitles[post.activityId],
                        currentUid = currentUid,
                        isLiked = likedPostIds.contains(post.id),
                        onAuthorClick = {},
                        onActivityClick = onOpenActivity,
                        onToggleLike = { onTogglePostLike(post) },
                        onOpenComments = { onOpenPostComments(post) },
                        onDeletePost = { onDeletePost(post.id) },
                        onReportPost = { reason, details -> onReportPost(post.id, reason, details) }
                    )
                }
            }

            if (organizerReviews.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Avis reçus (${organizerReviews.size})",
                    style = MaterialTheme.typography.titleMedium
                )
                organizerReviews.take(10).forEach { review ->
                    ReviewCard(
                        review = review,
                        reviewerProfile = reviewerProfiles[review.reviewerId],
                        currentUid = currentUid,
                        onOpenReviewerProfile = onOpenReviewerProfile,
                        onReportReview = onReportReview
                    )
                }
            }
        }
    }

    if (showReportDialog) {
        var reason by remember { mutableStateOf("Comportement inapproprié") }
        var details by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            title = { Text("Signaler ce profil") },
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
                        label = { Text("Détails") }
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showReportDialog = false
                        onReportUser(member.uid, reason, details)
                    }
                ) { Text("Envoyer") }
            },
            dismissButton = {
                TextButton(onClick = { showReportDialog = false }) { Text("Annuler") }
            }
        )
    }
}
