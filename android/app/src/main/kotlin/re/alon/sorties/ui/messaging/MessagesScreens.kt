package re.alon.sorties.ui.messaging

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Reply
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.AddComment
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhotoLibrary
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil3.compose.AsyncImage
import re.alon.sorties.data.media.VoicePlaybackState
import re.alon.sorties.domain.model.ChatMessage
import re.alon.sorties.domain.model.ConversationMemberInfo
import re.alon.sorties.domain.model.ConversationSummary
import re.alon.sorties.domain.model.ConversationType
import re.alon.sorties.domain.model.MessageStatus
import re.alon.sorties.domain.model.MessageType
import re.alon.sorties.domain.model.SyncState
import re.alon.sorties.domain.model.UserPublicProfile
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ConversationsListScreen(
    conversations: List<ConversationSummary>,
    discoverableMembers: List<UserPublicProfile>,
    pendingUploadsCount: Int,
    onOpenConversation: (String) -> Unit,
    onLoadMembersForNewDm: () -> Unit,
    onStartPrivateChat: (UserPublicProfile) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var showNewDmDialog by remember { mutableStateOf(false) }
    val timeFormatter = remember { SimpleDateFormat("dd/MM HH:mm", Locale.FRENCH) }

    val filtered = remember(conversations, search) {
        val q = search.trim().lowercase()
        if (q.isEmpty()) conversations
        else conversations.filter {
            it.title.lowercase().contains(q) || it.lastMessagePreview.lowercase().contains(q)
        }
    }

    Scaffold(
        floatingActionButton = {
            FloatingActionButton(
                onClick = {
                    onLoadMembersForNewDm()
                    showNewDmDialog = true
                }
            ) {
                Icon(Icons.Rounded.AddComment, contentDescription = "Nouvelle discussion privée")
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Rechercher une conversation...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            if (pendingUploadsCount > 0) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    shape = MaterialTheme.shapes.small,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "$pendingUploadsCount message(s)/média(s) en attente de synchronisation.",
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(8.dp))

            if (filtered.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Aucune conversation pour le moment", style = MaterialTheme.typography.titleMedium)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Rejoignez une sortie pour accéder à son groupe ou démarrez un message privé avec le bouton +.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxSize()
                ) {
                    items(filtered, key = { it.id }) { conv ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenConversation(conv.id) }
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = if (conv.type == ConversationType.ACTIVITY_GROUP) {
                                        MaterialTheme.colorScheme.primaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.secondaryContainer
                                    },
                                    shape = MaterialTheme.shapes.medium,
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (conv.type == ConversationType.ACTIVITY_GROUP) {
                                                Icons.Rounded.Group
                                            } else {
                                                Icons.Rounded.Person
                                            },
                                            contentDescription = null
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = conv.title,
                                            style = MaterialTheme.typography.titleMedium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (conv.lastMessageAtEpochMs > 0L) {
                                            Text(
                                                text = timeFormatter.format(Date(conv.lastMessageAtEpochMs)),
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = conv.lastMessagePreview.ifBlank { conv.type.labelFr },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (conv.hasUnread) {
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Badge { Text("Nouveau") }
                                        }
                                        if (conv.isMuted) {
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Icon(
                                                Icons.Rounded.NotificationsOff,
                                                contentDescription = "Silencieux",
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    item { Spacer(modifier = Modifier.height(72.dp)) }
                }
            }
        }
    }

    if (showNewDmDialog) {
        AlertDialog(
            onDismissRequest = { showNewDmDialog = false },
            title = { Text("Nouveau message privé") },
            text = {
                if (discoverableMembers.isEmpty()) {
                    Text("Aucun autre membre au profil public disponible pour le moment.")
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.height(280.dp)
                    ) {
                        items(discoverableMembers, key = { it.uid }) { member ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        showNewDmDialog = false
                                        onStartPrivateChat(member)
                                    }
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(member.displayName, style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        text = "@${member.username} • ${member.commune}",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showNewDmDialog = false }) { Text("Fermer") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatRoomScreen(
    conversation: ConversationSummary?,
    members: List<ConversationMemberInfo>,
    memberNames: Map<String, String>,
    messages: List<ChatMessage>,
    currentUid: String,
    feedback: MessagingUiFeedback,
    playbackState: VoicePlaybackState,
    onBack: () -> Unit,
    onMarkRead: () -> Unit,
    onToggleMute: (Boolean) -> Unit,
    onSendText: (String, String) -> Unit,
    onSendPhotoUri: (android.net.Uri, String, String) -> Unit,
    onStartVoice: () -> Unit,
    onStopAndSendVoice: (String) -> Unit,
    onCancelVoice: () -> Unit,
    onTogglePlayVoice: (ChatMessage) -> Unit,
    onDeleteMessage: (String) -> Unit,
    onReact: (String, String) -> Unit
) {
    val context = LocalContext.current
    var draftText by remember { mutableStateOf("") }
    var replyTarget by remember { mutableStateOf<ChatMessage?>(null) }
    val listState = rememberLazyListState()
    val myMember = members.firstOrNull { it.userId == currentUid }
    val isMuted = myMember?.muted ?: false

    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onSendPhotoUri(uri, draftText, replyTarget?.id ?: "")
            draftText = ""
            replyTarget = null
        }
    }

    val audioPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) onStartVoice()
    }

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
            onMarkRead()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = conversation?.title ?: "Discussion",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (conversation?.type == ConversationType.ACTIVITY_GROUP) {
                                "${members.size.coerceAtLeast(1)} participant(s) • Groupe sortie"
                            } else {
                                "Discussion privée"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Retour")
                    }
                },
                actions = {
                    IconButton(onClick = { onToggleMute(isMuted) }) {
                        Icon(
                            imageVector = if (isMuted) Icons.Rounded.NotificationsOff else Icons.Rounded.NotificationsActive,
                            contentDescription = if (isMuted) "Réactiver" else "Mettre en sourdine"
                        )
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            feedback.error?.let { err ->
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = err,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }
            feedback.info?.let { info ->
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = info,
                        style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item { Spacer(modifier = Modifier.height(8.dp)) }
                items(messages, key = { it.id }) { msg ->
                    val isMine = msg.senderId == currentUid
                    val repliedMsg = msg.replyToMessageId.takeIf { it.isNotBlank() }?.let { refId ->
                        messages.firstOrNull { it.id == refId }
                    }
                    MessageBubble(
                        message = msg,
                        isMine = isMine,
                        showSenderName = conversation?.type == ConversationType.ACTIVITY_GROUP && !isMine,
                        senderName = memberNames[msg.senderId] ?: "Membre",
                        repliedPreview = repliedMsg?.text?.ifBlank { "Média" },
                        isPlayingVoice = playbackState.playingMessageId == msg.id && playbackState.isPlaying,
                        onTogglePlayVoice = { onTogglePlayVoice(msg) },
                        onReply = { replyTarget = msg },
                        onDelete = { onDeleteMessage(msg.id) },
                        onReact = { emoji -> onReact(msg.id, emoji) }
                    )
                }
                item { Spacer(modifier = Modifier.height(8.dp)) }
            }

            replyTarget?.let { target ->
                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Réponse à : ${target.text.ifBlank { "Média" }.take(60)}",
                            style = MaterialTheme.typography.labelMedium,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { replyTarget = null }, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Rounded.Close, contentDescription = "Annuler réponse")
                        }
                    }
                }
            }

            if (feedback.isRecordingVoice) {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Enregistrement vocal en cours...", style = MaterialTheme.typography.titleMedium)
                        Row {
                            TextButton(onClick = onCancelVoice) { Text("Annuler") }
                            IconButton(onClick = {
                                onStopAndSendVoice(replyTarget?.id ?: "")
                                replyTarget = null
                            }) {
                                Icon(Icons.Rounded.Stop, contentDescription = "Envoyer le vocal")
                            }
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    ) {
                        Icon(Icons.Rounded.PhotoLibrary, contentDescription = "Envoyer une photo")
                    }
                    IconButton(
                        onClick = {
                            val granted = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.RECORD_AUDIO
                            ) == PackageManager.PERMISSION_GRANTED
                            if (granted) onStartVoice()
                            else audioPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    ) {
                        Icon(Icons.Rounded.Mic, contentDescription = "Enregistrer un vocal")
                    }
                    OutlinedTextField(
                        value = draftText,
                        onValueChange = { draftText = it.take(2000) },
                        placeholder = { Text("Écrire un message...") },
                        maxLines = 4,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        enabled = draftText.trim().isNotEmpty() && !feedback.isSending,
                        onClick = {
                            val txt = draftText
                            val rId = replyTarget?.id ?: ""
                            draftText = ""
                            replyTarget = null
                            onSendText(txt, rId)
                        }
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = "Envoyer")
                    }
                }
            }
        }
    }
}

@Composable
private fun MessageBubble(
    message: ChatMessage,
    isMine: Boolean,
    showSenderName: Boolean,
    senderName: String,
    repliedPreview: String?,
    isPlayingVoice: Boolean,
    onTogglePlayVoice: () -> Unit,
    onReply: () -> Unit,
    onDelete: () -> Unit,
    onReact: (String) -> Unit
) {
    val timeFormatter = remember { SimpleDateFormat("HH:mm", Locale.FRENCH) }
    val alignment = if (isMine) Alignment.End else Alignment.Start
    val containerColor = if (message.status == MessageStatus.DELETED) {
        MaterialTheme.colorScheme.surfaceVariant
    } else if (isMine) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceVariant
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = alignment
    ) {
        if (showSenderName) {
            Text(
                text = senderName,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
            )
        }
        Card(
            colors = CardDefaults.cardColors(containerColor = containerColor),
            modifier = Modifier.widthIn(max = 310.dp)
        ) {
            Column(modifier = Modifier.padding(10.dp)) {
                repliedPreview?.let { quote ->
                    Surface(
                        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                        shape = MaterialTheme.shapes.small,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 6.dp)
                    ) {
                        Text(
                            text = "↩ $quote",
                            style = MaterialTheme.typography.labelMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(6.dp)
                        )
                    }
                }

                if (message.status == MessageStatus.DELETED) {
                    Text(
                        text = "Message supprimé",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    if (message.type == MessageType.IMAGE) {
                        val imageModel: Any? = message.localMediaPath.takeIf { it.isNotBlank() }?.let { File(it) }
                            ?: message.mediaUrl.takeIf { it.isNotBlank() }
                        if (imageModel != null) {
                            AsyncImage(
                                model = imageModel,
                                contentDescription = "Photo partagée",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(180.dp)
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                        }
                    } else if (message.type == MessageType.VOICE) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            IconButton(onClick = onTogglePlayVoice, modifier = Modifier.size(36.dp)) {
                                Icon(
                                    imageVector = if (isPlayingVoice) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                    contentDescription = if (isPlayingVoice) "Arrêter" else "Écouter"
                                )
                            }
                            Text(
                                text = "Vocal • ${message.mediaDurationSec.coerceAtLeast(1)} s",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }

                    if (message.text.isNotBlank()) {
                        Text(text = message.text, style = MaterialTheme.typography.bodyLarge)
                    }

                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (message.createdAtEpochMs > 0L) {
                            Text(
                                text = timeFormatter.format(Date(message.createdAtEpochMs)),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (isMine) {
                            val syncTag = when (message.syncState) {
                                SyncState.PENDING_UPLOAD, SyncState.UPLOADING -> "En attente..."
                                SyncState.FAILED -> "Hors ligne (échec)"
                                SyncState.SYNCED -> message.status.labelFr
                            }
                            Text(
                                text = syncTag,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(onClick = onReply, modifier = Modifier.size(24.dp)) {
                            Icon(Icons.AutoMirrored.Rounded.Reply, contentDescription = "Répondre")
                        }
                        if (isMine) {
                            IconButton(onClick = onDelete, modifier = Modifier.size(24.dp)) {
                                Icon(Icons.Rounded.DeleteOutline, contentDescription = "Supprimer")
                            }
                        }
                        Text(
                            text = "👍",
                            modifier = Modifier
                                .clickable { onReact("👍") }
                                .padding(horizontal = 2.dp)
                        )
                        Text(
                            text = "❤️",
                            modifier = Modifier
                                .clickable { onReact("❤️") }
                                .padding(horizontal = 2.dp)
                        )
                    }
                }
            }
        }
    }
}
