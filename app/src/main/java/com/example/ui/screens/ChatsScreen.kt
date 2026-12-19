package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ChatThread
import com.example.model.Friendship
import com.example.model.StoryItem
import com.example.model.UserProfile
import com.example.model.formatRelativeTime
import com.example.model.friendshipBetween
import com.example.ui.components.AvatarArtwork
import com.example.ui.components.OnlineDot
import com.example.ui.components.StreakBadge
import com.example.ui.components.tr
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.CyberBlue
import com.example.ui.theme.CyberBlueContainer
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.InkTertiary
import com.example.ui.theme.MatteBlack
import com.example.ui.theme.SnapCrimson
import com.example.ui.theme.SnapPurple
import com.example.ui.theme.SubtleBorder

@Composable
fun ChatsScreen(
    currentUser: UserProfile,
    users: List<UserProfile>,
    friendships: List<Friendship>,
    threads: List<ChatThread>,
    stories: List<StoryItem>,
    searchQuery: String,
    turkish: Boolean,
    onSearchChange: (String) -> Unit,
    onSelectThread: (String) -> Unit,
    onOpenStory: (String) -> Unit,
    onCreateGroup: () -> Unit,
    onQuickSnap: () -> Unit,
    onGoToFriends: () -> Unit,
    onOpenProfile: () -> Unit
) {
    val filteredThreads = remember(threads, searchQuery, users) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) threads
        else threads.filter { thread ->
            val other = if (!thread.group) {
                val oid = thread.memberIds.firstOrNull { it != currentUser.id }
                users.firstOrNull { it.id == oid }?.name.orEmpty()
            } else ""
            thread.title.lowercase().contains(q) ||
                thread.lastMessagePreview.lowercase().contains(q) ||
                other.lowercase().contains(q)
        }
    }

    val storyAuthors = remember(stories, users, currentUser.id) {
        val grouped = stories.groupBy { it.userId }
        grouped.keys
            .filter { it != currentUser.id }
            .mapNotNull { authorId ->
                val user = users.firstOrNull { it.id == authorId } ?: return@mapNotNull null
                val list = grouped[authorId].orEmpty()
                val hasUnviewed = list.any { !it.viewedByIds.contains(currentUser.id) }
                Triple(user, list, hasUnviewed)
            }
    }
    val myStories = remember(stories, currentUser.id) {
        stories.filter { it.userId == currentUser.id }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MatteBlack)
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AvatarArtwork(
                    config = currentUser.avatar,
                    modifier = Modifier
                        .size(40.dp)
                        .border(1.5.dp, CyberBlue.copy(alpha = 0.6f), CircleShape)
                        .clickable(onClick = onOpenProfile)
                )
                Column {
                    Text(
                        text = tr("nav.chats", turkish),
                        style = MaterialTheme.typography.headlineSmall,
                        color = InkPrimary
                    )
                    Text(
                        text = currentUser.username,
                        style = MaterialTheme.typography.labelSmall,
                        color = CyberBlue
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(onClick = onCreateGroup, modifier = Modifier.testTag("create_group_button")) {
                    Icon(Icons.Filled.GroupAdd, contentDescription = "Create group", tint = InkPrimary)
                }
                IconButton(onClick = onQuickSnap, modifier = Modifier.testTag("quick_snap_button")) {
                    Icon(Icons.Filled.CameraAlt, contentDescription = "Take snap", tint = CyberBlue)
                }
            }
        }

        // Search
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            placeholder = { Text(tr("chats.search", turkish), color = InkTertiary) },
            leadingIcon = { Icon(Icons.Filled.Search, null, tint = InkSecondary) },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = CharcoalSurface,
                unfocusedContainerColor = CharcoalSurface,
                focusedBorderColor = CyberBlue,
                unfocusedBorderColor = SubtleBorder,
                focusedTextColor = InkPrimary,
                unfocusedTextColor = InkPrimary
            ),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .testTag("chats_search_input")
        )

        Spacer(Modifier.height(14.dp))

        // Stories rail
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            item {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(66.dp)
                        .clickable {
                            if (myStories.isNotEmpty()) onOpenStory(currentUser.id) else onQuickSnap()
                        }
                ) {
                    Box(contentAlignment = Alignment.BottomEnd) {
                        Box(
                            modifier = Modifier
                                .size(60.dp)
                                .border(
                                    width = 2.dp,
                                    brush = if (myStories.isNotEmpty()) Brush.linearGradient(listOf(CyberBlue, SnapPurple))
                                    else Brush.linearGradient(listOf(SubtleBorder, SubtleBorder)),
                                    shape = CircleShape
                                )
                                .padding(3.dp)
                        ) {
                            AvatarArtwork(currentUser.avatar, modifier = Modifier.fillMaxSize())
                        }
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .background(CyberBlue, CircleShape)
                                .border(2.dp, MatteBlack, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Filled.Add, null, tint = MatteBlack, modifier = Modifier.size(12.dp))
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (myStories.isNotEmpty()) tr("chats.yourStory", turkish) else tr("chats.addStory", turkish),
                        style = MaterialTheme.typography.labelSmall,
                        color = InkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            items(storyAuthors, key = { it.first.id }) { (author, _, hasUnviewed) ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(66.dp)
                        .clickable { onOpenStory(author.id) }
                ) {
                    Box(
                        modifier = Modifier
                            .size(60.dp)
                            .border(
                                width = 2.5.dp,
                                brush = if (hasUnviewed) Brush.linearGradient(listOf(CyberBlue, SnapPurple))
                                else Brush.linearGradient(listOf(SubtleBorder, SubtleBorder)),
                                shape = CircleShape
                            )
                            .padding(3.dp)
                    ) {
                        AvatarArtwork(author.avatar, modifier = Modifier.fillMaxSize())
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = author.name.substringBefore(" "),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (hasUnviewed) InkPrimary else InkTertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        if (filteredThreads.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        color = CyberBlueContainer,
                        shape = CircleShape,
                        modifier = Modifier.size(64.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Filled.CameraAlt, null, tint = CyberBlue, modifier = Modifier.size(28.dp))
                        }
                    }
                    Text(tr("chats.emptyTitle", turkish), style = MaterialTheme.typography.titleLarge, color = InkPrimary)
                    Text(
                        tr("chats.emptyBody", turkish),
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary
                    )
                    Button(
                        onClick = onGoToFriends,
                        colors = ButtonDefaults.buttonColors(containerColor = CyberBlue, contentColor = MatteBlack),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("empty_find_friends_button")
                    ) {
                        Text(tr("chats.findFriends", turkish), fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filteredThreads, key = { it.id }) { thread ->
                    val otherUser = if (!thread.group) {
                        val oid = thread.memberIds.firstOrNull { it != currentUser.id }
                        users.firstOrNull { it.id == oid }
                    } else null
                    val displayName = if (thread.group) thread.title else (otherUser?.name ?: thread.title)
                    val unread = thread.unreadByUser[currentUser.id] ?: 0L
                    val friendship = otherUser?.let { friendshipBetween(currentUser.id, it.id, friendships) }

                    Surface(
                        color = if (unread > 0L) ElevatedCard else CharcoalSurface.copy(alpha = 0.72f),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(
                                1.dp,
                                if (unread > 0L) CyberBlue.copy(alpha = 0.35f) else SubtleBorder.copy(alpha = 0.5f),
                                RoundedCornerShape(18.dp)
                            )
                            .clickable { onSelectThread(thread.id) }
                            .testTag("thread_item_${thread.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(contentAlignment = Alignment.BottomEnd) {
                                if (thread.group) {
                                    Box(
                                        modifier = Modifier
                                            .size(50.dp)
                                            .background(CyberBlueContainer, CircleShape)
                                            .border(1.5.dp, CyberBlue.copy(alpha = 0.4f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(thread.groupEmoji, fontSize = 22.sp)
                                    }
                                } else if (otherUser != null) {
                                    AvatarArtwork(otherUser.avatar, modifier = Modifier.size(50.dp))
                                    if (otherUser.online) OnlineDot()
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(50.dp)
                                            .background(ElevatedCard, CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(displayName.take(1).uppercase(), color = InkPrimary, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        text = displayName,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = InkPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    if (friendship != null && friendship.streakCount > 0L) {
                                        StreakBadge(friendship.streakCount, friendship.streakExpiringSoon)
                                    }
                                }
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = thread.lastMessagePreview.ifBlank { "Say hi!" },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (unread > 0L) CyberBlue else InkSecondary,
                                    fontWeight = if (unread > 0L) FontWeight.SemiBold else FontWeight.Normal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = formatRelativeTime(thread.lastMessageTime),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkTertiary
                                )
                                if (unread > 0L) {
                                    Box(
                                        modifier = Modifier
                                            .background(SnapCrimson, CircleShape)
                                            .padding(horizontal = 7.dp, vertical = 2.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = if (unread > 9L) "9+" else unread.toString(),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = InkPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
