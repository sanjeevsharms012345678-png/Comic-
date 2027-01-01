package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.model.ThemeMode

private val DarkColorScheme = darkColorScheme(
    primary = AmberGold,
    onPrimary = Color(0xFF1A1200),
    primaryContainer = AmberGoldContainer,
    onPrimaryContainer = Color(0xFFFFDE9F),
    secondary = TealPulse,
    onSecondary = Color(0xFF00201E),
    secondaryContainer = TealPulseContainer,
    onSecondaryContainer = Color(0xFF9DF2EC),
    tertiary = ElectricCoral,
    onTertiary = Color(0xFF2E0407),
    tertiaryContainer = ElectricCoralContainer,
    onTertiaryContainer = Color(0xFFFFDAD9),
    background = InkObsidian,
    onBackground = Color(0xFFF3F5F8),
    surface = InkSurface,
    onSurface = Color(0xFFF3F5F8),
    surfaceVariant = InkCard,
    onSurfaceVariant = Color(0xFFA7B2C5),
    surfaceContainerLowest = InkObsidian,
    surfaceContainerLow = InkSurface,
    surfaceContainer = InkCard,
    surfaceContainerHigh = InkCardElevated,
    surfaceContainerHighest = Color(0xFF2A364F),
    outline = InkOutline,
    outlineVariant = Color(0xFF222B3D)
)

private val LightColorScheme = lightColorScheme(
    primary = VermilionAccent,
    onPrimary = PaperWhite,
    primaryContainer = VermilionContainer,
    onPrimaryContainer = Color(0xFF4D1B00),
    secondary = IndigoInk,
    onSecondary = PaperWhite,
    secondaryContainer = IndigoInkContainer,
    onSecondaryContainer = Color(0xFF0E1B5E),
    tertiary = EmeraldBadge,
    onTertiary = PaperWhite,
    tertiaryContainer = EmeraldBadgeContainer,
    onTertiaryContainer = Color(0xFF003127),
    background = PaperIvory,
    onBackground = CharcoalInk,
    surface = PaperIvory,
    onSurface = CharcoalInk,
    surfaceVariant = PaperMuted,
    onSurfaceVariant = CharcoalMuted,
    surfaceContainerLowest = PaperWhite,
    surfaceContainerLow = Color(0xFFFAF8F3),
    surfaceContainer = PaperWhite,
    surfaceContainerHigh = PaperMuted,
    surfaceContainerHighest = Color(0xFFE3DDD0),
    outline = PaperOutline,
    outlineVariant = Color(0xFFE5DFD2)
)

val ComicWorldShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ComicWorldTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val useDark = when (themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    MaterialTheme(
        colorScheme = if (useDark) DarkColorScheme else LightColorScheme,
        typography = ComicWorldTypography,
        shapes = ComicWorldShapes,
        content = content
    )
}
