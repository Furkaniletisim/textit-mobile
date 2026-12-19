package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.data.attemptAutoSignIn
import com.example.data.onGoogleSignInClicked
import com.example.model.AccessoryStyle
import com.example.model.AvatarConfig
import com.example.model.AvatarMood
import com.example.model.EyeStyle
import com.example.model.HairStyle
import com.example.model.MouthStyle
import com.example.model.randomFallbackHandle
import com.example.model.sanitizeUsername
import com.example.ui.components.AvatarArtwork
import com.example.ui.components.AvatarMoodSticker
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
import com.example.ui.theme.StreakFire
import com.example.ui.theme.SubtleBorder

@Composable
fun AuthScreen(
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        attemptAutoSignIn(
            context = context,
            credentialManager = credentialManager,
            scope = scope,
            onAuthSuccess = onAuthSuccess,
            onUnauthenticated = {}
        )
    }

    val previewAvatars = remember {
        listOf(
            AvatarConfig(skinTone = "#F0C9A9", hairStyle = HairStyle.CURTAIN, hairColor = "#2B1E1A", eyeStyle = EyeStyle.WINK, accessory = AccessoryStyle.ROUND_GLASSES, outfitColor = "#4DA3FF", backgroundStart = "#0A3647", backgroundEnd = "#151520"),
            AvatarConfig(skinTone = "#C98E67", hairStyle = HairStyle.AFRO, hairColor = "#141418", eyeStyle = EyeStyle.HAPPY, mouthStyle = MouthStyle.GRIN, accessory = AccessoryStyle.HEADPHONES, outfitColor = "#A855F7", backgroundStart = "#2D1842", backgroundEnd = "#12131B"),
            AvatarConfig(skinTone = "#E0B18F", hairStyle = HairStyle.SPIKY, hairColor = "#00D4FF", eyeStyle = EyeStyle.FOCUSED, accessory = AccessoryStyle.VISOR, outfitColor = "#FF6B35", backgroundStart = "#3B1D14", backgroundEnd = "#14141A")
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(CyberBlueContainer.copy(alpha = 0.7f), MatteBlack),
                    radius = 900f
                )
            )
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            // Avatar cluster showcase
            Row(
                horizontalArrangement = Arrangement.spacedBy((-14).dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AvatarArtwork(
                    config = previewAvatars[0],
                    modifier = Modifier
                        .size(72.dp)
                        .border(2.5.dp, MatteBlack, CircleShape)
                )
                AvatarMoodSticker(
                    config = previewAvatars[1],
                    mood = AvatarMood.WAVE,
                    sizeDp = 96.dp
                )
                AvatarArtwork(
                    config = previewAvatars[2],
                    modifier = Modifier
                        .size(72.dp)
                        .border(2.5.dp, MatteBlack, CircleShape)
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Textit",
                    style = MaterialTheme.typography.displaySmall,
                    color = InkPrimary
                )
                Text(
                    text = "Ephemeral snaps, 24h stories, snapstreaks, group chats, and your custom avatar — synced in real time.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkSecondary,
                    textAlign = TextAlign.Center
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(vertical = 4.dp)
            ) {
                FeaturePill(icon = { Icon(Icons.Filled.CameraAlt, null, Modifier.size(14.dp), CyberBlue) }, label = "Snaps")
                FeaturePill(icon = { Text("\uD83D\uDD25", fontSize = 12.sp) }, label = "Streaks")
                FeaturePill(icon = { Icon(Icons.Filled.AutoAwesome, null, Modifier.size(14.dp), SnapPurple) }, label = "Avatars")
            }

            Surface(
                color = CharcoalSurface,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, SubtleBorder, RoundedCornerShape(24.dp))
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Button(
                        onClick = {
                            isLoading = true
                            errorMessage = null
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                scope = scope,
                                onAuthSuccess = {
                                    isLoading = false
                                    onAuthSuccess()
                                },
                                onAuthError = { msg ->
                                    isLoading = false
                                    errorMessage = msg
                                },
                                onAuthCancelled = {
                                    isLoading = false
                                }
                            )
                        },
                        enabled = !isLoading,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CyberBlue,
                            contentColor = MatteBlack
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                            .testTag("google_sign_in_button")
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(22.dp),
                                color = MatteBlack,
                                strokeWidth = 2.5.dp
                            )
                        } else {
                            Icon(Icons.Filled.AccountCircle, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "Continue with Google",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    if (!errorMessage.isNullOrBlank()) {
                        Text(
                            text = errorMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = SnapCrimson,
                            textAlign = TextAlign.Center
                        )
                    }

                    Text(
                        text = "Synced with Cloud Firestore • Secure Google Sign-In",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkTertiary,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

@Composable
private fun FeaturePill(icon: @Composable () -> Unit, label: String) {
    Row(
        modifier = Modifier
            .background(ElevatedCard, RoundedCornerShape(999.dp))
            .border(1.dp, SubtleBorder, RoundedCornerShape(999.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        icon()
        Text(label, style = MaterialTheme.typography.labelMedium, color = InkPrimary)
    }
}

@Composable
fun OnboardingScreen(
    defaultName: String,
    defaultEmail: String,
    isBusy: Boolean,
    errorMessage: String?,
    onCreateProfile: (name: String, username: String) -> Unit,
    onSignOut: () -> Unit
) {
    var name by remember { mutableStateOf(defaultName.ifBlank { defaultEmail.substringBefore("@") }.take(40)) }
    var username by remember {
        val suggested = sanitizeUsername(defaultEmail.substringBefore("@").ifBlank { randomFallbackHandle() })
        mutableStateOf(if (suggested.length >= 3) suggested else randomFallbackHandle())
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MatteBlack)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = CharcoalSurface,
            shape = RoundedCornerShape(26.dp),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 420.dp)
                .border(1.dp, SubtleBorder, RoundedCornerShape(26.dp))
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text("Finish your profile", style = MaterialTheme.typography.headlineSmall, color = InkPrimary)
                Text(
                    "Pick your display name and a unique @username so friends can find you.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary,
                    textAlign = TextAlign.Center
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(40) },
                    label = { Text("Display name") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyberBlue,
                        unfocusedBorderColor = SubtleBorder,
                        focusedTextColor = InkPrimary,
                        unfocusedTextColor = InkPrimary
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("onboarding_name_input")
                )

                OutlinedTextField(
                    value = username,
                    onValueChange = { username = sanitizeUsername(it) },
                    label = { Text("Username") },
                    prefix = { Text("@", color = CyberBlue) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = CyberBlue,
                        unfocusedBorderColor = SubtleBorder,
                        focusedTextColor = InkPrimary,
                        unfocusedTextColor = InkPrimary
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("onboarding_username_input")
                )

                if (!errorMessage.isNullOrBlank()) {
                    Text(errorMessage, color = SnapCrimson, style = MaterialTheme.typography.bodySmall)
                }

                Button(
                    onClick = { onCreateProfile(name, username) },
                    enabled = !isBusy && name.trim().length >= 2 && username.length >= 3,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = CyberBlue, contentColor = MatteBlack),
                    modifier = Modifier.fillMaxWidth().height(50.dp).testTag("onboarding_create_button")
                ) {
                    if (isBusy) {
                        CircularProgressIndicator(Modifier.size(20.dp), MatteBlack, strokeWidth = 2.dp)
                    } else {
                        Text("Create Profile", fontWeight = FontWeight.Bold)
                    }
                }

                TextButton(onClick = onSignOut) {
                    Text("Sign out", color = InkSecondary)
                }
            }
        }
    }
}
