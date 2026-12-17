package re.alon.sorties.ui.activities

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import re.alon.sorties.data.repository.ReviewRepository
import re.alon.sorties.domain.model.ActivityOuting
import re.alon.sorties.domain.model.ActivityParticipant
import re.alon.sorties.domain.model.ActivityStatus
import re.alon.sorties.domain.model.ParticipationStatus
import re.alon.sorties.domain.model.ReviewItem
import re.alon.sorties.domain.model.UserPublicProfile
import re.alon.sorties.ui.reviews.ReviewCard
import re.alon.sorties.ui.reviews.ReviewUiFeedback
import re.alon.sorties.ui.reviews.WriteReviewDialog
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ActivityDetailScreen(
    activity: ActivityOuting,
    currentUid: String,
    isFavorite: Boolean,
    participants: List<ActivityParticipant>,
    reviews: List<ReviewItem> = emptyList(),
    reviewerProfiles: Map<String, UserPublicProfile> = emptyMap(),
    feedback: ActivitiesUiFeedback,
    reviewFeedback: ReviewUiFeedback = ReviewUiFeedback(),
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onRequestJoin: (String) -> Unit,
    onAcceptParticipant: (ActivityParticipant) -> Unit,
    onRejectParticipant: (ActivityParticipant) -> Unit,
    onCancelParticipation: (ActivityParticipant) -> Unit,
    onEditActivity: () -> Unit,
    onCompleteActivity: () -> Unit = {},
    onCancelActivity: () -> Unit,
    onSubmitReview: (Int, Int, Int, Int, Int, Int, String, () -> Unit) -> Unit = { _, _, _, _, _, _, _, _ -> },
    onReportReview: (String, String, String) -> Unit = { _, _, _ -> },
    onOpenMemberProfile: (String) -> Unit,
    onOpenGroupChat: () -> Unit,
    onReportActivity: (String, String) -> Unit
) {
    val context = LocalContext.current
    val dateFormat = remember { SimpleDateFormat("EEEE d MMMM yyyy • HH:mm", Locale.FRENCH) }
    val isOrganizer = activity.organizerId == currentUid
    val myParticipation = participants.firstOrNull { it.userId == currentUid }
    val pendingRequests = participants.filter { it.status == ParticipationStatus.PENDING }
    val acceptedMembers = participants.filter { it.status == ParticipationStatus.ACCEPTED }
    val canReview = remember(activity, myParticipation, currentUid, reviews) {
        ReviewRepository.canUserReview(activity, myParticipation, currentUid, reviews)
    }

    var joinNote by remember { mutableStateOf("") }
    var showReportDialog by remember { mutableStateOf(false) }
    var showCancelConfirm by remember { mutableStateOf(false) }
    var showCompleteConfirm by remember { mutableStateOf(false) }
    var showWriteReview by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Détail de la sortie") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Retour")
                    }
                },
                actions = {
                    IconButton(onClick = onToggleFavorite) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                            contentDescription = "Favori"
                        )
                    }
                    IconButton(
                        onClick = {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    "Découvre la sortie \"${activity.title}\" à ${activity.commune} (${activity.meetingPlace}) sur Alon !"
                                )
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Partager cette sortie"))
                        }
                    ) {
                        Icon(Icons.Rounded.Share, contentDescription = "Partager")
                    }
                    if (!isOrganizer) {
                        IconButton(onClick = { showReportDialog = true }) {
                            Icon(Icons.Rounded.Flag, contentDescription = "Signaler")
                        }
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
            if (activity.coverImageUrl.isNotBlank()) {
                AsyncImage(
                    model = activity.coverImageUrl,
                    contentDescription = activity.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                )
            }

            Text(
                text = "${activity.category.labelFr} • ${activity.status.labelFr}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.secondary
            )
            Text(text = activity.title, style = MaterialTheme.typography.headlineSmall)
            Text(
                text = "Début : ${dateFormat.format(Date(activity.startTimeEpochMs))}\nFin : ${dateFormat.format(Date(activity.endTimeEpochMs))}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary
            )

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text("Rendez-vous : ${activity.commune}", style = MaterialTheme.typography.titleMedium)
                    Text(activity.meetingPlace, style = MaterialTheme.typography.bodyMedium)
                    Text(
                        text = "Repère carte : ${"%.4f".format(activity.latitude)}, ${"%.4f".format(activity.longitude)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Places : ${activity.acceptedCount}/${activity.maxParticipants} (${activity.remainingSpots} restante(s)) • Budget : ${if (activity.estimatedBudgetEur <= 0) "Gratuit" else "${activity.estimatedBudgetEur.toInt()} €"}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }

            Text("Description", style = MaterialTheme.typography.titleMedium)
            Text(activity.description, style = MaterialTheme.typography.bodyLarge)

            if (activity.conditions.isNotBlank()) {
                Text("Conditions de participation", style = MaterialTheme.typography.titleMedium)
                Text(activity.conditions, style = MaterialTheme.typography.bodyMedium)
            }

            if (activity.additionalInfo.isNotBlank()) {
                Text("Informations complémentaires", style = MaterialTheme.typography.titleMedium)
                Text(activity.additionalInfo, style = MaterialTheme.typography.bodyMedium)
            }

            OutlinedButton(
                onClick = { onOpenMemberProfile(activity.organizerId) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Voir le profil de l'organisateur")
            }

            feedback.message?.let {
                Text(text = it, color = MaterialTheme.colorScheme.secondary)
            }
            feedback.error?.let {
                Text(text = it, color = MaterialTheme.colorScheme.error)
            }

            if (isOrganizer) {
                if (activity.status != ActivityStatus.CANCELLED && activity.status != ActivityStatus.COMPLETED) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = onEditActivity,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Modifier")
                        }
                        OutlinedButton(
                            onClick = { showCancelConfirm = true },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Annuler la sortie", color = MaterialTheme.colorScheme.error)
                        }
                    }
                    OutlinedButton(
                        onClick = { showCompleteConfirm = true },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Marquer la sortie comme terminée (ouvrir les avis)")
                    }
                }
                Button(
                    onClick = onOpenGroupChat,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Ouvrir la discussion de groupe")
                }

                if (pendingRequests.isNotEmpty()) {
                    Text("Demandes en attente (${pendingRequests.size})", style = MaterialTheme.typography.titleMedium)
                    pendingRequests.forEach { req ->
                        Card(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                TextButton(onClick = { onOpenMemberProfile(req.userId) }) {
                                    Text("Voir le profil du demandeur (${req.userId.take(8)}…)")
                                }
                                if (req.requestNote.isNotBlank()) {
                                    Text(req.requestNote, style = MaterialTheme.typography.bodyMedium)
                                }
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = { onAcceptParticipant(req) }) {
                                        Text("Accepter")
                                    }
                                    OutlinedButton(onClick = { onRejectParticipant(req) }) {
                                        Text("Refuser")
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                when (myParticipation?.status) {
                    null, ParticipationStatus.CANCELLED -> {
                        if (activity.status == ActivityStatus.PUBLISHED && activity.remainingSpots > 0) {
                            OutlinedTextField(
                                value = joinNote,
                                onValueChange = { joinNote = it.take(300) },
                                label = { Text("Mot pour l'organisateur (optionnel)") },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = { onRequestJoin(joinNote) },
                                enabled = !feedback.isBusy,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Demander à participer")
                            }
                        }
                    }
                    ParticipationStatus.REJECTED -> {
                        Text(
                            text = "Votre demande précédente pour cette sortie n'a pas été retenue par l'organisateur.",
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                    ParticipationStatus.PENDING -> {
                        Text(
                            text = "Votre demande est en attente de validation par l'organisateur.",
                            color = MaterialTheme.colorScheme.secondary
                        )
                        OutlinedButton(
                            onClick = { onCancelParticipation(myParticipation) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Annuler ma demande")
                        }
                    }
                    ParticipationStatus.ACCEPTED -> {
                        Text(
                            text = "Vous participez à cette sortie (conversation de groupe débloquée).",
                            color = MaterialTheme.colorScheme.secondary
                        )
                        Button(
                            onClick = onOpenGroupChat,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Ouvrir la discussion de groupe")
                        }
                        OutlinedButton(
                            onClick = { onCancelParticipation(myParticipation) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Annuler ma participation")
                        }
                    }
                }
            }

            Text("Participants acceptés (${acceptedMembers.size + 1})", style = MaterialTheme.typography.titleMedium)
            TextButton(onClick = { onOpenMemberProfile(activity.organizerId) }) {
                Text("Organisateur • ${activity.organizerId.take(10)}…")
            }
            acceptedMembers.forEach { member ->
                TextButton(onClick = { onOpenMemberProfile(member.userId) }) {
                    Text("Participant • ${member.userId.take(10)}…")
                }
            }

            if (canReview) {
                Button(
                    onClick = { showWriteReview = true },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Évaluer cette sortie et l'organisateur")
                }
            }

            reviewFeedback.info?.let {
                Text(text = it, color = MaterialTheme.colorScheme.secondary)
            }
            reviewFeedback.error?.let {
                Text(text = it, color = MaterialTheme.colorScheme.error)
            }

            Text(
                text = "Avis des participants (${reviews.size})",
                style = MaterialTheme.typography.titleMedium
            )
            if (reviews.isEmpty()) {
                Text(
                    text = if (activity.status == ActivityStatus.COMPLETED) {
                        "Aucun avis publié pour le moment."
                    } else {
                        "Les participants acceptés pourront noter la sortie une fois celle-ci terminée."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                reviews.forEach { review ->
                    ReviewCard(
                        review = review,
                        reviewerProfile = reviewerProfiles[review.reviewerId],
                        currentUid = currentUid,
                        onOpenReviewerProfile = onOpenMemberProfile,
                        onReportReview = onReportReview
                    )
                }
            }
        }
    }

    if (showCompleteConfirm) {
        AlertDialog(
            onDismissRequest = { showCompleteConfirm = false },
            title = { Text("Clôturer cette sortie ?") },
            text = {
                Text("La sortie passera au statut « Terminée » et les participants acceptés seront invités à laisser une évaluation.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showCompleteConfirm = false
                        onCompleteActivity()
                    }
                ) {
                    Text("Confirmer")
                }
            },
            dismissButton = {
                TextButton(onClick = { showCompleteConfirm = false }) { Text("Annuler") }
            }
        )
    }

    if (showWriteReview) {
        WriteReviewDialog(
            activity = activity,
            feedback = reviewFeedback,
            onDismiss = { showWriteReview = false },
            onSubmit = { overall, orga, comm, punct, acc, welcome, comment ->
                onSubmitReview(overall, orga, comm, punct, acc, welcome, comment) {
                    showWriteReview = false
                }
            }
        )
    }

    if (showCancelConfirm) {
        AlertDialog(
            onDismissRequest = { showCancelConfirm = false },
            title = { Text("Annuler cette sortie ?") },
            text = { Text("Les participants ne pourront plus s'y inscrire.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showCancelConfirm = false
                        onCancelActivity()
                    }
                ) {
                    Text("Confirmer l'annulation", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCancelConfirm = false }) { Text("Retour") }
            }
        )
    }

    if (showReportDialog) {
        var reason by remember { mutableStateOf("Contenu inapproprié") }
        var details by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            title = { Text("Signaler cette sortie") },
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
                    onClick = {
                        showReportDialog = false
                        onReportActivity(reason, details)
                    }
                ) {
                    Text("Envoyer")
                }
            },
            dismissButton = {
                TextButton(onClick = { showReportDialog = false }) { Text("Annuler") }
            }
        )
    }
}
