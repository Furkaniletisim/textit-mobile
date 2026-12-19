package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AccessoryStyle
import com.example.model.AvatarConfig
import com.example.model.AvatarMood
import com.example.model.BrowStyle
import com.example.model.EyeStyle
import com.example.model.FaceShape
import com.example.model.HairStyle
import com.example.model.MouthStyle
import com.example.ui.theme.CyberBlue
import com.example.ui.theme.MatteBlack

fun parseHexColor(hex: String?, fallback: Color = Color(0xFF4DA3FF)): Color {
    if (hex.isNullOrBlank()) return fallback
    return try {
        val clean = hex.trim().removePrefix("#")
        val value = clean.toLong(16)
        when (clean.length) {
            6 -> Color(0xFF000000L or value)
            8 -> Color(value)
            else -> fallback
        }
    } catch (_: Exception) {
        fallback
    }
}

private fun Color.darken(factor: Float): Color =
    Color(red * factor, green * factor, blue * factor, alpha)

private fun Color.lighten(factor: Float): Color =
    Color(
        red + (1f - red) * factor,
        green + (1f - green) * factor,
        blue + (1f - blue) * factor,
        alpha
    )

@Composable
fun AvatarArtwork(
    config: AvatarConfig,
    modifier: Modifier = Modifier,
    moodOverride: AvatarMood? = null,
    circular: Boolean = true,
    showGradientBg: Boolean = true
) {
    val shape = if (circular) CircleShape else RoundedCornerShape(22.dp)
    Box(
        modifier = modifier
            .clip(shape)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawAvatar(config, moodOverride, showGradientBg)
        }
    }
}

private fun DrawScope.drawAvatar(
    config: AvatarConfig,
    moodOverride: AvatarMood?,
    showGradientBg: Boolean
) {
    val s = minOf(size.width, size.height) / 100f
    val ox = (size.width - 100f * s) / 2f
    val oy = (size.height - 100f * s) / 2f
    fun x(v: Float) = ox + v * s
    fun y(v: Float) = oy + v * s

    val skin = parseHexColor(config.skinTone, Color(0xFFD9A47F))
    val hair = parseHexColor(config.hairColor, Color(0xFF2B1E1A))
    val eyeTint = parseHexColor(config.eyeColor, Color(0xFF4DA3FF))
    val outfit = parseHexColor(config.outfitColor, Color(0xFF4DA3FF))
    val bgStart = parseHexColor(config.backgroundStart, Color(0xFF233B55))
    val bgEnd = parseHexColor(config.backgroundEnd, Color(0xFF1A1D26))
    val hairHighlight = hair.lighten(0.22f)
    val browColor = hair.darken(0.9f)
    val darkEye = Color(0xFF14151C)
    val darkMouth = Color(0xFF422126)

    val effectiveEye = when (moodOverride) {
        AvatarMood.SLEEPY -> EyeStyle.SLEEPY
        AvatarMood.FIRE, AvatarMood.HYPE -> EyeStyle.FOCUSED
        AvatarMood.HEART, AvatarMood.GG -> EyeStyle.HAPPY
        AvatarMood.WAVE -> EyeStyle.WINK
        null -> config.eyeStyle
    }
    val effectiveMouth = when (moodOverride) {
        AvatarMood.FIRE, AvatarMood.HYPE -> MouthStyle.GRIN
        AvatarMood.SLEEPY -> MouthStyle.OH
        AvatarMood.WAVE, AvatarMood.HEART -> MouthStyle.SMILE
        AvatarMood.GG -> MouthStyle.SMIRK
        null -> config.mouthStyle
    }

    if (showGradientBg) {
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(bgStart, bgEnd),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height)
            )
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.08f),
            radius = 38f * s,
            center = Offset(x(50f), y(44f))
        )
    }

    // Back hair
    when (config.hairStyle) {
        HairStyle.AFRO -> {
            drawCircle(hair, 32f * s, Offset(x(50f), y(35f)))
            drawCircle(hair, 17f * s, Offset(x(29f), y(31f)))
            drawCircle(hair, 17f * s, Offset(x(71f), y(31f)))
        }
        HairStyle.BOB -> {
            drawRoundRect(
                color = hair,
                topLeft = Offset(x(21.5f), y(20f)),
                size = Size(57f * s, 48f * s),
                cornerRadius = CornerRadius(19f * s, 22f * s)
            )
        }
        HairStyle.BUN -> {
            drawCircle(hair, 14.5f * s, Offset(x(50f), y(15.5f)))
            drawOval(hair, Offset(x(26f), y(21f)), Size(48f * s, 30f * s))
        }
        else -> {
            drawOval(hair, Offset(x(26.5f), y(21f)), Size(47f * s, 26f * s))
        }
    }

    // Shoulders / hoodie
    val hoodie = Path().apply {
        moveTo(x(13f), y(105f))
        cubicTo(x(14f), y(77f), x(28f), y(73f), x(39f), y(72f))
        lineTo(x(61f), y(72f))
        cubicTo(x(72f), y(73f), x(86f), y(77f), x(87f), y(105f))
        close()
    }
    drawPath(hoodie, outfit)
    drawOval(outfit.darken(0.72f), Offset(x(35.5f), y(69.5f)), Size(29f * s, 12f * s))
    drawLine(Color.White.copy(alpha = 0.85f), Offset(x(44f), y(79f)), Offset(x(43.5f), y(91f)), 1.8f * s, StrokeCap.Round)
    drawLine(Color.White.copy(alpha = 0.85f), Offset(x(56f), y(79f)), Offset(x(56.5f), y(91f)), 1.8f * s, StrokeCap.Round)

    // Neck & Ears
    drawRoundRect(skin.darken(0.9f), Offset(x(42.2f), y(63.5f)), Size(15.6f * s, 12.5f * s), CornerRadius(4f * s, 4f * s))
    drawCircle(skin.darken(0.94f), 5.6f * s, Offset(x(27.5f), y(47f)))
    drawCircle(skin.darken(0.94f), 5.6f * s, Offset(x(72.5f), y(47f)))
    drawCircle(skin.darken(0.8f), 2.8f * s, Offset(x(27.5f), y(47f)))
    drawCircle(skin.darken(0.8f), 2.8f * s, Offset(x(72.5f), y(47f)))

    // Face shape
    when (config.faceShape) {
        FaceShape.ROUND -> drawOval(skin, Offset(x(28f), y(26f)), Size(44f * s, 42f * s))
        FaceShape.OVAL -> drawOval(skin, Offset(x(29f), y(23f)), Size(42f * s, 46f * s))
        FaceShape.SQUARE -> drawRoundRect(skin, Offset(x(28.5f), y(24.5f)), Size(43f * s, 42f * s), CornerRadius(12f * s, 14f * s))
        FaceShape.HEART -> {
            val heart = Path().apply {
                moveTo(x(50f), y(68f))
                cubicTo(x(26f), y(60f), x(26f), y(27f), x(50f), y(24.5f))
                cubicTo(x(74f), y(27f), x(74f), y(60f), x(50f), y(68f))
                close()
            }
            drawPath(heart, skin)
        }
    }

    // Blush & Nose
    val blushAlpha = if (moodOverride == AvatarMood.HEART) 0.42f else 0.19f
    drawOval(Color(0xFFFF6B8A).copy(alpha = blushAlpha), Offset(x(32.5f), y(50f)), Size(8.5f * s, 4.5f * s))
    drawOval(Color(0xFFFF6B8A).copy(alpha = blushAlpha), Offset(x(59f), y(50f)), Size(8.5f * s, 4.5f * s))
    drawArc(
        color = skin.darken(0.72f),
        startAngle = 0f,
        sweepAngle = 180f,
        useCenter = false,
        topLeft = Offset(x(47.2f), y(47.2f)),
        size = Size(5.6f * s, 4.6f * s),
        style = Stroke(width = 1.7f * s, cap = StrokeCap.Round)
    )

    // Eyes
    fun drawClassicEye(cx: Float) {
        drawOval(Color.White, Offset(x(cx - 4.4f), y(40.5f)), Size(8.8f * s, 6f * s))
        drawCircle(eyeTint, 2.7f * s, Offset(x(cx), y(43.5f)))
        drawCircle(darkEye, 1.5f * s, Offset(x(cx), y(43.5f)))
        drawCircle(Color.White, 0.8f * s, Offset(x(cx - 0.9f), y(42.6f)))
    }
    when (effectiveEye) {
        EyeStyle.DEFAULT -> {
            drawClassicEye(40.8f); drawClassicEye(59.2f)
        }
        EyeStyle.WINK -> {
            drawClassicEye(40.8f)
            val p = Path().apply {
                moveTo(x(55.4f), y(44.2f))
                quadraticTo(x(59.2f), y(40.5f), x(63f), y(44.2f))
            }
            drawPath(p, darkEye, style = Stroke(2.2f * s, cap = StrokeCap.Round))
        }
        EyeStyle.HAPPY -> listOf(40.8f, 59.2f).forEach { cx ->
            val p = Path().apply {
                moveTo(x(cx - 4f), y(44.5f))
                quadraticTo(x(cx), y(40.2f), x(cx + 4f), y(44.5f))
            }
            drawPath(p, darkEye, style = Stroke(2.4f * s, cap = StrokeCap.Round))
        }
        EyeStyle.FOCUSED -> listOf(40.8f, 59.2f).forEach { cx ->
            drawRoundRect(Color.White, Offset(x(cx - 4.4f), y(41.3f)), Size(8.8f * s, 4.4f * s), CornerRadius(2f * s, 2f * s))
            drawCircle(eyeTint, 2.1f * s, Offset(x(cx), y(43.5f)))
            drawCircle(darkEye, 1.2f * s, Offset(x(cx), y(43.5f)))
        }
        EyeStyle.SLEEPY -> listOf(40.8f, 59.2f).forEach { cx ->
            val p = Path().apply {
                moveTo(x(cx - 4f), y(43.2f))
                quadraticTo(x(cx), y(46.5f), x(cx + 4f), y(43.2f))
            }
            drawPath(p, darkEye, style = Stroke(2.2f * s, cap = StrokeCap.Round))
        }
    }

    // Brows
    if (config.browStyle == BrowStyle.ARCHED) {
        val left = Path().apply { moveTo(x(35.8f), y(37.8f)); quadraticTo(x(40.8f), y(34.4f), x(45.8f), y(37.8f)) }
        val right = Path().apply { moveTo(x(54.2f), y(37.8f)); quadraticTo(x(59.2f), y(34.4f), x(64.2f), y(37.8f)) }
        drawPath(left, browColor, style = Stroke(1.8f * s, cap = StrokeCap.Round))
        drawPath(right, browColor, style = Stroke(1.8f * s, cap = StrokeCap.Round))
    } else {
        val w = if (config.browStyle == BrowStyle.BOLD) 2.8f * s else 1.8f * s
        val ly1 = if (config.browStyle == BrowStyle.RAISED) 35.4f else 37.2f
        val ly2 = if (config.browStyle == BrowStyle.RAISED) 34.6f else 36.4f
        drawLine(browColor, Offset(x(36f), y(ly1)), Offset(x(45.5f), y(ly2)), w, StrokeCap.Round)
        drawLine(browColor, Offset(x(54.5f), y(36.6f)), Offset(x(64f), y(37.2f)), w, StrokeCap.Round)
    }

    // Mouth
    when (effectiveMouth) {
        MouthStyle.SMILE -> drawArc(
            color = darkMouth, startAngle = 0f, sweepAngle = 180f, useCenter = false,
            topLeft = Offset(x(42.6f), y(54.1f)), size = Size(14.8f * s, 6.8f * s),
            style = Stroke(2.2f * s, cap = StrokeCap.Round)
        )
        MouthStyle.GRIN -> {
            val grin = Path().apply {
                moveTo(x(41.5f), y(56f))
                quadraticTo(x(50f), y(63.5f), x(58.5f), y(56f))
                close()
            }
            drawPath(grin, Color.White)
            drawPath(grin, darkMouth, style = Stroke(1.7f * s, join = StrokeJoin.Round))
        }
        MouthStyle.SMIRK -> {
            val p = Path().apply { moveTo(x(43.8f), y(57.2f)); quadraticTo(x(52f), y(59f), x(57.8f), y(54.5f)) }
            drawPath(p, darkMouth, style = Stroke(2.1f * s, cap = StrokeCap.Round))
        }
        MouthStyle.OH -> drawOval(darkMouth, Offset(x(46.8f), y(54.5f)), Size(6.4f * s, 5.6f * s))
        MouthStyle.COOL -> drawLine(darkMouth, Offset(x(44f), y(57f)), Offset(x(56f), y(57f)), 2.1f * s, StrokeCap.Round)
    }

    // Front hair
    when (config.hairStyle) {
        HairStyle.BUZZ -> drawArc(hair.copy(alpha = 0.85f), 180f, 180f, true, Offset(x(28.5f), y(22f)), Size(43f * s, 22f * s))
        HairStyle.SPIKY -> {
            val p = Path().apply {
                moveTo(x(27f), y(36f)); lineTo(x(31f), y(18f)); lineTo(x(41f), y(26f))
                lineTo(x(48f), y(13f)); lineTo(x(58f), y(24f)); lineTo(x(67f), y(17f))
                lineTo(x(73.5f), y(36f)); quadraticTo(x(50f), y(28f), x(27f), y(36f)); close()
            }
            drawPath(p, hair)
            drawPath(p, hairHighlight.copy(alpha = 0.22f), style = Stroke(1f * s, join = StrokeJoin.Round))
        }
        HairStyle.CURTAIN -> {
            val l = Path().apply {
                moveTo(x(51f), y(20f)); cubicTo(x(32f), y(18f), x(24f), y(30f), x(28f), y(44f))
                cubicTo(x(35f), y(37f), x(42f), y(31f), x(49f), y(29f)); close()
            }
            val r = Path().apply {
                moveTo(x(49f), y(20f)); cubicTo(x(68f), y(18f), x(76f), y(30f), x(72f), y(44f))
                cubicTo(x(65f), y(37f), x(58f), y(31f), x(51f), y(29f)); close()
            }
            drawPath(l, hair); drawPath(r, hair)
        }
        HairStyle.BOB -> {
            val p = Path().apply {
                moveTo(x(27f), y(35f)); cubicTo(x(32f), y(18f), x(68f), y(18f), x(73f), y(35f))
                quadraticTo(x(58f), y(31f), x(27f), y(36f)); close()
            }
            drawPath(p, hair)
        }
        HairStyle.AFRO -> drawArc(hair, 180f, 180f, true, Offset(x(26f), y(20f)), Size(48f * s, 24f * s))
        HairStyle.BUN -> {
            drawArc(hair, 180f, 180f, true, Offset(x(27f), y(21.5f)), Size(46f * s, 23f * s))
            drawRoundRect(CyberBlue, Offset(x(42.5f), y(20.5f)), Size(15f * s, 3.2f * s), CornerRadius(1.6f * s, 1.6f * s))
        }
        HairStyle.SWEEP -> {
            val p = Path().apply {
                moveTo(x(26.5f), y(39f)); cubicTo(x(25f), y(18f), x(58f), y(15f), x(74.5f), y(28f))
                cubicTo(x(66f), y(35f), x(42f), y(29f), x(26.5f), y(39f)); close()
            }
            drawPath(p, hair)
        }
    }

    // Accessories
    when (config.accessory) {
        AccessoryStyle.NONE -> Unit
        AccessoryStyle.ROUND_GLASSES -> {
            drawCircle(Color.White.copy(alpha = 0.14f), 6.8f * s, Offset(x(40.5f), y(43.5f)))
            drawCircle(Color(0xFF1A1D24), 6.8f * s, Offset(x(40.5f), y(43.5f)), style = Stroke(1.9f * s))
            drawCircle(Color.White.copy(alpha = 0.14f), 6.8f * s, Offset(x(59.5f), y(43.5f)))
            drawCircle(Color(0xFF1A1D24), 6.8f * s, Offset(x(59.5f), y(43.5f)), style = Stroke(1.9f * s))
            drawLine(Color(0xFF1A1D24), Offset(x(47.3f), y(43.5f)), Offset(x(52.7f), y(43.5f)), 1.8f * s)
        }
        AccessoryStyle.SHADES -> {
            drawRoundRect(Color(0xFF111218), Offset(x(31.5f), y(39.9f)), Size(15.5f * s, 7.5f * s), CornerRadius(3f * s, 3f * s))
            drawRoundRect(Color(0xFF111218), Offset(x(53f), y(39.9f)), Size(15.5f * s, 7.5f * s), CornerRadius(3f * s, 3f * s))
            drawLine(Color(0xFF111218), Offset(x(47f), y(42f)), Offset(x(53f), y(42f)), 2.2f * s)
            drawLine(Color.White.copy(alpha = 0.35f), Offset(x(35f), y(41.5f)), Offset(x(40f), y(45.5f)), 1.6f * s, StrokeCap.Round)
            drawLine(Color.White.copy(alpha = 0.35f), Offset(x(56.5f), y(41.5f)), Offset(x(61.5f), y(45.5f)), 1.6f * s, StrokeCap.Round)
        }
        AccessoryStyle.VISOR -> {
            val visorBrush = Brush.horizontalGradient(
                listOf(Color(0xFF00D4FF).copy(alpha = 0.85f), Color(0xFF7B61FF).copy(alpha = 0.85f)),
                startX = x(30f), endX = x(70f)
            )
            drawRoundRect(visorBrush, Offset(x(30f), y(39.3f)), Size(40f * s, 8.2f * s), CornerRadius(4f * s, 4f * s))
            drawRoundRect(Color.White.copy(alpha = 0.65f), Offset(x(30f), y(39.3f)), Size(40f * s, 8.2f * s), CornerRadius(4f * s, 4f * s), style = Stroke(1.2f * s))
        }
        AccessoryStyle.HEADPHONES -> {
            drawArc(
                Color(0xFF1D202A), 180f, 180f, false,
                Offset(x(23.5f), y(17f)), Size(53f * s, 56f * s),
                style = Stroke(4.2f * s, cap = StrokeCap.Round)
            )
            drawRoundRect(CyberBlue, Offset(x(20.5f), y(40f)), Size(7.5f * s, 14f * s), CornerRadius(3.5f * s, 3.5f * s))
            drawRoundRect(CyberBlue, Offset(x(72f), y(40f)), Size(7.5f * s, 14f * s), CornerRadius(3.5f * s, 3.5f * s))
        }
        AccessoryStyle.BEANIE -> {
            val p = Path().apply {
                moveTo(x(25.5f), y(30f))
                cubicTo(x(27f), y(10f), x(73f), y(10f), x(74.5f), y(30f))
                close()
            }
            drawPath(p, Color(0xFF1E202B))
            drawRoundRect(Color(0xFF2D3140), Offset(x(24.5f), y(27.5f)), Size(51f * s, 7.5f * s), CornerRadius(3.5f * s, 3.5f * s))
            drawCircle(CyberBlue, 2.2f * s, Offset(x(64f), y(31.2f)))
        }
    }
}

@Composable
fun AvatarMoodSticker(
    config: AvatarConfig,
    mood: AvatarMood,
    sizeDp: Dp = 84.dp,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.size(sizeDp),
        contentAlignment = Alignment.Center
    ) {
        AvatarArtwork(
            config = config,
            moodOverride = mood,
            modifier = Modifier
                .size(sizeDp - 8.dp)
                .shadow(8.dp, CircleShape)
                .border(2.dp, Color.White.copy(alpha = 0.9f), CircleShape)
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .offset(y = 2.dp)
                .background(CyberBlue, RoundedCornerShape(999.dp))
                .border(1.5.dp, MatteBlack, RoundedCornerShape(999.dp))
                .padding(horizontal = 8.dp, vertical = 2.dp)
        ) {
            Text(
                text = "${mood.emoji} ${mood.badgeText}",
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                color = MatteBlack
            )
        }
    }
}
