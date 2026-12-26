package com.boxremote.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.boxremote.app.R

object DovixColors {
    val Lime = Color(0xFFB6FF00)
    val Black = Color(0xFF000000)
    val White = Color(0xFFFFFFFF)
    val GridLine = Color(0x18000000) // faint black square grid over lime
    val MutedInk = Color(0xFF3A3A3A)
    val LimeMuted = Color(0xFF9DE000)
}

object DovixStyle {
    val BorderWidth = 3.dp
    val ShadowOffset = 5.dp
    val MinTouchTarget = 48.dp
}

val ArchivoBlackFont = FontFamily(
    Font(R.font.archivo_black_regular, FontWeight.Normal),
    Font(R.font.archivo_black_regular, FontWeight.Bold),
    Font(R.font.archivo_black_regular, FontWeight.Black),
)

val SpaceGroteskFont = FontFamily(
    Font(R.font.space_grotesk_regular, FontWeight.Normal),
    Font(R.font.space_grotesk_medium, FontWeight.Medium),
    Font(R.font.space_grotesk_bold, FontWeight.Bold),
)

private val DovixTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = ArchivoBlackFont,
        fontWeight = FontWeight.Normal,
        fontSize = 24.sp,
        lineHeight = 28.sp,
        color = DovixColors.Black,
    ),
    titleLarge = TextStyle(
        fontFamily = ArchivoBlackFont,
        fontWeight = FontWeight.Normal,
        fontSize = 18.sp,
        lineHeight = 22.sp,
        color = DovixColors.Black,
    ),
    titleMedium = TextStyle(
        fontFamily = ArchivoBlackFont,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 18.sp,
        color = DovixColors.Black,
    ),
    titleSmall = TextStyle(
        fontFamily = ArchivoBlackFont,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 16.sp,
        color = DovixColors.Black,
    ),
    labelLarge = TextStyle(
        fontFamily = ArchivoBlackFont,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 16.sp,
        letterSpacing = 0.5.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = SpaceGroteskFont,
        fontWeight = FontWeight.Bold,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = SpaceGroteskFont,
        fontWeight = FontWeight.Medium,
        fontSize = 10.sp,
        lineHeight = 13.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = SpaceGroteskFont,
        fontWeight = FontWeight.Medium,
        fontSize = 15.sp,
        lineHeight = 20.sp,
        color = DovixColors.Black,
    ),
    bodyMedium = TextStyle(
        fontFamily = SpaceGroteskFont,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
        color = DovixColors.Black,
    ),
    bodySmall = TextStyle(
        fontFamily = SpaceGroteskFont,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        color = DovixColors.Black,
    ),
)

private val DovixColorScheme = lightColorScheme(
    primary = DovixColors.Lime,
    onPrimary = DovixColors.Black,
    primaryContainer = DovixColors.Black,
    onPrimaryContainer = DovixColors.Lime,
    secondary = DovixColors.Black,
    onSecondary = DovixColors.Lime,
    secondaryContainer = DovixColors.White,
    onSecondaryContainer = DovixColors.Black,
    background = DovixColors.Lime,
    onBackground = DovixColors.Black,
    surface = DovixColors.White,
    onSurface = DovixColors.Black,
    surfaceVariant = DovixColors.White,
    onSurfaceVariant = DovixColors.Black,
    outline = DovixColors.Black,
    outlineVariant = DovixColors.Black,
    error = DovixColors.Black,
    onError = DovixColors.Lime,
)

@Composable
fun DovixRemoteTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = DovixColorScheme,
        typography = DovixTypography,
        content = content,
    )
}
