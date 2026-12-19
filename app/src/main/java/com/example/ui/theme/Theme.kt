package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val TextitDarkColorScheme = darkColorScheme(
    primary = CyberBlue,
    onPrimary = MatteBlack,
    primaryContainer = CyberBlueContainer,
    onPrimaryContainer = IceBlue,
    secondary = StreakFire,
    onSecondary = MatteBlack,
    secondaryContainer = StreakFireContainer,
    onSecondaryContainer = WarningAmber,
    tertiary = SnapPurple,
    onTertiary = MatteBlack,
    background = MatteBlack,
    onBackground = InkPrimary,
    surface = DeepObsidian,
    onSurface = InkPrimary,
    surfaceVariant = CharcoalSurface,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = MatteBlack,
    surfaceContainerLow = DeepObsidian,
    surfaceContainer = CharcoalSurface,
    surfaceContainerHigh = ElevatedCard,
    surfaceContainerHighest = SurfaceHighest,
    outline = SoftBorder,
    outlineVariant = SubtleBorder,
    error = SnapCrimson,
    onError = MatteBlack,
    errorContainer = SnapCrimsonContainer,
    onErrorContainer = InkPrimary
)

val TextitShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun TextitTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = TextitDarkColorScheme,
        typography = Typography,
        shapes = TextitShapes,
        content = content
    )
}
