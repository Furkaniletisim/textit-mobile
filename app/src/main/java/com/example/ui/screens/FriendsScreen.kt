package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.model.Friendship
import com.example.model.UserProfile
import com.example.model.friendshipBetween
import com.example.ui.components.AvatarArtwork
import com.example.ui.components.StreakBadge
import com.example.ui.components.tr
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.CyberBlue
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.InkTertiary
import com.example.ui.theme.MatteBlack
import com.example.ui.theme.SubtleBorder

@Composable
fun FriendsScreen(
    currentUser: UserProfile,
    users: List<UserProfile>,
    friendships: List<Friendship>,
    turkish: Boolean,
    onAddByUsername: (String) -> Unit,
    onAcceptRequest: (String) -> Unit,
    onSendRequest: (String) -> Unit,
    onStartChat: (UserProfile) -> Unit,
    onViewProfile: (String) -> Unit,
    onCreateGroup: () -> Unit
) {
    var handleInput by remember { mutableStateOf("") }

    val others = remember(users, currentUser.id) { users.filter { it.id != currentUser.id } }
    val pendingIncoming = remember(friendships, others, currentUser.id) {
        friendships.filter { it.status == "pending" && it.requestedBy != currentUser.id }
            .mapNotNull { f ->
                val oid = if (f.userA == currentUser.id) f.userB else f.userA
                others.firstOrNull { it.id == oid }
            }
    }
    val acceptedFriends = remember(friendships, others, currentUser.id) {
        friendships.filter { it.status == "accepted" }
            .mapNotNull { f ->
                val oid = if (f.userA == currentUser.id) f.userB else f.userA
                others.firstOrNull { it.id == oid }?.let { it to f }
            }
    }
    val discoverUsers = remember(others, friendships, currentUser.id) {
        others.filter { u -> friendshipBetween(currentUser.id, u.id, friendships) == null }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier
            .fillMaxSize()
            .background(MatteBlack)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(tr("friends.title", turkish), style = MaterialTheme.typography.headlineSmall, color = InkPrimary)
                IconButton(onClick = onCreateGroup) {
                    Icon(Icons.Filled.GroupAdd, "Create group", tint = CyberBlue)
                }
            }
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                OutlinedTextField(
                    value = handleInput,
                    onValueChange = { handleInput = it },
                    placeholder = { Text(tr("friends.addPlaceholder", turkish), color = InkTertiary) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = CharcoalSurface,
                        unfocusedContainerColor = CharcoalSurface,
                        focusedBorderColor = CyberBlue,
                        unfocusedBorderColor = SubtleBorder,
                        focusedTextColor = InkPrimary,
                        unfocusedTextColor = InkPrimary
                    ),
                    modifier = Modifier.weight(1f).testTag("add_friend_username_input")
                )
                Button(
                    onClick = {
                        if (handleInput.isNotBlank()) {
                            onAddByUsername(handleInput)
                            handleInput = ""
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CyberBlue, contentColor = MatteBlack),
                    modifier = Modifier.height(54.dp).testTag("add_friend_submit_button")
                ) {
                    Icon(Icons.Filled.PersonAdd, "Add friend")
                }
            }
        }

        if (pendingIncoming.isNotEmpty()) {
            item {
                Text("Friend Requests", style = MaterialTheme.typography.titleSmall, color = CyberBlue)
            }
            items(pendingIncoming, key = { "req_${it.id}" }) { user ->
                UserRowCard(
                    user = user,
                    streakCount = 0L,
                    onClick = { onViewProfile(user.id) },
                    trailing = {
                        Button(
                            onClick = { onAcceptRequest(user.id) },
                            colors = ButtonDefaults.buttonColors(containerColor = CyberBlue, contentColor = MatteBlack),
                            shape = RoundedCornerShape(999.dp)
                        ) { Text("Accept", fontWeight = FontWeight.Bold) }
                    }
                )
            }
        }

        item {
            Text("My Friends (${acceptedFriends.size})", style = MaterialTheme.typography.titleSmall, color = InkSecondary)
        }
        if (acceptedFriends.isEmpty()) {
            item {
                Text("Add friends by @username or from below.", style = MaterialTheme.typography.bodySmall, color = InkTertiary)
            }
        } else {
            items(acceptedFriends, key = { "fr_${it.first.id}" }) { (user, f) ->
                UserRowCard(
                    user = user,
                    streakCount = f.streakCount,
                    onClick = { onViewProfile(user.id) },
                    trailing = {
                        IconButton(onClick = { onStartChat(user) }) {
                            Icon(Icons.Filled.ChatBubble, "Chat", tint = CyberBlue)
                        }
                    }
                )
            }
        }

        if (discoverUsers.isNotEmpty()) {
            item {
                Spacer(Modifier.height(6.dp))
                Text("Discover", style = MaterialTheme.typography.titleSmall, color = InkSecondary)
            }
            items(discoverUsers, key = { "disc_${it.id}" }) { user ->
                UserRowCard(
                    user = user,
                    streakCount = 0L,
                    onClick = { onViewProfile(user.id) },
                    trailing = {
                        OutlinedButton(
                            onClick = { onSendRequest(user.id) },
                            shape = RoundedCornerShape(999.dp)
                        ) { Text("+ Add", color = CyberBlue) }
                    }
                )
            }
        }
    }
}

@Composable
private fun UserRowCard(
    user: UserProfile,
    streakCount: Long,
    onClick: () -> Unit,
    trailing: @Composable () -> Unit
) {
    Surface(
        color = CharcoalSurface,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, SubtleBorder, RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            AvatarArtwork(user.avatar, modifier = Modifier.size(46.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(user.name, style = MaterialTheme.typography.titleMedium, color = InkPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    StreakBadge(streakCount)
                }
                Text(user.username, style = MaterialTheme.typography.labelSmall, color = InkSecondary)
            }
            trailing()
        }
    }
}
