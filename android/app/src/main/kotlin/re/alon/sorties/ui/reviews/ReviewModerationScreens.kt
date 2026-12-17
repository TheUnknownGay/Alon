package re.alon.sorties.ui.reviews

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import re.alon.sorties.domain.model.ActivityOuting
import re.alon.sorties.domain.model.BlockedUserEntry
import re.alon.sorties.domain.model.OrganizerRatingSummary
import re.alon.sorties.domain.model.ReportItem
import re.alon.sorties.domain.model.ReportStatus
import re.alon.sorties.domain.model.ReviewItem
import re.alon.sorties.domain.model.UserPublicProfile
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun OrganizerRatingBreakdownCard(
    summary: OrganizerRatingSummary,
    title: String = "Évaluations vérifiées"
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Text(
                    text = if (summary.reviewCount == 0) {
                        "Aucun avis"
                    } else {
                        "${"%.1f".format(summary.averageOverall)}/5 (${summary.reviewCount})"
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }

            if (summary.reviewCount > 0) {
                CriterionBarRow("Organisation", summary.averageOrganization)
                CriterionBarRow("Communication", summary.averageCommunication)
                CriterionBarRow("Ponctualité", summary.averagePunctuality)
                CriterionBarRow("Fidélité au programme", summary.averageAccuracy)
                CriterionBarRow("Accueil & ambiance", summary.averageWelcome)
            } else {
                Text(
                    text = "Les notes apparaissent dès que les participants ont évalué une sortie terminée.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun CriterionBarRow(label: String, average: Double) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            modifier = Modifier.weight(1.2f)
        )
        LinearProgressIndicator(
            progress = { (average / 5.0).toFloat().coerceIn(0f, 1f) },
            modifier = Modifier
                .weight(1f)
                .height(6.dp)
        )
        Text(
            text = "%.1f".format(average),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.width(28.dp)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReviewCard(
    review: ReviewItem,
    reviewerProfile: UserPublicProfile?,
    currentUid: String,
    onOpenReviewerProfile: (String) -> Unit,
    onReportReview: (String, String, String) -> Unit
) {
    val dateFmt = remember { SimpleDateFormat("dd MMM yyyy", Locale.FRENCH) }
    var showReportDialog by remember { mutableStateOf(false) }

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .weight(1f)
                        .clickable { onOpenReviewerProfile(review.reviewerId) }
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Verified,
                        contentDescription = "Participant vérifié",
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Column {
                        Text(
                            text = reviewerProfile?.displayName ?: "Participant vérifié",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold
                        )
                        if (review.createdAtEpochMs > 0L) {
                            Text(
                                text = dateFmt.format(Date(review.createdAtEpochMs)),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = MaterialTheme.shapes.small
                    ) {
                        Text(
                            text = "★ ${review.overallRating}/5",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    if (review.reviewerId != currentUid) {
                        IconButton(onClick = { showReportDialog = true }) {
                            Icon(
                                imageVector = Icons.Rounded.Flag,
                                contentDescription = "Signaler cet avis",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            if (review.comment.isNotBlank()) {
                Text(
                    text = review.comment,
                    style = MaterialTheme.typography.bodyMedium
                )
            }

            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                AssistChip(onClick = {}, label = { Text("Orga ${review.organizationRating}/5") })
                AssistChip(onClick = {}, label = { Text("Comm ${review.communicationRating}/5") })
                AssistChip(onClick = {}, label = { Text("Ponctualité ${review.punctualityRating}/5") })
                AssistChip(onClick = {}, label = { Text("Conformité ${review.accuracyRating}/5") })
                AssistChip(onClick = {}, label = { Text("Accueil ${review.welcomeRating}/5") })
            }
        }
    }

    if (showReportDialog) {
        var reason by remember { mutableStateOf("Avis abusif ou hors sujet") }
        var details by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            title = { Text("Signaler cet avis") },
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
                    onClick = {
                        showReportDialog = false
                        onReportReview(review.id, reason.trim(), details.trim())
                    }
                ) {
                    Text("Signaler", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showReportDialog = false }) { Text("Annuler") }
            }
        )
    }
}

@Composable
fun WriteReviewDialog(
    activity: ActivityOuting,
    feedback: ReviewUiFeedback,
    onDismiss: () -> Unit,
    onSubmit: (Int, Int, Int, Int, Int, Int, String) -> Unit
) {
    var overall by remember { mutableIntStateOf(5) }
    var organization by remember { mutableIntStateOf(5) }
    var communication by remember { mutableIntStateOf(5) }
    var punctuality by remember { mutableIntStateOf(5) }
    var accuracy by remember { mutableIntStateOf(5) }
    var welcome by remember { mutableIntStateOf(5) }
    var comment by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Évaluer « ${activity.title} »") },
        text = {
            Column(
                modifier = Modifier
                    .heightIn(max = 460.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Avis vérifié : réservé aux participants ayant pris part à cette sortie.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                StarRatingSelector("Note globale", overall) { overall = it }
                HorizontalDivider()
                StarRatingSelector("Organisation", organization) { organization = it }
                StarRatingSelector("Communication", communication) { communication = it }
                StarRatingSelector("Ponctualité", punctuality) { punctuality = it }
                StarRatingSelector("Conformité à l'annonce", accuracy) { accuracy = it }
                StarRatingSelector("Accueil & ambiance", welcome) { welcome = it }

                OutlinedTextField(
                    value = comment,
                    onValueChange = { comment = it.take(1000) },
                    label = { Text("Votre retour d'expérience (optionnel)") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )

                feedback.error?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !feedback.isBusy,
                onClick = {
                    onSubmit(
                        overall,
                        organization,
                        communication,
                        punctuality,
                        accuracy,
                        welcome,
                        comment
                    )
                }
            ) {
                if (feedback.isBusy) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                } else {
                    Text("Publier l'avis")
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Annuler") }
        }
    )
}

@Composable
private fun StarRatingSelector(
    label: String,
    value: Int,
    onChange: (Int) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        Row {
            (1..5).forEach { star ->
                IconButton(
                    onClick = { onChange(star) },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = if (star <= value) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                        contentDescription = "$star étoile(s)",
                        tint = if (star <= value) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ModerationCenterScreen(
    blockedUsers: List<BlockedUserEntry>,
    myReports: List<ReportItem>,
    isAdmin: Boolean,
    adminReports: List<ReportItem>,
    feedback: ReviewUiFeedback,
    onBack: () -> Unit,
    onUnblockUser: (String) -> Unit,
    onUpdateReportStatus: (String, ReportStatus) -> Unit,
    onModerateTarget: (ReportItem) -> Unit
) {
    val dateFmt = remember { SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.FRENCH) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Sécurité et modération") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Retour")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Spacer(modifier = Modifier.height(4.dp))
                feedback.info?.let { info ->
                    Surface(
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(info, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium)
                    }
                }
                feedback.error?.let { err ->
                    Surface(
                        color = MaterialTheme.colorScheme.errorContainer,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(err, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }

            item {
                Text(
                    text = "Utilisateurs bloqués (${blockedUsers.size})",
                    style = MaterialTheme.typography.titleMedium
                )
            }
            if (blockedUsers.isEmpty()) {
                item {
                    Text(
                        text = "Aucun compte bloqué actuellement.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(blockedUsers, key = { it.blockId }) { entry ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = entry.profile?.displayName ?: "Compte bloqué",
                                    style = MaterialTheme.typography.titleSmall
                                )
                                Text(
                                    text = "@${entry.profile?.username ?: entry.blockedUid.take(10)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            OutlinedButton(onClick = { onUnblockUser(entry.blockedUid) }) {
                                Text("Débloquer")
                            }
                        }
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Mes signalements envoyés (${myReports.size})",
                    style = MaterialTheme.typography.titleMedium
                )
            }
            if (myReports.isEmpty()) {
                item {
                    Text(
                        text = "Vous n'avez envoyé aucun signalement.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                items(myReports, key = { "my_${it.id}" }) { report ->
                    ReportSummaryCard(report = report, dateFmt = dateFmt)
                }
            }

            if (isAdmin) {
                item {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "File de modération administrateur (${adminReports.size})",
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }
                items(adminReports, key = { "adm_${it.id}" }) { report ->
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "[${report.targetType.uppercase()}] ${report.reason}",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                text = "Statut : ${report.status.labelFr} • Cible : ${report.targetId.take(18)}",
                                style = MaterialTheme.typography.labelMedium
                            )
                            if (report.details.isNotBlank()) {
                                Text(report.details, style = MaterialTheme.typography.bodySmall)
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { onUpdateReportStatus(report.id, ReportStatus.UNDER_REVIEW) }
                                ) {
                                    Text("Examiner")
                                }
                                Button(
                                    onClick = { onModerateTarget(report) }
                                ) {
                                    Text("Sanctionner & clore")
                                }
                                TextButton(
                                    onClick = { onUpdateReportStatus(report.id, ReportStatus.DISMISSED) }
                                ) {
                                    Text("Classer")
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
private fun ReportSummaryCard(
    report: ReportItem,
    dateFmt: SimpleDateFormat
) {
    Card(
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "${report.targetType.replaceFirstChar { it.uppercase() }} • ${report.reason}",
                    style = MaterialTheme.typography.titleSmall,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = MaterialTheme.shapes.small
                ) {
                    Text(
                        text = report.status.labelFr,
                        style = MaterialTheme.typography.labelSmall,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            if (report.details.isNotBlank()) {
                Text(report.details, style = MaterialTheme.typography.bodySmall)
            }
            if (report.createdAtEpochMs > 0L) {
                Text(
                    text = "Envoyé le ${dateFmt.format(Date(report.createdAtEpochMs))}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
