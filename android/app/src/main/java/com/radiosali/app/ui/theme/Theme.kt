package com.radiosali.app.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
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
    val LightPurple = Color(0xFFF0EDFC)

    val LightBg = Color(0xFFFFFFFF)
    val LightSecondaryBg = Color(0xFFF7F8FA)
    val LightPrimaryText = Color(0xFF22242B)
    val LightSecondaryText = Color(0xFF9297A3)
    val LightDivider = Color(0xFFEEEEF2)

    val DarkBg = Color(0xFF0B0D11)
    val DarkSurface = Color(0xFF13161D)
    val DarkSurfaceVariant = Color(0xFF1B202B)
    val DarkPrimaryText = Color(0xFFF3F4F6)
    val DarkSecondaryText = Color(0xFF9CA3AF)
    val DarkDivider = Color(0xFF232833)
}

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
    outlineVariant = RadiosaliColors.LightDivider
)

private val DarkColors = darkColorScheme(
    primary = RadiosaliColors.MintPrimary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF16332D),
    onPrimaryContainer = RadiosaliColors.TealSecondary,
    secondary = RadiosaliColors.PurpleAccent,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF24203C),
    onSecondaryContainer = Color(0xFFB5A9F4),
    background = RadiosaliColors.DarkBg,
    onBackground = RadiosaliColors.DarkPrimaryText,
    surface = RadiosaliColors.DarkSurface,
    onSurface = RadiosaliColors.DarkPrimaryText,
    surfaceVariant = RadiosaliColors.DarkSurfaceVariant,
    onSurfaceVariant = RadiosaliColors.DarkSecondaryText,
    outlineVariant = RadiosaliColors.DarkDivider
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
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = RadiosaliTypography,
        shapes = RadiosaliShapes,
        content = content
    )
}
