package com.keroparator.laterly.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import com.keroparator.laterly.R
import com.keroparator.laterly.data.ItemType
import com.keroparator.laterly.data.ThemeMode

/** Apple'ın gruplanmış liste renkleri + Laterly vurgu rengi. */
@Immutable
data class LaterlyColors(
    val groupedBackground: Color,
    val card: Color,
    val cardPressed: Color,
    val separator: Color,
    val secondaryLabel: Color,
    val tertiaryLabel: Color,
    val accent: Color,
    val text: Color,
    val video: Color,
    val audio: Color,
    val other: Color,
    val note: Color,
    val swipeRead: Color,
    val swipeDelete: Color,
    /** Buzlu cam barların rengi ve ince kenarı. */
    val glass: Color,
    val glassBorder: Color,
) {
    fun forType(type: ItemType) = when (type) {
        ItemType.TEXT -> text
        ItemType.VIDEO -> video
        ItemType.AUDIO -> audio
        ItemType.OTHER -> other
        ItemType.NOTE -> note
    }
}

private val Light = LaterlyColors(
    groupedBackground = Color(0xFFF2F2F7),
    card = Color(0xFFFFFFFF),
    cardPressed = Color(0xFFE5E5EA),
    separator = Color(0x4A3C3C43),
    secondaryLabel = Color(0x993C3C43),
    tertiaryLabel = Color(0x4D3C3C43),
    accent = Color(0xFF4F46E5),
    text = Color(0xFF007AFF),
    video = Color(0xFFFF3B30),
    audio = Color(0xFFAF52DE),
    other = Color(0xFF8E8E93),
    note = Color(0xFFFF9500),
    swipeRead = Color(0xFF34C759),
    swipeDelete = Color(0xFFFF3B30),
    glass = Color(0xB8FFFFFF),
    glassBorder = Color(0x14000000),
)

private val Dark = LaterlyColors(
    groupedBackground = Color(0xFF000000),
    card = Color(0xFF1C1C1E),
    cardPressed = Color(0xFF2C2C2E),
    separator = Color(0xA6545458),
    secondaryLabel = Color(0x99EBEBF5),
    tertiaryLabel = Color(0x4DEBEBF5),
    accent = Color(0xFF8B8CF8),
    text = Color(0xFF0A84FF),
    video = Color(0xFFFF453A),
    audio = Color(0xFFBF5AF2),
    other = Color(0xFF98989D),
    note = Color(0xFFFF9F0A),
    swipeRead = Color(0xFF30D158),
    swipeDelete = Color(0xFFFF453A),
    glass = Color(0xB81C1C1E),
    glassBorder = Color(0x1FFFFFFF),
)

val LocalLaterlyColors = staticCompositionLocalOf { Light }

private fun scheme(c: LaterlyColors, dark: Boolean) = if (dark) {
    darkColorScheme(
        primary = c.accent,
        onPrimary = Color.Black,
        primaryContainer = Color(0xFF2E2A6B),
        onPrimaryContainer = Color(0xFFE0E0FF),
        secondaryContainer = Color(0xFF2E2A6B),
        onSecondaryContainer = Color(0xFFE0E0FF),
        background = c.groupedBackground,
        onBackground = Color.White,
        surface = c.groupedBackground,
        onSurface = Color.White,
        onSurfaceVariant = c.secondaryLabel,
        surfaceContainerLowest = c.groupedBackground,
        surfaceContainerLow = c.card,
        surfaceContainer = c.card,
        surfaceContainerHigh = c.cardPressed,
        surfaceContainerHighest = Color(0xFF3A3A3C),
        outline = c.separator,
        outlineVariant = c.separator,
        error = c.swipeDelete,
    )
} else {
    lightColorScheme(
        primary = c.accent,
        onPrimary = Color.White,
        primaryContainer = Color(0xFFE0E0FF),
        onPrimaryContainer = Color(0xFF1E1B4B),
        secondaryContainer = Color(0xFFE0E0FF),
        onSecondaryContainer = Color(0xFF1E1B4B),
        background = c.groupedBackground,
        onBackground = Color.Black,
        surface = c.groupedBackground,
        onSurface = Color.Black,
        onSurfaceVariant = c.secondaryLabel,
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = c.card,
        surfaceContainer = c.card,
        surfaceContainerHigh = c.card,
        surfaceContainerHighest = c.cardPressed,
        outline = c.separator,
        outlineVariant = c.separator,
        error = c.swipeDelete,
    )
}

/** Inter (değişken font): SF Pro'ya en yakın serbest lisanslı yazı tipi. */
@OptIn(ExperimentalTextApi::class)
private fun inter(weight: Int) = Font(
    R.font.inter,
    weight = FontWeight(weight),
    variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
)

val Inter = FontFamily(inter(400), inter(500), inter(600), inter(700), inter(800))

private fun style(size: Int, line: Int, weight: FontWeight = FontWeight.Normal, tracking: Float = 0f) =
    TextStyle(fontFamily = Inter, fontSize = size.sp, lineHeight = line.sp, fontWeight = weight, letterSpacing = tracking.sp)

/** Apple'ın tip ölçeği (Large Title 34, Body 17, Footnote 13), Inter ile. */
private val LaterlyTypography = Typography(
    displayLarge = style(40, 46, FontWeight.Bold, -0.9f),
    displayMedium = style(36, 42, FontWeight.Bold, -0.8f),
    displaySmall = style(34, 41, FontWeight.Bold, -0.7f),
    headlineLarge = style(30, 36, FontWeight.Bold, -0.6f),
    headlineMedium = style(28, 34, FontWeight.Bold, -0.5f),
    headlineSmall = style(22, 28, FontWeight.Bold, -0.4f),
    titleLarge = style(20, 25, FontWeight.SemiBold, -0.35f),
    titleMedium = style(17, 22, FontWeight.SemiBold, -0.3f),
    titleSmall = style(15, 20, FontWeight.SemiBold, -0.2f),
    bodyLarge = style(17, 22, tracking = -0.3f),
    bodyMedium = style(15, 20, tracking = -0.2f),
    bodySmall = style(13, 18, tracking = -0.05f),
    labelLarge = style(15, 20, FontWeight.Medium, -0.2f),
    labelMedium = style(13, 18, FontWeight.Medium, -0.05f),
    labelSmall = style(11, 13, FontWeight.Medium, 0.05f),
)

@Composable
fun isDark(mode: ThemeMode): Boolean = when (mode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT -> false
    ThemeMode.DARK -> true
}

@Composable
fun LaterlyTheme(mode: ThemeMode, content: @Composable () -> Unit) {
    val dark = isDark(mode)
    val colors = if (dark) Dark else Light
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !dark
                isAppearanceLightNavigationBars = !dark
            }
        }
    }
    CompositionLocalProvider(LocalLaterlyColors provides colors) {
        MaterialTheme(colorScheme = scheme(colors, dark), typography = LaterlyTypography, content = content)
    }
}
