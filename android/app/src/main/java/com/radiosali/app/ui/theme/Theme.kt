package com.radiosali.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.radiosali.app.R

val VazirmatnFontFamily = FontFamily(
    Font(R.font.vazirmatn_regular, FontWeight.Normal),
    Font(R.font.vazirmatn_medium, FontWeight.Medium),
    Font(R.font.vazirmatn_semibold, FontWeight.SemiBold),
    Font(R.font.vazirmatn_bold, FontWeight.Bold),
    Font(R.font.vazirmatn_extrabold, FontWeight.ExtraBold)
)

object RadiosaliColors {
    val MintPrimary = Color(0xFF39C9AD)
    val MintDark = Color(0xFF28A88F)
    val TealSecondary = Color(0xFF54D5BD)
    val SoftMint = Color(0xFFE5F8F3)
    val PurpleAccent = Color(0xFF8171D9)
    val PurpleDark = Color(0xFF6858C8)
    val PurpleSoftDark = Color(0xFFB5A9F4)
    val LightPurple = Color(0xFFF0EDFC)

    val LightBg = Color(0xFFFFFFFF)
    val LightSecondaryBg = Color(0xFFF7F8FA)
    val LightPrimaryText = Color(0xFF22242B)
    val LightSecondaryText = Color(0xFF9297A3)
    val LightDivider = Color(0xFFEEEEF2)

    val DarkBg = Color(0xFF0B0D11)
    val DarkHeaderBg = Color(0xFF0F1218)
    val DarkSurface = Color(0xFF13161D)
    val DarkMiniPlayerBg = Color(0xFF161A23)
    val DarkSurfaceVariant = Color(0xFF1B202B)
    val DarkSurfaceHighest = Color(0xFF232833)
    val DarkPrimaryText = Color(0xFFF3F4F6)
    val DarkSecondaryText = Color(0xFF9CA3AF)
    val DarkDivider = Color(0xFF232833)
    val DarkCardBorder = Color(0x14FFFFFF) // ~8% white matching .dark .rs-card
}

@Immutable
data class RadiosaliPalette(
    val isDark: Boolean,
    val headerBg: Color,
    val miniPlayerBg: Color,
    val navBarBg: Color,
    val cardBg: Color,
    val cardBorder: Color,
    val cardShadow: Color,
    val inputBg: Color,
    val mintSoftBg: Color,
    val mintText: Color,
    val purpleSoftBg: Color,
    val purpleText: Color,
    val amberSoftBg: Color,
    val amberText: Color,
    val skySoftBg: Color,
    val skyText: Color,
    val artworkStart: Color,
    val artworkEnd: Color,
    val chipUnselectedBg: Color
)

private val LightPalette = RadiosaliPalette(
    isDark = false,
    headerBg = RadiosaliColors.LightBg,
    miniPlayerBg = RadiosaliColors.LightBg,
    navBarBg = RadiosaliColors.LightBg,
    cardBg = RadiosaliColors.LightBg,
    cardBorder = RadiosaliColors.LightDivider,
    cardShadow = Color(0x1422242B),
    inputBg = RadiosaliColors.LightSecondaryBg,
    mintSoftBg = RadiosaliColors.SoftMint,
    mintText = RadiosaliColors.MintDark,
    purpleSoftBg = RadiosaliColors.LightPurple,
    purpleText = RadiosaliColors.PurpleAccent,
    amberSoftBg = Color(0xFFFEF3C7),
    amberText = Color(0xFFD97706),
    skySoftBg = Color(0xFFE0F2FE),
    skyText = Color(0xFF0284C7),
    artworkStart = Color(0xFFE4E4E7),
    artworkEnd = Color(0xFFF4F4F5),
    chipUnselectedBg = RadiosaliColors.LightSecondaryBg
)

private val DarkPalette = RadiosaliPalette(
    isDark = true,
    headerBg = RadiosaliColors.DarkHeaderBg,
    miniPlayerBg = RadiosaliColors.DarkMiniPlayerBg,
    navBarBg = RadiosaliColors.DarkHeaderBg,
    cardBg = RadiosaliColors.DarkSurface,
    cardBorder = RadiosaliColors.DarkCardBorder,
    cardShadow = Color(0x52000000),
    inputBg = RadiosaliColors.DarkSurfaceVariant,
    mintSoftBg = RadiosaliColors.MintPrimary.copy(alpha = 0.16f),
    mintText = RadiosaliColors.TealSecondary,
    purpleSoftBg = RadiosaliColors.PurpleAccent.copy(alpha = 0.20f),
    purpleText = Color(0xFFA89CF0),
    amberSoftBg = Color(0xFFF59E0B).copy(alpha = 0.18f),
    amberText = Color(0xFFFCD34D),
    skySoftBg = Color(0xFF0EA5E9).copy(alpha = 0.18f),
    skyText = Color(0xFF7DD3FC),
    artworkStart = Color(0xFF1B202B),
    artworkEnd = Color(0xFF13161D),
    chipUnselectedBg = RadiosaliColors.DarkSurfaceVariant
)

private val LocalRadiosaliPalette = staticCompositionLocalOf { LightPalette }

val MaterialTheme.radiosali: RadiosaliPalette
    @Composable
    @ReadOnlyComposable
    get() = LocalRadiosaliPalette.current

private val RadiosaliTypography = Typography(
    displayLarge = TextStyle(fontFamily = VazirmatnFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 32.sp, lineHeight = 40.sp),
    displayMedium = TextStyle(fontFamily = VazirmatnFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 28.sp, lineHeight = 36.sp),
    displaySmall = TextStyle(fontFamily = VazirmatnFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 24.sp, lineHeight = 32.sp),
    headlineLarge = TextStyle(fontFamily = VazirmatnFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 22.sp, lineHeight = 30.sp),
    headlineMedium = TextStyle(fontFamily = VazirmatnFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, lineHeight = 28.sp),
    headlineSmall = TextStyle(fontFamily = VazirmatnFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 18.sp, lineHeight = 26.sp),
    titleLarge = TextStyle(fontFamily = VazirmatnFontFamily, fontWeight = FontWeight.ExtraBold, fontSize = 17.sp, lineHeight = 24.sp),
    titleMedium = TextStyle(fontFamily = VazirmatnFontFamily, fontWeight = FontWeight.Bold, fontSize = 15.sp, lineHeight = 22.sp),
    titleSmall = TextStyle(fontFamily = VazirmatnFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontFamily = VazirmatnFontFamily, fontWeight = FontWeight.Normal, fontSize = 15.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = VazirmatnFontFamily, fontWeight = FontWeight.Normal, fontSize = 13.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontFamily = VazirmatnFontFamily, fontWeight = FontWeight.Normal, fontSize = 11.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontFamily = VazirmatnFontFamily, fontWeight = FontWeight.Bold, fontSize = 13.sp, lineHeight = 18.sp),
    labelMedium = TextStyle(fontFamily = VazirmatnFontFamily, fontWeight = FontWeight.SemiBold, fontSize = 11.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontFamily = VazirmatnFontFamily, fontWeight = FontWeight.Medium, fontSize = 10.sp, lineHeight = 14.sp)
)

private val LightColors = lightColorScheme(
    primary = RadiosaliColors.MintPrimary,
    onPrimary = Color.White,
    primaryContainer = RadiosaliColors.SoftMint,
    onPrimaryContainer = RadiosaliColors.MintDark,
    secondary = RadiosaliColors.PurpleAccent,
    onSecondary = Color.White,
    secondaryContainer = RadiosaliColors.LightPurple,
    onSecondaryContainer = RadiosaliColors.PurpleDark,
    background = RadiosaliColors.LightSecondaryBg,
    onBackground = RadiosaliColors.LightPrimaryText,
    surface = RadiosaliColors.LightBg,
    onSurface = RadiosaliColors.LightPrimaryText,
    surfaceVariant = RadiosaliColors.LightSecondaryBg,
    onSurfaceVariant = RadiosaliColors.LightSecondaryText,
    surfaceContainerLowest = RadiosaliColors.LightBg,
    surfaceContainerLow = RadiosaliColors.LightBg,
    surfaceContainer = RadiosaliColors.LightBg,
    surfaceContainerHigh = RadiosaliColors.LightSecondaryBg,
    surfaceContainerHighest = RadiosaliColors.LightDivider,
    outline = Color(0xFFD5D7DF),
    outlineVariant = RadiosaliColors.LightDivider,
    error = Color(0xFFDC2626),
    onError = Color.White,
    scrim = Color(0x66000000)
)

private val DarkColors = darkColorScheme(
    primary = RadiosaliColors.MintPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF16332D),
    onPrimaryContainer = RadiosaliColors.TealSecondary,
    secondary = RadiosaliColors.PurpleAccent,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF24203C),
    onSecondaryContainer = RadiosaliColors.PurpleSoftDark,
    background = RadiosaliColors.DarkBg,
    onBackground = RadiosaliColors.DarkPrimaryText,
    surface = RadiosaliColors.DarkSurface,
    onSurface = RadiosaliColors.DarkPrimaryText,
    surfaceVariant = RadiosaliColors.DarkSurfaceVariant,
    onSurfaceVariant = RadiosaliColors.DarkSecondaryText,
    surfaceContainerLowest = RadiosaliColors.DarkBg,
    surfaceContainerLow = RadiosaliColors.DarkHeaderBg,
    surfaceContainer = RadiosaliColors.DarkSurface,
    surfaceContainerHigh = RadiosaliColors.DarkMiniPlayerBg,
    surfaceContainerHighest = RadiosaliColors.DarkSurfaceHighest,
    outline = Color(0xFF323846),
    outlineVariant = RadiosaliColors.DarkDivider,
    error = Color(0xFFF87171),
    onError = Color(0xFF1B0909),
    scrim = Color(0xB3000000)
)

private val RadiosaliShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun RadiosaliTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val palette = if (darkTheme) DarkPalette else LightPalette
    CompositionLocalProvider(LocalRadiosaliPalette provides palette) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = RadiosaliTypography,
            shapes = RadiosaliShapes,
            content = content
        )
    }
}
