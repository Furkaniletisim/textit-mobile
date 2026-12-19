package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.People
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.PeopleOutline
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.ImageCompressor
import com.example.model.AppTab
import com.example.model.DoodleStroke
import com.example.model.PlacedSticker
import com.example.model.SnapFilter
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.CyberBlue
import com.example.ui.theme.CyberBlueContainer
import com.example.ui.theme.DeepObsidian
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.MatteBlack
import com.example.ui.theme.SnapCrimson
import com.example.ui.theme.StreakFire
import com.example.ui.theme.StreakFireContainer
import com.example.ui.theme.SubtleBorder
import com.example.ui.theme.WarningAmber

fun tr(key: String, turkish: Boolean): String = if (!turkish) {
    when (key) {
        "nav.chats" -> "Chats"
        "nav.stories" -> "Stories"
        "nav.camera" -> "Camera"
        "nav.friends" -> "Friends"
        "nav.profile" -> "Profile"
        "chats.search" -> "Search chats or groups..."
        "chats.yourStory" -> "Your Story"
        "chats.addStory" -> "Add Story"
        "chats.emptyTitle" -> "No chats yet"
        "chats.emptyBody" -> "Add a friend or create a group to start snapping."
        "chats.findFriends" -> "Find Friends"
        "stories.title" -> "Stories"
        "friends.title" -> "Friends"
        "friends.addPlaceholder" -> "Add by @username"
        "profile.title" -> "Profile"
        "profile.editAvatar" -> "Edit Avatar"
        "profile.signOut" -> "Sign Out"
        else -> key
    }
} else {
    when (key) {
        "nav.chats" -> "Sohbetler"
        "nav.stories" -> "Hikayeler"
        "nav.camera" -> "Kamera"
        "nav.friends" -> "Arkadaşlar"
        "nav.profile" -> "Profil"
        "chats.search" -> "Sohbet veya grup ara..."
        "chats.yourStory" -> "Hikayen"
        "chats.addStory" -> "Ekle"
        "chats.emptyTitle" -> "Henüz sohbet yok"
        "chats.emptyBody" -> "Başlamak için arkadaş ekle veya grup oluştur."
        "chats.findFriends" -> "Arkadaş Bul"
        "stories.title" -> "Hikayeler"
        "friends.title" -> "Arkadaşlar"
        "friends.addPlaceholder" -> "@kullaniciadi ile ekle"
        "profile.title" -> "Profil"
        "profile.editAvatar" -> "Avatarı Düzenle"
        "profile.signOut" -> "Çıkış Yap"
        else -> key
    }
}

fun snapFilterColorFilter(filter: SnapFilter): ColorFilter? = when (filter) {
    SnapFilter.NONE -> null
    SnapFilter.BW -> ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(0f) })
    SnapFilter.WARM -> ColorFilter.colorMatrix(
        ColorMatrix(
            floatArrayOf(
                1.12f, 0.08f, 0f, 0f, 10f,
                0.04f, 1.02f, 0f, 0f, 4f,
                0f, 0f, 0.86f, 0f, -6f,
                0f, 0f, 0f, 1f, 0f
            )
        )
    )
    SnapFilter.CYBER -> ColorFilter.colorMatrix(
        ColorMatrix(
            floatArrayOf(
                0.92f, 0f, 0.08f, 0f, 0f,
                0f, 1.05f, 0.08f, 0f, 6f,
                0.05f, 0.1f, 1.2f, 0f, 14f,
                0f, 0f, 0f, 1f, 0f
            )
        )
    )
    SnapFilter.MATTE -> ColorFilter.colorMatrix(
        ColorMatrix(
            floatArrayOf(
                0.88f, 0.05f, 0.05f, 0f, 16f,
                0.05f, 0.88f, 0.05f, 0f, 16f,
                0.05f, 0.05f, 0.88f, 0f, 16f,
                0f, 0f, 0f, 1f, 0f
            )
        )
    )
    SnapFilter.GLITCH -> ColorFilter.colorMatrix(
        ColorMatrix(
            floatArrayOf(
                1.18f, 0f, 0.12f, 0f, 8f,
                0.04f, 0.92f, 0.08f, 0f, -2f,
                0.1f, 0.04f, 1.18f, 0f, 12f,
                0f, 0f, 0f, 1f, 0f
            )
        )
    )
}

fun snapGradientBrush(key: String?): Brush = when (key) {
    "gradient_sunset" -> Brush.linearGradient(listOf(Color(0xFF2E1437), Color(0xFFFF5E62), Color(0xFF1A1025)))
    "gradient_emerald" -> Brush.linearGradient(listOf(Color(0xFF0A2424), Color(0xFF00C9A7), Color(0xFF09141C)))
    else -> Brush.linearGradient(listOf(Color(0xFF071926), Color(0xFF006F96), Color(0xFF0B0B14)))
}

fun snapDrawableForKey(key: String?): Int? = when (key) {
    "neon_city" -> R.drawable.img_snap_neon_city
    "coffee" -> R.drawable.img_snap_coffee
    "sunset_roof" -> R.drawable.img_snap_sunset_roof
    else -> null
}

@Composable
fun SnapMediaCanvas(
    sourceResKey: String?,
    sourceUri: String?,
    filter: SnapFilter,
    caption: String,
    captionYFraction: Float = 0.5f,
    doodles: List<DoodleStroke> = emptyList(),
    stickers: List<PlacedSticker> = emptyList(),
    modifier: Modifier = Modifier
) {
    val decodedBitmap = remember(sourceUri) { ImageCompressor.decodeDataUri(sourceUri) }
    val drawableRes = snapDrawableForKey(sourceResKey)
    val colorFilter = remember(filter) { snapFilterColorFilter(filter) }

    BoxWithConstraints(modifier = modifier.background(snapGradientBrush(sourceResKey))) {
        val wPx = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val hPx = constraints.maxHeight.toFloat().coerceAtLeast(1f)

        if (decodedBitmap != null) {
            Image(
                bitmap = decodedBitmap.asImageBitmap(),
                contentDescription = "Snap image",
                contentScale = ContentScale.Crop,
                colorFilter = colorFilter,
                modifier = Modifier.fillMaxSize()
            )
        } else if (drawableRes != null) {
            Image(
                painter = painterResource(drawableRes),
                contentDescription = "Snap scene",
                contentScale = ContentScale.Crop,
                colorFilter = colorFilter,
                modifier = Modifier.fillMaxSize()
            )
        }

        if (doodles.isNotEmpty()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                doodles.forEach { stroke ->
                    if (stroke.points.size >= 2) {
                        val path = Path().apply {
                            val first = stroke.points.first()
                            moveTo(first.x * size.width, first.y * size.height)
                            stroke.points.drop(1).forEach { pt ->
                                lineTo(pt.x * size.width, pt.y * size.height)
                            }
                        }
                        drawPath(
                            path = path,
                            color = parseHexColor(stroke.colorHex, CyberBlue),
                            style = Stroke(
                                width = stroke.strokeWidth.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }
                }
            }
        }

        stickers.forEach { sticker ->
            Text(
                text = sticker.emoji,
                fontSize = (32f * sticker.scale).sp,
                modifier = Modifier.offset {
                    IntOffset(
                        x = ((sticker.xFraction * wPx) - 24f).toInt(),
                        y = ((sticker.yFraction * hPx) - 24f).toInt()
                    )
                }
            )
        }

        if (caption.isNotBlank()) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset { IntOffset(0, (captionYFraction.coerceIn(0.1f, 0.85f) * hPx).toInt()) }
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.62f))
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = caption,
                    color = InkPrimary,
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
fun StreakBadge(count: Long, expiringSoon: Boolean = false, modifier: Modifier = Modifier) {
    if (count <= 0L) return
    Row(
        modifier = modifier
            .background(StreakFireContainer, RoundedCornerShape(999.dp))
            .border(1.dp, (if (expiringSoon) WarningAmber else StreakFire).copy(alpha = 0.4f), RoundedCornerShape(999.dp))
            .padding(horizontal = 7.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = if (expiringSoon) "\u231B" else "\uD83D\uDD25",
            fontSize = 10.sp
        )
        Text(
            text = count.toString(),
            color = if (expiringSoon) WarningAmber else StreakFire,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun ToastBanner(message: String?, modifier: Modifier = Modifier) {
    AnimatedVisibility(
        visible = message != null,
        enter = fadeIn() + slideInVertically { -it },
        exit = fadeOut() + slideOutVertically { -it },
        modifier = modifier
    ) {
        Surface(
            color = CharcoalSurface,
            shape = RoundedCornerShape(999.dp),
            tonalElevation = 6.dp,
            shadowElevation = 8.dp,
            modifier = Modifier
                .border(1.dp, SubtleBorder, RoundedCornerShape(999.dp))
                .padding(horizontal = 20.dp, vertical = 10.dp)
        ) {
            Text(
                text = message.orEmpty(),
                color = InkPrimary,
                style = MaterialTheme.typography.labelLarge
            )
        }
    }
}

@Composable
fun TextitBottomNav(
    activeTab: AppTab,
    unreadChats: Long,
    pendingRequests: Int,
    turkish: Boolean,
    onSelectTab: (AppTab) -> Unit
) {
    NavigationBar(
        containerColor = DeepObsidian,
        contentColor = InkPrimary,
        windowInsets = WindowInsets.navigationBars,
        tonalElevation = 0.dp,
        modifier = Modifier.border(width = 1.dp, color = SubtleBorder, shape = RoundedCornerShape(0.dp))
    ) {
        val items = listOf(
            Triple(AppTab.CHATS, tr("nav.chats", turkish), Icons.Filled.ChatBubble to Icons.Outlined.ChatBubbleOutline),
            Triple(AppTab.STORIES, tr("nav.stories", turkish), Icons.Filled.AutoAwesome to Icons.Outlined.AutoAwesome),
            Triple(AppTab.CAMERA, tr("nav.camera", turkish), Icons.Filled.CameraAlt to Icons.Outlined.CameraAlt),
            Triple(AppTab.FRIENDS, tr("nav.friends", turkish), Icons.Filled.People to Icons.Outlined.PeopleOutline),
            Triple(AppTab.PROFILE, tr("nav.profile", turkish), Icons.Filled.Person to Icons.Outlined.PersonOutline)
        )

        items.forEach { (tab, label, icons) ->
            val selected = activeTab == tab
            NavigationBarItem(
                selected = selected,
                onClick = { onSelectTab(tab) },
                modifier = Modifier.testTag("nav_${tab.name.lowercase()}"),
                icon = {
                    val badgeCount = when (tab) {
                        AppTab.CHATS -> unreadChats.toInt()
                        AppTab.FRIENDS -> pendingRequests
                        else -> 0
                    }
                    if (badgeCount > 0) {
                        BadgedBox(
                            badge = {
                                Badge(containerColor = SnapCrimson, contentColor = InkPrimary) {
                                    Text(if (badgeCount > 9) "9+" else badgeCount.toString(), fontSize = 9.sp)
                                }
                            }
                        ) {
                            Icon(
                                imageVector = if (selected) icons.first else icons.second,
                                contentDescription = label,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    } else {
                        Icon(
                            imageVector = if (selected) icons.first else icons.second,
                            contentDescription = label,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                },
                label = { Text(label, style = MaterialTheme.typography.labelSmall, maxLines = 1) },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = CyberBlue,
                    selectedTextColor = CyberBlue,
                    indicatorColor = CyberBlueContainer,
                    unselectedIconColor = InkSecondary,
                    unselectedTextColor = InkSecondary
                )
            )
        }
    }
}

@Composable
fun OnlineDot(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(12.dp)
            .background(Color(0xFF3ED598), CircleShape)
            .border(2.dp, MatteBlack, CircleShape)
    )
}
