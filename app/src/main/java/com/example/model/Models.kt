package com.example.model

import androidx.annotation.Keep
import java.util.UUID
import kotlin.random.Random

enum class AppTab {
    CHATS, STORIES, CAMERA, FRIENDS, PROFILE
}

enum class FaceShape(val label: String) {
    ROUND("Round"),
    OVAL("Oval"),
    SQUARE("Sharp"),
    HEART("Soft")
}

enum class HairStyle(val label: String) {
    BUZZ("Buzz"),
    SPIKY("Spiky"),
    CURTAIN("Curtain"),
    BOB("Bob"),
    AFRO("Curly"),
    BUN("Top Bun"),
    SWEEP("Side Sweep")
}

enum class EyeStyle(val label: String) {
    DEFAULT("Classic"),
    WINK("Wink"),
    HAPPY("Happy"),
    FOCUSED("Calm"),
    SLEEPY("Sleepy")
}

enum class BrowStyle(val label: String) {
    NEUTRAL("Natural"),
    ARCHED("Arched"),
    BOLD("Bold"),
    RAISED("Playful")
}

enum class MouthStyle(val label: String) {
    SMILE("Smile"),
    GRIN("Grin"),
    SMIRK("Smirk"),
    OH("Wow"),
    COOL("Neutral")
}

enum class AccessoryStyle(val label: String) {
    NONE("None"),
    ROUND_GLASSES("Round Glasses"),
    VISOR("Sport Shades"),
    SHADES("Sunglasses"),
    HEADPHONES("Headphones"),
    BEANIE("Beanie")
}

enum class AvatarMood(val label: String, val badgeText: String, val emoji: String) {
    WAVE("Wave", "HI!", "\uD83D\uDC4B"),
    FIRE("Fire", "LIT", "\uD83D\uDD25"),
    SLEEPY("Sleepy", "ZZZ", "\uD83D\uDE34"),
    GG("GG", "GG!", "\uD83C\uDFAE"),
    HEART("Love", "LOVE", "\uD83D\uDC99"),
    HYPE("Hype", "YAY!", "\u2728")
}

enum class MessageType {
    TEXT, SNAP, STICKER, SYSTEM
}

enum class SnapFilter(val label: String) {
    NONE("Original"),
    CYBER("Cool"),
    MATTE("Soft"),
    WARM("Warm"),
    BW("B&W"),
    GLITCH("Fade")
}

@Keep
data class AvatarConfig(
    val skinTone: String = "#E0B18F",
    val faceShape: FaceShape = FaceShape.OVAL,
    val hairStyle: HairStyle = HairStyle.CURTAIN,
    val hairColor: String = "#2B1E1A",
    val eyeStyle: EyeStyle = EyeStyle.DEFAULT,
    val eyeColor: String = "#4E7AC7",
    val browStyle: BrowStyle = BrowStyle.NEUTRAL,
    val mouthStyle: MouthStyle = MouthStyle.SMILE,
    val accessory: AccessoryStyle = AccessoryStyle.NONE,
    val outfitColor: String = "#4DA3FF",
    val backgroundStart: String = "#233B55",
    val backgroundEnd: String = "#1A1D26"
) {
    fun toFirestoreMap(): Map<String, Any> = mapOf(
        "skinTone" to skinTone,
        "faceShape" to faceShape.name,
        "hairStyle" to hairStyle.name,
        "hairColor" to hairColor,
        "eyeStyle" to eyeStyle.name,
        "eyeColor" to eyeColor,
        "browStyle" to browStyle.name,
        "mouthStyle" to mouthStyle.name,
        "accessory" to accessory.name,
        "outfitColor" to outfitColor,
        "backgroundStart" to backgroundStart,
        "backgroundEnd" to backgroundEnd
    )

    companion object {
        fun fromMap(map: Map<*, *>?): AvatarConfig {
            if (map == null) return AvatarConfig()
            return AvatarConfig(
                skinTone = (map["skinTone"] as? String).orEmpty().ifBlank { "#E0B18F" },
                faceShape = safeEnum(map["faceShape"] as? String, FaceShape.OVAL),
                hairStyle = safeEnum(map["hairStyle"] as? String, HairStyle.CURTAIN),
                hairColor = (map["hairColor"] as? String).orEmpty().ifBlank { "#2B1E1A" },
                eyeStyle = safeEnum(map["eyeStyle"] as? String, EyeStyle.DEFAULT),
                eyeColor = (map["eyeColor"] as? String).orEmpty().ifBlank { "#4E7AC7" },
                browStyle = safeEnum(map["browStyle"] as? String, BrowStyle.NEUTRAL),
                mouthStyle = safeEnum(map["mouthStyle"] as? String, MouthStyle.SMILE),
                accessory = safeEnum(map["accessory"] as? String, AccessoryStyle.NONE),
                outfitColor = (map["outfitColor"] as? String).orEmpty().ifBlank { "#4DA3FF" },
                backgroundStart = (map["backgroundStart"] as? String).orEmpty().ifBlank { "#233B55" },
                backgroundEnd = (map["backgroundEnd"] as? String).orEmpty().ifBlank { "#1A1D26" }
            )
        }
    }
}

@Keep
data class UserProfile(
    val id: String = "",
    val name: String = "",
    val username: String = "",
    val usernameLower: String = "",
    val bio: String = "",
    val avatar: AvatarConfig = AvatarConfig(),
    val streakCount: Long = 0L,
    val streakExpiringSoon: Boolean = false,
    val online: Boolean = true,
    val discoverable: Boolean = true,
    val snapScore: Long = 0L,
    val lastActiveLabel: String = "now",
    val joinedAt: Long = 0L
)

@Keep
data class Friendship(
    val id: String = "",
    val userA: String = "",
    val userB: String = "",
    val memberIds: List<String> = emptyList(),
    val status: String = "pending",
    val requestedBy: String = "",
    val streakCount: Long = 0L,
    val streakExpiringSoon: Boolean = false
)

@Keep
data class DrawPoint(val x: Float = 0f, val y: Float = 0f)

@Keep
data class DoodleStroke(
    val points: List<DrawPoint> = emptyList(),
    val colorHex: String = "#00D4FF",
    val strokeWidth: Float = 6f
) {
    fun toFirestoreMap(): Map<String, Any> = mapOf(
        "points" to points.map { mapOf("x" to it.x.toDouble(), "y" to it.y.toDouble()) },
        "colorHex" to colorHex,
        "strokeWidth" to strokeWidth.toDouble()
    )

    companion object {
        fun fromMap(map: Map<*, *>): DoodleStroke {
            val rawPoints = (map["points"] as? List<*>) ?: emptyList<Any>()
            val pts = rawPoints.mapNotNull { entry ->
                val m = entry as? Map<*, *> ?: return@mapNotNull null
                DrawPoint(
                    x = (m["x"] as? Number)?.toFloat() ?: 0f,
                    y = (m["y"] as? Number)?.toFloat() ?: 0f
                )
            }
            return DoodleStroke(
                points = pts,
                colorHex = (map["colorHex"] as? String).orEmpty().ifBlank { "#00D4FF" },
                strokeWidth = (map["strokeWidth"] as? Number)?.toFloat() ?: 6f
            )
        }
    }
}

@Keep
data class PlacedSticker(
    val id: String = "",
    val emoji: String = "\uD83D\uDD25",
    val mood: AvatarMood? = null,
    val xFraction: Float = 0.5f,
    val yFraction: Float = 0.5f,
    val scale: Float = 1f
) {
    fun toFirestoreMap(): Map<String, Any?> = mapOf(
        "id" to id,
        "emoji" to emoji,
        "mood" to mood?.name,
        "xFraction" to xFraction.toDouble(),
        "yFraction" to yFraction.toDouble(),
        "scale" to scale.toDouble()
    )

    companion object {
        fun fromMap(map: Map<*, *>): PlacedSticker {
            val moodRaw = map["mood"] as? String
            return PlacedSticker(
                id = (map["id"] as? String).orEmpty(),
                emoji = (map["emoji"] as? String).orEmpty().ifBlank { "\uD83D\uDD25" },
                mood = moodRaw?.let { safeEnumOrNull<AvatarMood>(it) },
                xFraction = (map["xFraction"] as? Number)?.toFloat() ?: 0.5f,
                yFraction = (map["yFraction"] as? Number)?.toFloat() ?: 0.5f,
                scale = (map["scale"] as? Number)?.toFloat() ?: 1f
            )
        }
    }
}

@Keep
data class SnapPayload(
    val id: String = "",
    val sourceResKey: String? = null,
    val sourceUri: String? = null,
    val filter: SnapFilter = SnapFilter.NONE,
    val caption: String = "",
    val captionYFraction: Float = 0.5f,
    val doodles: List<DoodleStroke> = emptyList(),
    val stickers: List<PlacedSticker> = emptyList(),
    val timerSeconds: Long = 5L,
    val openedByIds: List<String> = emptyList(),
    val replayedByIds: List<String> = emptyList()
) {
    fun toFirestoreMap(): Map<String, Any?> = mapOf(
        "id" to id,
        "sourceResKey" to sourceResKey,
        "sourceUri" to sourceUri,
        "filter" to filter.name,
        "caption" to caption.take(200),
        "captionYFraction" to captionYFraction.toDouble().coerceIn(0.0, 1.0),
        "doodles" to doodles.take(30).map { it.toFirestoreMap() },
        "stickers" to stickers.take(20).map { it.toFirestoreMap() },
        "timerSeconds" to timerSeconds.coerceIn(0L, 60L),
        "openedByIds" to openedByIds.take(60),
        "replayedByIds" to replayedByIds.take(60)
    )

    companion object {
        fun fromMap(map: Map<*, *>?): SnapPayload? {
            if (map == null) return null
            val rawDoodles = (map["doodles"] as? List<*>) ?: emptyList<Any>()
            val rawStickers = (map["stickers"] as? List<*>) ?: emptyList<Any>()
            return SnapPayload(
                id = (map["id"] as? String).orEmpty(),
                sourceResKey = map["sourceResKey"] as? String,
                sourceUri = map["sourceUri"] as? String,
                filter = safeEnum(map["filter"] as? String, SnapFilter.NONE),
                caption = (map["caption"] as? String).orEmpty(),
                captionYFraction = (map["captionYFraction"] as? Number)?.toFloat() ?: 0.5f,
                doodles = rawDoodles.mapNotNull { (it as? Map<*, *>)?.let(DoodleStroke::fromMap) },
                stickers = rawStickers.mapNotNull { (it as? Map<*, *>)?.let(PlacedSticker::fromMap) },
                timerSeconds = (map["timerSeconds"] as? Number)?.toLong() ?: 5L,
                openedByIds = (map["openedByIds"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList(),
                replayedByIds = (map["replayedByIds"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
            )
        }
    }
}

@Keep
data class ChatMessage(
    val id: String = "",
    val threadId: String = "",
    val senderId: String = "",
    val senderName: String = "",
    val type: MessageType = MessageType.TEXT,
    val text: String = "",
    val timestamp: Long = 0L,
    val saved: Boolean = false,
    val replyToId: String? = null,
    val replyPreview: String? = null,
    val replySenderName: String? = null,
    val reactions: Map<String, Long> = emptyMap(),
    val snap: SnapPayload? = null,
    val stickerMood: AvatarMood? = null
)

@Keep
data class ChatThread(
    val id: String = "",
    val group: Boolean = false,
    val title: String = "",
    val memberIds: List<String> = emptyList(),
    val adminId: String? = null,
    val groupEmoji: String = "\uD83D\uDCAC",
    val lastMessagePreview: String = "",
    val lastMessageTime: Long = 0L,
    val unreadByUser: Map<String, Long> = emptyMap()
)

@Keep
data class StoryItem(
    val id: String = "",
    val userId: String = "",
    val authorName: String = "",
    val audienceIds: List<String> = emptyList(),
    val timestamp: Long = 0L,
    val caption: String = "",
    val sourceResKey: String? = null,
    val sourceUri: String? = null,
    val filter: SnapFilter = SnapFilter.NONE,
    val doodles: List<DoodleStroke> = emptyList(),
    val stickers: List<PlacedSticker> = emptyList(),
    val viewedByIds: List<String> = emptyList()
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class PendingMedia(
    val sourceResKey: String? = null,
    val sourceUri: String? = null
)

data class ActiveSnapView(
    val message: ChatMessage,
    val isReplay: Boolean
)

data class CameraScenePreset(val key: String, val label: String, val isGradient: Boolean)

object AvatarPresets {
    val skinSwatches = listOf(
        "#F4D6C1", "#F0C9A9", "#E0B18F", "#D9A47F", "#C98E67",
        "#B97D56", "#A96F49", "#8A5638", "#653B24"
    )
    val hairColors = listOf(
        "#141418", "#2B1E1A", "#5A3825", "#A46B39", "#E1B866",
        "#3B62FF", "#00D4FF", "#A855F7", "#FF4F79"
    )
    val eyeColors = listOf(
        "#00D4FF", "#65E8FF", "#6AD98B", "#FFB454",
        "#B56BFF", "#FF7CA3", "#4B3621", "#22242E"
    )
    val outfitColors = listOf(
        "#00B8DE", "#A855F7", "#FF6B35", "#22C58B",
        "#FF4F79", "#3B62FF", "#1F212B", "#EAB308"
    )
    val backdropPairs = listOf(
        "#0A3647" to "#151520",
        "#2D1842" to "#12131B",
        "#3B1D14" to "#14141A",
        "#0D352B" to "#12131A",
        "#1E2240" to "#111218",
        "#3A1826" to "#121319",
        "#1A1C24" to "#0B0B0D",
        "#004C66" to "#1D0E30"
    )
    val groupEmojis = listOf("\uD83D\uDC4B", "\uD83C\uDF89", "\uD83D\uDD25", "\uD83C\uDFAE", "\u2615", "\uD83C\uDFA7", "\u2728", "\uD83D\uDCF8")
    val quickReactionEmojis = listOf("\uD83D\uDD25", "\uD83D\uDE02", "\uD83D\uDC99", "\u2728", "\uD83D\uDC40")
    val doodleColors = listOf("#00D4FF", "#FFFFFF", "#FF3E6C", "#FFC145", "#2BE38A", "#B56BFF")
    val timerOptions = listOf(1L, 3L, 5L, 10L, 0L)
    val quickStickerEmojis = listOf("\uD83D\uDD25", "\u26A1", "\uD83D\uDE02", "\uD83D\uDC99", "\uD83C\uDF19", "\u2728", "\uD83C\uDFAE", "\uD83D\uDCF8")

    val cameraScenes = listOf(
        CameraScenePreset("neon_city", "Neon", false),
        CameraScenePreset("sunset_roof", "Rooftop", false),
        CameraScenePreset("coffee", "Cafe", false),
        CameraScenePreset("gradient_cyber", "Blue", true),
        CameraScenePreset("gradient_sunset", "Sunset", true),
        CameraScenePreset("gradient_emerald", "Mint", true)
    )

    fun randomConfig(): AvatarConfig {
        val (bgStart, bgEnd) = backdropPairs.random()
        return AvatarConfig(
            skinTone = skinSwatches.random(),
            faceShape = FaceShape.entries.random(),
            hairStyle = HairStyle.entries.random(),
            hairColor = hairColors.random(),
            eyeStyle = EyeStyle.entries.random(),
            eyeColor = eyeColors.random(),
            browStyle = BrowStyle.entries.random(),
            mouthStyle = MouthStyle.entries.random(),
            accessory = AccessoryStyle.entries.random(),
            outfitColor = outfitColors.random(),
            backgroundStart = bgStart,
            backgroundEnd = bgEnd
        )
    }
}

inline fun <reified T : Enum<T>> safeEnum(raw: String?, default: T): T =
    if (raw == null) default else enumValues<T>().firstOrNull { it.name == raw } ?: default

inline fun <reified T : Enum<T>> safeEnumOrNull(raw: String?): T? =
    if (raw == null) null else enumValues<T>().firstOrNull { it.name == raw }

fun shortId(prefix: String, len: Int = 8): String {
    val raw = UUID.randomUUID().toString().replace("-", "")
    return "${prefix}_${raw.take(len)}"
}

fun friendshipDocId(a: String, b: String): String =
    if (a < b) "${a}__${b}" else "${b}__${a}"

fun friendshipBetween(a: String, b: String, list: List<Friendship>): Friendship? =
    list.firstOrNull { (it.userA == a && it.userB == b) || (it.userA == b && it.userB == a) }

fun isFriendsWith(a: String, b: String, list: List<Friendship>): Boolean =
    friendshipBetween(a, b, list)?.status == "accepted"

fun formatRelativeTime(timestamp: Long): String {
    if (timestamp <= 0L) return "now"
    val diffMs = (System.currentTimeMillis() - timestamp).coerceAtLeast(0L)
    val mins = diffMs / 60_000L
    return when {
        mins < 1L -> "now"
        mins < 60L -> "${mins}m"
        mins < 1440L -> "${mins / 60L}h"
        else -> "${mins / 1440L}d"
    }
}

fun sanitizeUsername(raw: String): String =
    raw.trim().lowercase().removePrefix("@").replace(Regex("[^a-z0-9._]"), "").take(20)

fun randomFallbackHandle(): String = "user${Random.nextInt(1000, 9999)}"
