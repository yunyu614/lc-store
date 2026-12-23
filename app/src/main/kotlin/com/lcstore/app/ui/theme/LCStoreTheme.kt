package com.lcstore.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat

// Editorial Bento Palette — Brand Original for LC Store
val CobaltIndigo = Color(0xFF3B5BFF)
val CobaltIndigoLight = Color(0xFF6B84FF)
val CobaltIndigoSoft = Color(0xFFE8EDFF)
val EditorialCoral = Color(0xFFFF5A36)
val EditorialCoralSoft = Color(0xFFFFEDE8)
val EmeraldMint = Color(0xFF10B981)
val AmberGold = Color(0xFFF59E0B)

// Light Liquid Glass Canvas — airy #F4F5F7 backdrop with crisp pure-white cards
private val LightEditorialScheme = lightColorScheme(
    primary = CobaltIndigo,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE7EEFF),
    onPrimaryContainer = Color(0xFF15308C),
    secondary = EditorialCoral,
    onSecondary = Color.White,
    secondaryContainer = EditorialCoralSoft,
    onSecondaryContainer = Color(0xFF6B1A08),
    tertiary = EmeraldMint,
    onTertiary = Color.White,
    background = Color(0xFFF4F5F7),
    onBackground = Color(0xFF111318),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF111318),
    surfaceVariant = Color(0xFFECEEF2),
    onSurfaceVariant = Color(0xFF687082),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF8F9FB),
    surfaceContainer = Color(0xFFF0F2F5),
    surfaceContainerHigh = Color(0xFFE8EBF0),
    surfaceContainerHighest = Color(0xFFDFE3EA),
    outline = Color(0xFFD5DAE3),
    outlineVariant = Color(0xFFE6E9EF),
    error = Color(0xFFDC2626),
    onError = Color.White,
)

// Dark Obsidian Slate
private val DarkEditorialScheme = darkColorScheme(
    primary = CobaltIndigoLight,
    onPrimary = Color(0xFF0A1445),
    primaryContainer = Color(0xFF1B2B6E),
    onPrimaryContainer = Color(0xFFDCE4FF),
    secondary = Color(0xFFFF7A5C),
    onSecondary = Color(0xFF451004),
    secondaryContainer = Color(0xFF5C1E10),
    onSecondaryContainer = Color(0xFFFFDBD2),
    tertiary = Color(0xFF34D399),
    onTertiary = Color(0xFF033322),
    background = Color(0xFF0B0D12),
    onBackground = Color(0xFFF3F5FA),
    surface = Color(0xFF131720),
    onSurface = Color(0xFFF3F5FA),
    surfaceVariant = Color(0xFF1B202C),
    onSurfaceVariant = Color(0xFF9AA3B5),
    surfaceContainerLowest = Color(0xFF0E1118),
    surfaceContainerLow = Color(0xFF131720),
    surfaceContainer = Color(0xFF191E2A),
    surfaceContainerHigh = Color(0xFF212736),
    surfaceContainerHighest = Color(0xFF2A3142),
    outline = Color(0xFF343C50),
    outlineVariant = Color(0xFF232938),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
)

private val AmoledEditorialScheme = DarkEditorialScheme.copy(
    background = Color(0xFF000000),
    surface = Color(0xFF0A0C10),
    surfaceContainerLowest = Color(0xFF000000),
    surfaceContainerLow = Color(0xFF0C0E14),
    surfaceContainer = Color(0xFF121620),
)

private val LCStoreTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.ExtraBold,
        fontSize = 32.sp,
        lineHeight = 38.sp,
        letterSpacing = (-1.0).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp,
        lineHeight = 30.sp,
        letterSpacing = (-0.5).sp,
    ),
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.3).sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
        letterSpacing = (-0.2).sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 21.sp,
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 20.sp,
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        letterSpacing = 0.1.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.4.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        lineHeight = 13.sp,
        letterSpacing = 0.6.sp,
    ),
)

enum class ThemeMode { SYSTEM, LIGHT, DARK }

@Composable
fun LCStoreTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    amoledBlack: Boolean = false,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val colorScheme = when {
        darkTheme && amoledBlack -> AmoledEditorialScheme
        darkTheme -> DarkEditorialScheme
        else -> LightEditorialScheme
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = LCStoreTypography,
        content = content,
    )
}
