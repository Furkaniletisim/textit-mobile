package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.StoryItem
import com.example.model.UserProfile
import com.example.model.formatRelativeTime
import com.example.ui.components.AvatarArtwork
import com.example.ui.components.SnapMediaCanvas
import com.example.ui.components.tr
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.CyberBlue
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MatteBlack
import com.example.ui.theme.SnapPurple
import com.example.ui.theme.SubtleBorder
import kotlinx.coroutines.delay

@Composable
fun StoriesScreen(
    currentUser: UserProfile,
    users: List<UserProfile>,
    stories: List<StoryItem>,
    turkish: Boolean,
    onOpenStory: (String) -> Unit,
    onAddStory: () -> Unit
) {
    val grouped = remember(stories, users, currentUser.id) {
        stories.groupBy { it.userId }.entries.mapNotNull { (authorId, list) ->
            val author = if (authorId == currentUser.id) currentUser else users.firstOrNull { it.id == authorId }
            author?.let { Triple(it, list.sortedByDescending { s -> s.timestamp }, list.any { s -> !s.viewedByIds.contains(currentUser.id) }) }
        }.sortedByDescending { it.first.id == currentUser.id }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MatteBlack)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(tr("stories.title", turkish), style = MaterialTheme.typography.headlineSmall, color = InkPrimary)
            Button(
                onClick = onAddStory,
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(containerColor = CyberBlue, contentColor = MatteBlack),
                modifier = Modifier.testTag("add_story_button")
            ) {
                Icon(Icons.Filled.Add, null, Modifier.size(16.dp))
                Text("Add Story", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            }
        }

        if (grouped.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(32.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("No stories yet", style = MaterialTheme.typography.titleLarge, color = InkPrimary)
                    Text("Share a snap to your story for friends to see.", style = MaterialTheme.typography.bodySmall, color = InkSecondary)
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(grouped, key = { it.first.id }) { (author, items, hasUnviewed) ->
                    val latest = items.first()
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(0.72f)
                            .clip(RoundedCornerShape(22.dp))
                            .border(
                                width = if (hasUnviewed) 2.5.dp else 1.dp,
                                brush = if (hasUnviewed) Brush.linearGradient(listOf(CyberBlue, SnapPurple))
                                else Brush.linearGradient(listOf(SubtleBorder, SubtleBorder)),
                                shape = RoundedCornerShape(22.dp)
                            )
                            .clickable { onOpenStory(author.id) }
                    ) {
                        SnapMediaCanvas(
                            sourceResKey = latest.sourceResKey,
                            sourceUri = latest.sourceUri,
                            filter = latest.filter,
                            caption = "",
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Black.copy(alpha = 0.25f), Color.Transparent, Color.Black.copy(alpha = 0.82f))
                                    )
                                )
                        )
                        Row(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AvatarArtwork(author.avatar, modifier = Modifier.size(34.dp).border(1.5.dp, Color.White, CircleShape))
                            Column {
                                Text(
                                    text = if (author.id == currentUser.id) "You" else author.name,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = InkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${items.size} snap • ${formatRelativeTime(latest.timestamp)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkSecondary
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun StoryViewerOverlay(
    author: UserProfile,
    stories: List<StoryItem>,
    isMe: Boolean,
    onMarkViewed: (StoryItem) -> Unit,
    onReply: (authorId: String, caption: String, replyText: String) -> Unit,
    onClose: () -> Unit
) {
    BackHandler(onBack = onClose)

    var index by remember { mutableIntStateOf(0) }
    var progress by remember { mutableFloatStateOf(0f) }
    var replyText by remember { mutableStateOf("") }
    val current = stories.getOrNull(index) ?: return

    LaunchedEffect(current.id) {
        onMarkViewed(current)
        progress = 0f
        while (progress < 1f) {
            delay(50L)
            progress += 0.01f
        }
        if (index < stories.lastIndex) index += 1 else onClose()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MatteBlack)
            .clickable {
                if (index < stories.lastIndex) index += 1 else onClose()
            }
    ) {
        SnapMediaCanvas(
            sourceResKey = current.sourceResKey,
            sourceUri = current.sourceUri,
            filter = current.filter,
            caption = current.caption,
            doodles = current.doodles,
            stickers = current.stickers,
            modifier = Modifier.fillMaxSize()
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.fillMaxWidth()) {
                stories.forEachIndexed { idx, _ ->
                    LinearProgressIndicator(
                        progress = {
                            when {
                                idx < index -> 1f
                                idx == index -> progress
                                else -> 0f
                            }
                        },
                        color = CyberBlue,
                        trackColor = Color.White.copy(alpha = 0.25f),
                        modifier = Modifier.weight(1f).height(3.dp).clip(RoundedCornerShape(999.dp))
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AvatarArtwork(author.avatar, modifier = Modifier.size(36.dp))
                    Column {
                        Text(author.name, style = MaterialTheme.typography.titleSmall, color = InkPrimary)
                        Text(formatRelativeTime(current.timestamp), style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                    }
                }
                IconButton(onClick = onClose, modifier = Modifier.background(Color.Black.copy(alpha = 0.5f), CircleShape)) {
                    Icon(Icons.Filled.Close, "Close story", tint = InkPrimary)
                }
            }
        }

        if (!isMe) {
            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = replyText,
                    onValueChange = { replyText = it.take(200) },
                    placeholder = { Text("Reply to story...", color = InkSecondary) },
                    singleLine = true,
                    shape = RoundedCornerShape(999.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = Color.Black.copy(alpha = 0.65f),
                        unfocusedContainerColor = Color.Black.copy(alpha = 0.65f),
                        focusedBorderColor = CyberBlue,
                        unfocusedBorderColor = SubtleBorder,
                        focusedTextColor = InkPrimary,
                        unfocusedTextColor = InkPrimary
                    ),
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        if (replyText.isNotBlank()) {
                            onReply(author.id, current.caption, replyText.trim())
                            replyText = ""
                        }
                    },
                    modifier = Modifier.background(CyberBlue, CircleShape)
                ) {
                    Icon(Icons.AutoMirrored.Filled.Send, "Send reply", tint = MatteBlack)
                }
            }
        } else {
            Surface(
                color = CharcoalSurface.copy(alpha = 0.85f),
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(bottom = 24.dp)
            ) {
                Text(
                    text = "${(current.viewedByIds.size - 1).coerceAtLeast(0)} views",
                    style = MaterialTheme.typography.labelLarge,
                    color = InkPrimary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                )
            }
        }
    }
}
