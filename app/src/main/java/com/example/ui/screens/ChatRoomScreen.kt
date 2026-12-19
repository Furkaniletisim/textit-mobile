package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Mood
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AvatarMood
import com.example.model.AvatarPresets
import com.example.model.ChatMessage
import com.example.model.ChatThread
import com.example.model.MessageType
import com.example.model.UserProfile
import com.example.model.formatRelativeTime
import com.example.ui.components.AvatarArtwork
import com.example.ui.components.AvatarMoodSticker
import com.example.ui.components.StreakBadge
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.CyberBlue
import com.example.ui.theme.CyberBlueContainer
import com.example.ui.theme.DeepObsidian
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.InkTertiary
import com.example.ui.theme.MatteBlack
import com.example.ui.theme.SnapCrimson
import com.example.ui.theme.SnapCrimsonContainer
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.WarningAmber

@Composable
fun ChatRoomScreen(
    thread: ChatThread,
    messages: List<ChatMessage>,
    users: List<UserProfile>,
    currentUser: UserProfile,
    streakCount: Long,
    streakExpiringSoon: Boolean,
    replyingTo: ChatMessage?,
    onBack: () -> Unit,
    onToggleInfo: () -> Unit,
    onViewProfile: (String) -> Unit,
    onSendMessage: (String) -> Unit,
    onSendSticker: (AvatarMood) -> Unit,
    onToggleSave: (ChatMessage) -> Unit,
    onSetReply: (ChatMessage?) -> Unit,
    onToggleReaction: (ChatMessage, String) -> Unit,
    onOpenSnap: (ChatMessage, Boolean) -> Unit,
    onOpenCamera: () -> Unit
) {
    BackHandler(onBack = onBack)

    var draft by remember { mutableStateOf("") }
    var showStickerTray by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val otherUser = remember(thread, users, currentUser.id) {
        if (thread.group) null
        else thread.memberIds.firstOrNull { it != currentUser.id }?.let { oid ->
            users.firstOrNull { it.id == oid }
        }
    }
    val headerTitle = if (thread.group) thread.title else (otherUser?.name ?: thread.title)

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MatteBlack)
            .navigationBarsPadding()
            .imePadding()
    ) {
        // Top Bar
        Surface(
            color = DeepObsidian,
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("chat_back_button")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = InkPrimary)
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .clickable { if (otherUser != null) onViewProfile(otherUser.id) else onToggleInfo() }
                        .padding(horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (thread.group) {
                        Box(
                            modifier = Modifier.size(38.dp).background(CyberBlueContainer, CircleShape),
                            contentAlignment = Alignment.Center
                        ) { Text(thread.groupEmoji, fontSize = 18.sp) }
                    } else if (otherUser != null) {
                        AvatarArtwork(otherUser.avatar, modifier = Modifier.size(38.dp))
                    }
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(headerTitle, style = MaterialTheme.typography.titleMedium, color = InkPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            StreakBadge(streakCount, streakExpiringSoon)
                        }
                        Text(
                            text = if (thread.group) "${thread.memberIds.size} members"
                            else if (otherUser?.online == true) "Active now" else (otherUser?.username.orEmpty()),
                            style = MaterialTheme.typography.labelSmall,
                            color = InkSecondary
                        )
                    }
                }
                IconButton(onClick = onToggleInfo, modifier = Modifier.testTag("chat_info_button")) {
                    Icon(Icons.Filled.Info, contentDescription = "Chat info", tint = InkSecondary)
                }
            }
        }

        // Messages
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f)
        ) {
            if (messages.isEmpty()) {
                item {
                    Box(
                        modifier = Modifier.fillParentMaxWidth().padding(vertical = 48.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Say hi to start the conversation!", style = MaterialTheme.typography.bodyMedium, color = InkTertiary)
                    }
                }
            }
            items(messages, key = { it.id }) { msg ->
                val isMe = msg.senderId == currentUser.id
                val senderUser = users.firstOrNull { it.id == msg.senderId } ?: if (isMe) currentUser else null
                MessageBubbleRow(
                    msg = msg,
                    isMe = isMe,
                    senderUser = senderUser,
                    isGroup = thread.group,
                    currentUserId = currentUser.id,
                    onToggleSave = { onToggleSave(msg) },
                    onReply = { onSetReply(msg) },
                    onReact = { emoji -> onToggleReaction(msg, emoji) },
                    onOpenSnap = { replay -> onOpenSnap(msg, replay) }
                )
            }
        }

        // Reply preview bar
        AnimatedVisibility(visible = replyingTo != null) {
            replyingTo?.let { rep ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(CharcoalSurface)
                        .border(1.dp, SubtleBorder)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Replying to ${rep.senderName}", style = MaterialTheme.typography.labelSmall, color = CyberBlue)
                        Text(rep.text.ifBlank { "Snap" }, style = MaterialTheme.typography.bodySmall, color = InkSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    IconButton(onClick = { onSetReply(null) }) {
                        Icon(Icons.Filled.Close, contentDescription = "Cancel reply", tint = InkSecondary)
                    }
                }
            }
        }

        // Sticker tray
        AnimatedVisibility(visible = showStickerTray) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .background(DeepObsidian)
                    .border(1.dp, SubtleBorder)
            ) {
                items(AvatarMood.entries) { mood ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable {
                            onSendSticker(mood)
                            showStickerTray = false
                        }
                    ) {
                        AvatarMoodSticker(currentUser.avatar, mood, sizeDp = 64.dp)
                        Text(mood.label, style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                    }
                }
            }
        }

        // Input Bar
        Surface(color = DeepObsidian, modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                IconButton(onClick = onOpenCamera, modifier = Modifier.testTag("chat_camera_button")) {
                    Icon(Icons.Filled.CameraAlt, contentDescription = "Send snap", tint = CyberBlue)
                }
                IconButton(onClick = { showStickerTray = !showStickerTray }, modifier = Modifier.testTag("chat_sticker_button")) {
                    Icon(Icons.Filled.Mood, contentDescription = "Avatar stickers", tint = if (showStickerTray) CyberBlue else InkSecondary)
                }
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it.take(1000) },
                    placeholder = { Text("Send a chat...", color = InkTertiary) },
                    singleLine = true,
                    shape = RoundedCornerShape(999.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = CharcoalSurface,
                        unfocusedContainerColor = CharcoalSurface,
                        focusedBorderColor = CyberBlue,
                        unfocusedBorderColor = SubtleBorder,
                        focusedTextColor = InkPrimary,
                        unfocusedTextColor = InkPrimary
                    ),
                    modifier = Modifier.weight(1f).testTag("chat_message_input")
                )
                IconButton(
                    onClick = {
                        if (draft.isNotBlank()) {
                            onSendMessage(draft)
                            draft = ""
                        }
                    },
                    enabled = draft.isNotBlank(),
                    modifier = Modifier.testTag("chat_send_button")
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Send,
                        contentDescription = "Send",
                        tint = if (draft.isNotBlank()) CyberBlue else InkTertiary
                    )
                }
            }
        }
    }
}

@Composable
private fun MessageBubbleRow(
    msg: ChatMessage,
    isMe: Boolean,
    senderUser: UserProfile?,
    isGroup: Boolean,
    currentUserId: String,
    onToggleSave: () -> Unit,
    onReply: () -> Unit,
    onReact: (String) -> Unit,
    onOpenSnap: (Boolean) -> Unit
) {
    val accent = if (isMe) CyberBlue else SnapCrimson
    var showQuickActions by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isMe) Alignment.End else Alignment.Start
    ) {
        if (isGroup && !isMe) {
            Text(
                text = msg.senderName,
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
            )
        }

        when (msg.type) {
            MessageType.STICKER -> {
                val mood = msg.stickerMood ?: AvatarMood.WAVE
                val avatar = senderUser?.avatar
                if (avatar != null) {
                    AvatarMoodSticker(avatar, mood, sizeDp = 88.dp, modifier = Modifier.clickable { showQuickActions = !showQuickActions })
                } else {
                    Text("${mood.emoji} ${mood.badgeText}", color = InkPrimary)
                }
            }
            MessageType.SNAP -> {
                val snap = msg.snap
                val opened = snap?.openedByIds?.contains(currentUserId) == true
                val replayed = snap?.replayedByIds?.contains(currentUserId) == true
                Surface(
                    color = if (opened) CharcoalSurface else SnapCrimsonContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .border(
                            1.dp,
                            if (opened) SubtleBorder else SnapCrimson.copy(alpha = 0.55f),
                            RoundedCornerShape(16.dp)
                        )
                        .clickable { onOpenSnap(opened && !replayed) }
                        .testTag("snap_message_${msg.id}")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = if (opened && !replayed) Icons.Filled.Replay else Icons.Filled.PlayArrow,
                            contentDescription = "Open snap",
                            tint = if (opened) InkSecondary else SnapCrimson,
                            modifier = Modifier.size(20.dp)
                        )
                        Column {
                            Text(
                                text = when {
                                    !opened -> "New Snap • Tap to view"
                                    !replayed -> "Opened • Tap to replay"
                                    else -> "Snap viewed"
                                },
                                style = MaterialTheme.typography.labelLarge,
                                color = if (opened) InkSecondary else InkPrimary
                            )
                            Text(
                                text = "${if ((snap?.timerSeconds ?: 0L) == 0L) "No limit" else "${snap?.timerSeconds}s"} • ${formatRelativeTime(msg.timestamp)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = InkTertiary
                            )
                        }
                    }
                }
            }
            else -> {
                Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(
                        modifier = Modifier
                            .widthIn(max = 280.dp)
                            .background(
                                if (isMe) CyberBlueContainer else ElevatedCard,
                                RoundedCornerShape(16.dp)
                            )
                            .border(
                                1.dp,
                                if (msg.saved) WarningAmber.copy(alpha = 0.6f)
                                else if (isMe) CyberBlue.copy(alpha = 0.3f) else SubtleBorder,
                                RoundedCornerShape(16.dp)
                            )
                            .clickable { showQuickActions = !showQuickActions }
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            if (!msg.replyPreview.isNullOrBlank()) {
                                Row(
                                    modifier = Modifier
                                        .background(MatteBlack.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                                        .padding(horizontal = 8.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(msg.replySenderName.orEmpty(), fontSize = 11.sp, fontWeight = FontWeight.Bold, color = CyberBlue)
                                    Text(msg.replyPreview, fontSize = 11.sp, color = InkSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            Text(msg.text, style = MaterialTheme.typography.bodyMedium, color = InkPrimary)
                        }
                    }
                    IconButton(onClick = onToggleSave) {
                        Icon(
                            imageVector = if (msg.saved) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                            contentDescription = if (msg.saved) "Unsave" else "Save",
                            tint = if (msg.saved) WarningAmber else InkTertiary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }

        // Reactions row
        if (msg.reactions.isNotEmpty()) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(top = 3.dp, start = 6.dp, end = 6.dp)
            ) {
                msg.reactions.forEach { (emoji, count) ->
                    Surface(
                        color = CharcoalSurface,
                        shape = RoundedCornerShape(999.dp),
                        modifier = Modifier
                            .border(1.dp, SubtleBorder, RoundedCornerShape(999.dp))
                            .clickable { onReact(emoji) }
                    ) {
                        Text("$emoji $count", fontSize = 11.sp, color = InkPrimary, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                    }
                }
            }
        }

        AnimatedVisibility(visible = showQuickActions) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .padding(top = 4.dp)
                    .background(CharcoalSurface, RoundedCornerShape(999.dp))
                    .border(1.dp, SubtleBorder, RoundedCornerShape(999.dp))
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                AvatarPresets.quickReactionEmojis.forEach { emoji ->
                    Text(
                        emoji,
                        fontSize = 18.sp,
                        modifier = Modifier
                            .clickable {
                                onReact(emoji)
                                showQuickActions = false
                            }
                            .padding(horizontal = 4.dp)
                    )
                }
                Text(
                    "Reply",
                    style = MaterialTheme.typography.labelSmall,
                    color = CyberBlue,
                    modifier = Modifier
                        .clickable {
                            onReply()
                            showQuickActions = false
                        }
                        .padding(horizontal = 6.dp)
                )
            }
        }
    }
}
