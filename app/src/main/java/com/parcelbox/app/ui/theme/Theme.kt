package com.parcelbox.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/**
 * 택배함 프리미엄 다크 팔레트 (메모 글래스 v5.1.0 톤).
 * 배경 #0A0A0C · 보더리스 카드 #141418/#1C1C22 · 헤어라인 rgba(255,255,255,0.06) · 아이스 블루 #7DD3FC
 */
object ParcelColors {
    val Background = Color(0xFF0A0A0C)
    val Card = Color(0xFF141418)
    val CardRaised = Color(0xFF1C1C22)
    val Hairline = Color(0x0FFFFFFF) // rgba(255,255,255,0.06)
    val HairlineStrong = Color(0x17FFFFFF)

    val TextPrimary = Color(0xFFF5F5F7)
    val TextSecondary = Color(0xFF8E8E93)
    val TextTertiary = Color(0xFF5C5C63)

    val Accent = Color(0xFF7DD3FC)
    val AccentSoft = Color(0x1F7DD3FC)
    val AccentBorder = Color(0x3D7DD3FC)
    val OnAccent = Color(0xFF06202A)

    val Success = Color(0xFF4ADE80)
    val SuccessSoft = Color(0x1F4ADE80)
    val Warning = Color(0xFFFBBF24)
    val WarningSoft = Color(0x1FFBBF24)
    val Danger = Color(0xFFFF6B72)
    val DangerSoft = Color(0x1FFF6B72)
}

private val ParcelBoxColorScheme = darkColorScheme(
    primary = ParcelColors.Accent,
    onPrimary = ParcelColors.OnAccent,
    secondary = ParcelColors.Accent,
    onSecondary = ParcelColors.OnAccent,
    background = ParcelColors.Background,
    onBackground = ParcelColors.TextPrimary,
    surface = ParcelColors.Card,
    onSurface = ParcelColors.TextPrimary,
    surfaceVariant = ParcelColors.CardRaised,
    onSurfaceVariant = ParcelColors.TextSecondary,
    outline = ParcelColors.TextTertiary,
    error = ParcelColors.Danger,
    onError = ParcelColors.OnAccent,
)

@Composable
fun ParcelBoxTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ParcelBoxColorScheme,
        typography = Typography(),
        content = content,
    )
}
