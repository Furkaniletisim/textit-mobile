package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Language
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.UserProfile
import com.example.ui.components.AvatarArtwork
import com.example.ui.components.tr
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.CyberBlue
import com.example.ui.theme.ElevatedCard
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MatteBlack
import com.example.ui.theme.SnapCrimson
import com.example.ui.theme.SubtleBorder

@Composable
fun ProfileScreen(
    currentUser: UserProfile,
    friendsCount: Int,
    storiesCount: Int,
    turkish: Boolean,
    onEditProfile: (String, String) -> Unit,
    onOpenAvatarBuilder: () -> Unit,
    onToggleLanguage: () -> Unit,
    onSignOut: () -> Unit,
    onDeleteAccount: () -> Unit
) {
    var showEditDialog by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MatteBlack)
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = tr("profile.title", turkish),
            style = MaterialTheme.typography.headlineSmall,
            color = InkPrimary,
            modifier = Modifier.fillMaxWidth()
        )

        Surface(
            color = CharcoalSurface,
            shape = RoundedCornerShape(26.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, SubtleBorder, RoundedCornerShape(26.dp))
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                AvatarArtwork(
                    config = currentUser.avatar,
                    modifier = Modifier
                        .size(116.dp)
                        .border(3.dp, CyberBlue, CircleShape)
                )
                Text(currentUser.name, style = MaterialTheme.typography.headlineSmall, color = InkPrimary)
                Text(currentUser.username, style = MaterialTheme.typography.titleSmall, color = CyberBlue)
                if (currentUser.bio.isNotBlank()) {
                    Text(
                        text = currentUser.bio,
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary,
                        textAlign = TextAlign.Center
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onOpenAvatarBuilder,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CyberBlue, contentColor = MatteBlack),
                        modifier = Modifier.weight(1f).testTag("open_avatar_builder_button")
                    ) {
                        Icon(Icons.Filled.Brush, null, Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(tr("profile.editAvatar", turkish), fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = { showEditDialog = true },
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("edit_profile_button")
                    ) {
                        Icon(Icons.Filled.Edit, "Edit profile", tint = InkPrimary, modifier = Modifier.size(16.dp))
                    }
                }
            }
        }

        // Stats
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatCard("Score", currentUser.snapScore.toString(), Modifier.weight(1f))
            StatCard("Friends", friendsCount.toString(), Modifier.weight(1f))
            StatCard("Stories", storiesCount.toString(), Modifier.weight(1f))
        }

        // Settings
        Surface(
            color = CharcoalSurface,
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, SubtleBorder, RoundedCornerShape(20.dp))
        ) {
            Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                TextButton(onClick = onToggleLanguage, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.Language, null, tint = CyberBlue)
                    Spacer(Modifier.width(10.dp))
                    Text(if (turkish) "Language: Türkçe (Switch to EN)" else "Language: English (Türkçe)", color = InkPrimary, modifier = Modifier.weight(1f))
                }
                TextButton(onClick = onSignOut, modifier = Modifier.fillMaxWidth().testTag("sign_out_button")) {
                    Icon(Icons.AutoMirrored.Filled.Logout, null, tint = InkSecondary)
                    Spacer(Modifier.width(10.dp))
                    Text(tr("profile.signOut", turkish), color = InkPrimary, modifier = Modifier.weight(1f))
                }
                TextButton(onClick = { showDeleteConfirm = true }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Filled.DeleteOutline, null, tint = SnapCrimson)
                    Spacer(Modifier.width(10.dp))
                    Text("Delete Account", color = SnapCrimson, modifier = Modifier.weight(1f))
                }
            }
        }
    }

    if (showEditDialog) {
        var name by remember { mutableStateOf(currentUser.name) }
        var bio by remember { mutableStateOf(currentUser.bio) }
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            containerColor = ElevatedCard,
            title = { Text("Edit Profile", color = InkPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it.take(40) }, label = { Text("Name") }, singleLine = true)
                    OutlinedTextField(value = bio, onValueChange = { bio = it.take(140) }, label = { Text("Bio") }, maxLines = 3)
                }
            },
            confirmButton = {
                Button(onClick = {
                    onEditProfile(name, bio)
                    showEditDialog = false
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showEditDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = ElevatedCard,
            title = { Text("Delete Account?", color = InkPrimary) },
            text = { Text("This deletes your profile and releases your @username permanently.", color = InkSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteAccount()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SnapCrimson, contentColor = MatteBlack)
                ) { Text("Delete") }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Surface(
        color = CharcoalSurface,
        shape = RoundedCornerShape(18.dp),
        modifier = modifier.border(1.dp, SubtleBorder, RoundedCornerShape(18.dp))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(value, style = MaterialTheme.typography.titleLarge, color = CyberBlue)
            Spacer(Modifier.height(2.dp))
            Text(label, style = MaterialTheme.typography.labelSmall, color = InkSecondary)
        }
    }
}
