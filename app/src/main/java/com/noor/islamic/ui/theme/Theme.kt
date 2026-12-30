package com.noor.islamic.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

data class NoorExtraColors(
    val gold: Color,
    val goldSoft: Color,
    val tintSurface: Color,
    val border: Color,
    val heroStart: Color,
    val heroEnd: Color
)

private val LightExtraColors = NoorExtraColors(
    gold = GoldAccent,
    goldSoft = GoldSoftLight,
    tintSurface = EmeraldTintLight,
    border = BorderLight,
    heroStart = EmeraldSoft,
    heroEnd = EmeraldDeep
)

private val DarkExtraColors = NoorExtraColors(
    gold = GoldBright,
    goldSoft = GoldSoftDark,
    tintSurface = EmeraldTintDark,
    border = BorderDark,
    heroStart = Color(0xFF0E5A42),
    heroEnd = Color(0xFF083528)
)

val LocalNoorColors = staticCompositionLocalOf { LightExtraColors }

private val LightColorScheme = lightColorScheme(
    primary = EmeraldPrimary,
    onPrimary = Color.White,
    primaryContainer = EmeraldTintLight,
    onPrimaryContainer = EmeraldDeep,
    secondary = GoldAccent,
    onSecondary = Color(0xFF15251F),
    background = CreamBackground,
    onBackground = TextPrimaryLight,
    surface = SurfaceLight,
    onSurface = TextPrimaryLight,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = TextMutedLight,
    outline = BorderLight,
    error = ErrorLight
)

private val DarkColorScheme = darkColorScheme(
    primary = EmeraldLightPrimary,
    onPrimary = Color(0xFF06231A),
    primaryContainer = EmeraldTintDark,
    onPrimaryContainer = Color(0xFFD9F2E4),
    secondary = GoldBright,
    onSecondary = Color(0xFF15251F),
    background = NightBackground,
    onBackground = TextPrimaryDark,
    surface = SurfaceDark,
    onSurface = TextPrimaryDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = TextMutedDark,
    outline = BorderDark,
    error = ErrorDark
)

@Composable
fun NoorTheme(
    darkTheme: Boolean,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val extraColors = if (darkTheme) DarkExtraColors else LightExtraColors

    CompositionLocalProvider(
        LocalLayoutDirection provides LayoutDirection.Rtl,
        LocalNoorColors provides extraColors
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = NoorTypography,
            content = content
        )
    }
}
