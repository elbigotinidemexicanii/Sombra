package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val SombraColorScheme = darkColorScheme(
    primary = LampAmber,
    onPrimary = VoidObsidian,
    primaryContainer = LampAmberDim,
    onPrimaryContainer = DawnGold,
    secondary = SpectralCyan,
    onSecondary = VoidObsidian,
    secondaryContainer = SpectralCyanContainer,
    onSecondaryContainer = SpectralCyan,
    tertiary = DreadCrimson,
    onTertiary = PaperWhite,
    tertiaryContainer = DreadCrimsonContainer,
    onTertiaryContainer = DreadCrimson,
    background = VoidObsidian,
    onBackground = PaperWhite,
    surface = DeepShadowSurface,
    onSurface = PaperWhite,
    surfaceVariant = MoonlitIndigo,
    onSurfaceVariant = MistGray,
    outline = HairlineSlate,
    outlineVariant = ElevatedSlate,
    error = DreadCrimson,
    onError = PaperWhite,
)

private val SombraShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
)

@Composable
fun SombraTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = SombraColorScheme,
        typography = SombraTypography,
        shapes = SombraShapes,
        content = content,
    )
}
