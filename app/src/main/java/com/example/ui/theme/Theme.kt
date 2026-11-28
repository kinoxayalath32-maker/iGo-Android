package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.ui.i18n.AppLanguage
import com.example.ui.i18n.LocalAppLanguage
import com.example.ui.i18n.LocalAppStrings
import com.example.ui.i18n.stringsForLanguage

private val DarkColorScheme = darkColorScheme(
    primary = WhatsAppBrightGreen,
    onPrimary = Color(0xFF042F2E),
    primaryContainer = WhatsAppDarkGreen,
    onPrimaryContainer = WhatsAppMintBubble,
    secondary = WhatsAppTealGreen,
    onSecondary = Color.White,
    secondaryContainer = WhatsAppDarkGreen,
    onSecondaryContainer = WhatsAppMintBubble,
    tertiary = WhatsAppTealGreen,
    background = BackgroundDark,
    onBackground = TextPrimaryDark,
    surface = SurfaceDark,
    onSurface = TextPrimaryDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = TextSecondaryDark,
    outline = OutlineDark,
    error = Color(0xFFF87171),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFEE2E2)
)

private val LightColorScheme = lightColorScheme(
    primary = WhatsAppEmerald,
    onPrimary = Color.White,
    primaryContainer = WhatsAppMintBubble,
    onPrimaryContainer = WhatsAppOnMint,
    secondary = WhatsAppTealGreen,
    onSecondary = Color.White,
    secondaryContainer = WhatsAppMintBubble,
    onSecondaryContainer = WhatsAppOnMint,
    tertiary = WhatsAppDarkGreen,
    background = BackgroundLight,
    onBackground = TextPrimaryLight,
    surface = SurfaceLight,
    onSurface = TextPrimaryLight,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = TextSecondaryLight,
    outline = OutlineLight,
    error = NegativeRed,
    errorContainer = NegativeRedContainer,
    onErrorContainer = Color(0xFF7F1D1D)
)

val ShareBillShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ShareBillTheme(
    appLanguage: AppLanguage = AppLanguage.TH,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val strings = stringsForLanguage(appLanguage)
    val typography = appTypographyFor(appLanguage)

    CompositionLocalProvider(
        LocalAppLanguage provides appLanguage,
        LocalAppStrings provides strings
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = ShareBillShapes,
            content = content
        )
    }
}
