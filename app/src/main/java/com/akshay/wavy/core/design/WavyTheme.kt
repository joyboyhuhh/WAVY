package com.akshay.wavy.core.design

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import com.akshay.wavy.domain.AccentChoice

@Composable
fun WavyTheme(
    darkTheme: Boolean = true,
    accent: AccentChoice = AccentChoice.OCEAN_BLUE,
    content: @Composable () -> Unit,
) {
    val scheme = remember(darkTheme, accent) {
        val accentColor = when (accent) {
            AccentChoice.OCEAN_BLUE -> Color(0xFF43B8EE)
            AccentChoice.SEA_GLASS -> Color(0xFF55D6BE)
            AccentChoice.TIDAL_VIOLET -> Color(0xFFB79BFF)
        }
        if (darkTheme) darkColorScheme(
            primary = accentColor, onPrimary = WavyColors.OnOcean, secondary = accentColor,
            background = WavyColors.Background, onBackground = WavyColors.PrimaryText,
            surface = WavyColors.Surface, onSurface = WavyColors.PrimaryText,
            surfaceVariant = WavyColors.DeepSurface, onSurfaceVariant = WavyColors.SecondaryText,
            outline = WavyColors.GlassBorder,
        ) else lightColorScheme(
            primary = Color(0xFF087EAD).blendWith(accentColor), onPrimary = Color.White,
            secondary = Color(0xFF167FA8).blendWith(accentColor), background = Color(0xFFF4F9FC),
            onBackground = Color(0xFF102332), surface = Color.White, onSurface = Color(0xFF102332),
            surfaceVariant = Color(0xFFE8F1F6), onSurfaceVariant = Color(0xFF435B6A),
            outline = Color(0xFFB5C9D4),
        )
    }
    MaterialTheme(
        colorScheme = scheme,
        typography = WavyTypography,
        content = content,
    )
}

private fun Color.blendWith(other: Color): Color = Color(
    red = (red + other.red) / 2f,
    green = (green + other.green) / 2f,
    blue = (blue + other.blue) / 2f,
    alpha = 1f,
)
