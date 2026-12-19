package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PersonRemove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AvatarPresets
import com.example.model.ChatMessage
import com.example.model.ChatThread
import com.example.model.Friendship
import com.example.model.UserProfile
import com.example.ui.components.AvatarArtwork
import com.example.ui.components.SnapMediaCanvas
import com.example.ui.components.StreakBadge
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.CyberBlue
import com.example.ui.theme.CyberBlueContainer
import com.example.ui.theme.DeepObsidian
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MatteBlack
import com.example.ui.theme.SnapCrimson
import com.example.ui.theme.SubtleBorder
import kotlinx.coroutines.delay

@Composable
fun SnapViewerOverlay(
    message: ChatMessage,
    sender: UserProfile?,
    isReplay: Boolean,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)
    val snap = message.snap ?: return
    val totalSeconds = snap.timerSeconds.toInt()
    var remaining by remember { mutableIntStateOf(totalSeconds) }

    LaunchedEffect(snap.id) {
        if (totalSeconds > 0) {
            while (remaining > 0) {
                delay(1000L)
                remaining -= 1
            }
            onClose()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MatteBlack)
            .clickable(onClick = onClose)
    ) {
        SnapMediaCanvas(
            sourceResKey = snap.sourceResKey,
            sourceUri = snap.sourceUri,
            filter = snap.filter,
            caption = snap.caption,
            captionYFraction = snap.captionYFraction,
            doodles = snap.doodles,
            stickers = snap.stickers,
            modifier = Modifier.fillMaxSize()
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                sender?.let { AvatarArtwork(it.avatar, modifier = Modifier.size(36.dp)) }
                Column {
                    Text(message.senderName, style = MaterialTheme.typography.titleSmall, color = InkPrimary)
                    Text(if (isReplay) "Replay" else "Snap", style = MaterialTheme.typography.labelSmall, color = CyberBlue)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (totalSeconds > 0) {
                    Surface(color = Color.Black.copy(alpha = 0.65f), shape = CircleShape) {
                        Text(
                            text = "${remaining}s",
                            style = MaterialTheme.typography.titleSmall,
                            color = CyberBlue,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
                IconButton(onClick = onClose, modifier = Modifier.background(Color.Black.copy(alpha = 0.6f), CircleShape)) {
                    Icon(Icons.Filled.Close, "Close snap", tint = InkPrimary)
                }
            }
        }
    }
}

@Composable
fun GroupModal(
    existingThread: ChatThread?,
    friends: List<UserProfile>,
    currentUserId: String,
    onClose: () -> Unit,
    onSave: (title: String, emoji: String, memberIds: List<String>) -> Unit
) {
    BackHandler(onBack = onClose)
    var title by remember { mutableStateOf(existingThread?.title.orEmpty()) }
    var emoji by remember { mutableStateOf(existingThread?.groupEmoji ?: AvatarPresets.groupEmojis.first()) }
    val selected = remember {
        mutableStateListOf<String>().apply {
            if (existingThread != null) addAll(existingThread.memberIds.filter { it != currentUserId })
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
            .clickable(onClick = onClose),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = DeepObsidian,
            shape = RoundedCornerShape(26.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp)
                .border(1.dp, SubtleBorder, RoundedCornerShape(26.dp))
                .clickable(enabled = false) {}
        ) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(if (existingThread == null) "New Group" else "Edit Group", style = MaterialTheme.typography.titleLarge, color = InkPrimary)
                    IconButton(onClick = onClose) { Icon(Icons.Filled.Close, "Close", tint = InkSecondary) }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(64) },
                    label = { Text("Group name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(AvatarPresets.groupEmojis) { em ->
                        Surface(
                            color = if (emoji == em) CyberBlueContainer else CharcoalSurface,
                            shape = CircleShape,
                            modifier = Modifier
                                .border(1.5.dp, if (emoji == em) CyberBlue else SubtleBorder, CircleShape)
                                .clickable { emoji = em }
                        ) { Text(em, fontSize = 20.sp, modifier = Modifier.padding(8.dp)) }
                    }
                }
                Text("Members", style = MaterialTheme.typography.titleSmall, color = InkSecondary)
                if (friends.isEmpty()) {
                    Text("Add friends first to include them.", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                } else {
                    LazyColumn(modifier = Modifier.height(160.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(friends, key = { it.id }) { friend ->
                            val isSel = selected.contains(friend.id)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(CharcoalSurface, RoundedCornerShape(12.dp))
                                    .clickable { if (isSel) selected.remove(friend.id) else selected.add(friend.id) }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    AvatarArtwork(friend.avatar, modifier = Modifier.size(34.dp))
                                    Text(friend.name, color = InkPrimary)
                                }
                                if (isSel) Icon(Icons.Filled.Check, null, tint = CyberBlue)
                            }
                        }
                    }
                }
                Button(
                    onClick = { onSave(title, emoji, selected.toList()) },
                    enabled = title.trim().isNotBlank(),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CyberBlue, contentColor = MatteBlack),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) { Text(if (existingThread == null) "Create Group" else "Save Changes", fontWeight = FontWeight.Bold) }
            }
        }
    }
}

@Composable
fun UserProfileModal(
    user: UserProfile,
    currentUserId: String,
    friendship: Friendship?,
    onClose: () -> Unit,
    onMessage: (UserProfile) -> Unit,
    onSnap: () -> Unit,
    onSendRequest: (String) -> Unit,
    onAcceptRequest: (String) -> Unit,
    onRemoveFriend: (String) -> Unit
) {
    BackHandler(onBack = onClose)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.72f))
            .clickable(onClick = onClose),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = DeepObsidian,
            shape = RoundedCornerShape(26.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
                .border(1.dp, SubtleBorder, RoundedCornerShape(26.dp))
                .clickable(enabled = false) {}
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    IconButton(onClick = onClose, modifier = Modifier.align(Alignment.TopEnd)) {
                        Icon(Icons.Filled.Close, "Close", tint = InkSecondary)
                    }
                    AvatarArtwork(
                        user.avatar,
                        modifier = Modifier
                            .size(96.dp)
                            .align(Alignment.Center)
                            .border(2.5.dp, CyberBlue, CircleShape)
                    )
                }
                Text(user.name, style = MaterialTheme.typography.headlineSmall, color = InkPrimary)
                Text(user.username, style = MaterialTheme.typography.titleSmall, color = CyberBlue)
                if (user.bio.isNotBlank()) {
                    Text(user.bio, style = MaterialTheme.typography.bodySmall, color = InkSecondary, textAlign = TextAlign.Center)
                }
                if (friendship != null && friendship.streakCount > 0L) {
                    StreakBadge(friendship.streakCount, friendship.streakExpiringSoon)
                }
                Spacer(Modifier.height(4.dp))
                when {
                    friendship?.status == "accepted" -> {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = { onMessage(user) },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = CyberBlue, contentColor = MatteBlack),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.ChatBubble, null, Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("Chat", fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(onClick = onSnap, shape = RoundedCornerShape(14.dp)) {
                                Icon(Icons.Filled.CameraAlt, "Snap", tint = CyberBlue)
                            }
                        }
                        OutlinedButton(
                            onClick = { onRemoveFriend(user.id) },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.PersonRemove, null, tint = SnapCrimson, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Remove Friend", color = SnapCrimson)
                        }
                    }
                    friendship?.status == "pending" && friendship.requestedBy != currentUserId -> {
                        Button(
                            onClick = { onAcceptRequest(user.id) },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CyberBlue, contentColor = MatteBlack),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Accept Friend Request", fontWeight = FontWeight.Bold) }
                    }
                    friendship?.status == "pending" -> {
                        Text("Request Pending", style = MaterialTheme.typography.labelLarge, color = InkSecondary)
                    }
                    else -> {
                        Button(
                            onClick = { onSendRequest(user.id) },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = CyberBlue, contentColor = MatteBlack),
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Add Friend", fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }
    }
}

@Composable
fun ChatInfoOverlay(
    thread: ChatThread,
    messages: List<ChatMessage>,
    users: List<UserProfile>,
    currentUser: UserProfile,
    onClose: () -> Unit,
    onManageGroup: (ChatThread) -> Unit,
    onViewProfile: (String) -> Unit
) {
    BackHandler(onBack = onClose)
    val members = users.filter { it.id in thread.memberIds || it.id == currentUser.id }
    val savedCount = messages.count { it.saved }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.65f))
            .clickable(onClick = onClose),
        contentAlignment = Alignment.CenterEnd
    ) {
        Surface(
            color = DeepObsidian,
            modifier = Modifier
                .fillMaxWidth(0.82f)
                .background(DeepObsidian)
                .clickable(enabled = false) {}
                .padding(20.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(if (thread.group) "Group Info" else "Chat Info", style = MaterialTheme.typography.titleLarge, color = InkPrimary)
                    IconButton(onClick = onClose) { Icon(Icons.Filled.Close, "Close", tint = InkSecondary) }
                }
                Text(thread.title, style = MaterialTheme.typography.headlineSmall, color = InkPrimary)
                Text("$savedCount saved messages", style = MaterialTheme.typography.labelMedium, color = CyberBlue)

                if (thread.group && thread.adminId == currentUser.id) {
                    OutlinedButton(onClick = { onManageGroup(thread) }, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Filled.Edit, null, tint = CyberBlue, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Manage Group", color = CyberBlue)
                    }
                }
                Text("Members (${members.size})", style = MaterialTheme.typography.titleSmall, color = InkSecondary)
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(members, key = { it.id }) { m ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(ElevatedCard, RoundedCornerShape(12.dp))
                                .clickable { if (m.id != currentUser.id) onViewProfile(m.id) }
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            AvatarArtwork(m.avatar, modifier = Modifier.size(36.dp))
                            Column {
                                Text(if (m.id == currentUser.id) "You (${m.name})" else m.name, color = InkPrimary, style = MaterialTheme.typography.titleSmall)
                                Text(m.username, color = InkSecondary, style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
            }
        }
    }
}
