package com.streesobrs.tabletmusicplayer.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val LightColors = lightColorScheme(
    primary = Color(0xFF5A45D6),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE6DEFF),
    onPrimaryContainer = Color(0xFF1B0F63),
    secondary = Color(0xFFE0577F),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFFFD9E2),
    onSecondaryContainer = Color(0xFF3E0018),
    tertiary = Color(0xFF0E8F7E),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFB2F0E6),
    onTertiaryContainer = Color(0xFF00201C),
    background = Color(0xFFFBF9FF),
    onBackground = Color(0xFF1B1B22),
    surface = Color(0xFFFBF9FF),
    onSurface = Color(0xFF1B1B22),
    surfaceVariant = Color(0xFFE8E1F0),
    onSurfaceVariant = Color(0xFF49455A),
    outline = Color(0xFF7A768F),
    outlineVariant = Color(0xFFCBC5DA),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF5F1FA),
    surfaceContainer = Color(0xFFF0EBF7),
    surfaceContainerHigh = Color(0xFFEAE5F3),
    surfaceContainerHighest = Color(0xFFE4DFEE),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFC7B9FF),
    onPrimary = Color(0xFF2C1B87),
    primaryContainer = Color(0xFF4331AC),
    onPrimaryContainer = Color(0xFFE6DEFF),
    secondary = Color(0xFFFFB1C8),
    onSecondary = Color(0xFF650033),
    secondaryContainer = Color(0xFF8C1D4B),
    onSecondaryContainer = Color(0xFFFFD9E2),
    tertiary = Color(0xFF8FD9CB),
    onTertiary = Color(0xFF003731),
    tertiaryContainer = Color(0xFF0A5A4F),
    onTertiaryContainer = Color(0xFFB2F0E6),
    background = Color(0xFF121016),
    onBackground = Color(0xFFE6E0EC),
    surface = Color(0xFF121016),
    onSurface = Color(0xFFE6E0EC),
    surfaceVariant = Color(0xFF484459),
    onSurfaceVariant = Color(0xFFC9C4DB),
    outline = Color(0xFF928FA8),
    outlineVariant = Color(0xFF484459),
    surfaceContainerLowest = Color(0xFF0D0B12),
    surfaceContainerLow = Color(0xFF1B1822),
    surfaceContainer = Color(0xFF1F1C26),
    surfaceContainerHigh = Color(0xFF2A2632),
    surfaceContainerHighest = Color(0xFF35313E),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
)

private val AppTypography = Typography(
    headlineLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 32.sp, lineHeight = 40.sp),
    headlineMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 28.sp, lineHeight = 36.sp),
    headlineSmall = TextStyle(fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 32.sp),
    titleLarge = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 20.sp, lineHeight = 28.sp),
    titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 24.sp),
    titleSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
)

/**
 * 专辑封面缺失时使用的渐变色板，索引由 albumId 决定，保证同一张专辑颜色固定。
 */
val ArtGradients: List<List<Color>> = listOf(
    listOf(Color(0xFF6D5BFF), Color(0xFFB06AB3)),
    listOf(Color(0xFFFF7EB3), Color(0xFFFFB199)),
    listOf(Color(0xFF3A7BD5), Color(0xFF00D2FF)),
    listOf(Color(0xFF11998E), Color(0xFF38EF7D)),
    listOf(Color(0xFFFC5C7D), Color(0xFF6A82FB)),
    listOf(Color(0xFFF7971E), Color(0xFFFFD200)),
    listOf(Color(0xFFEE0979), Color(0xFFFF6A00)),
    listOf(Color(0xFF4776E6), Color(0xFF8E54E9)),
)

fun gradientFor(seed: Long): List<Color> {
    val index = ((seed % ArtGradients.size) + ArtGradients.size).toInt() % ArtGradients.size
    return ArtGradients[index]
}

/** 当前界面是否处于深色模式（供渐变背景等需要感知主题明暗的组件使用）。 */
val LocalDarkTheme = staticCompositionLocalOf { false }

@Composable
fun TabletMusicTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    pureBlackDark: Boolean = false,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val baseScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColors
        else -> LightColors
    }
    val colorScheme = if (darkTheme && pureBlackDark) {
        baseScheme.copy(
            background = Color.Black,
            surface = Color.Black,
            surfaceContainerLowest = Color.Black,
            surfaceContainerLow = Color(0xFF0A0A0C),
            surfaceContainer = Color(0xFF101012),
            surfaceContainerHigh = Color(0xFF161618),
            surfaceContainerHighest = Color(0xFF1C1C1F),
        )
    } else {
        baseScheme
    }
    CompositionLocalProvider(LocalDarkTheme provides darkTheme) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTypography,
            content = content,
        )
    }
}
