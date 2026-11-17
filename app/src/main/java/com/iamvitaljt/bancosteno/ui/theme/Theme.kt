package com.iamvitaljt.bancosteno.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

object ColorPaletteDaltonico {
    val PrimaryBlue = Color(0xFF0072B2)     // Azul fuerte
    val SafetyOrange = Color(0xFFE69F00)    // Naranja claro
    val SkyBlue = Color(0xFF56B4E9)         // Celeste
    val BluishGreen = Color(0xFF009E73)     // Verde azulado seguro
    val Yellow = Color(0xFFF0E442)          // Amarillo claro
    val Vermilion = Color(0xFFD55E00)       // Anaranjado rojizo
    val ReddishPurple = Color(0xFFCC79A7)   // Rosado/Morado claro
}

val DaltonicCategoryColors = listOf(
    ColorPaletteDaltonico.PrimaryBlue,
    ColorPaletteDaltonico.SafetyOrange,
    ColorPaletteDaltonico.SkyBlue,
    ColorPaletteDaltonico.BluishGreen,
    ColorPaletteDaltonico.Yellow,
    ColorPaletteDaltonico.Vermilion,
    ColorPaletteDaltonico.ReddishPurple
)

val AvailableAppColors = listOf(
    0xFF0092A8L, // Cian original de la aplicación (preseleccionado)
    0xFF00897BL, // Verde esmeralda suave
    0xFFE67E22L, // Naranja equilibrado
    0xFFE5533DL, // Rojo coral suave
    0xFF8E44ADL, // Morado amatista
    0xFFE84393L, // Rosa equilibrado
    0xFF5C6BC0L, // Azul índigo suave
    0xFF7CB342L, // Verde lima
    0xFFD35400L, // Naranja cálido
    0xFF009688L, // Verde azulado
    0xFF2980B9L, // Azul mar
    0xFF9B59B6L  // Violeta suave
)

val LocalAppPrimaryColor = compositionLocalOf { Color(0xFF0092A8) }
val LocalColorblindMode = compositionLocalOf { false }

private val DarkColorScheme = darkColorScheme(
    primary = Purple80,
    secondary = PurpleGrey80,
    tertiary = Pink80
)

private val LightColorScheme = lightColorScheme(
    primary = Purple40,
    secondary = PurpleGrey40,
    tertiary = Pink40
)

@Composable
fun BancostenoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    isAmoled: Boolean = false,
    dynamicColor: Boolean = false,
    appPrimaryColor: Long = 0xFF0092A8L,
    colorblindMode: Boolean = false,
    content: @Composable () -> Unit
) {
    val isEffectiveDark = darkTheme || isAmoled
    val primaryColor = Color(appPrimaryColor)
    val baseScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (isEffectiveDark) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        isEffectiveDark -> DarkColorScheme
        else -> LightColorScheme
    }

    val daltonicBg = Color(0xFFF4F6F8)
    val normalBg = when {
        isAmoled -> Color.Black
        isEffectiveDark -> baseScheme.background
        else -> Color(0xFFF7EEDD)
    }
    val appBg = if (colorblindMode && !isEffectiveDark) daltonicBg else normalBg
    val surfaceColor = if (isAmoled) Color.Black else appBg
    val surfaceVariantColor = if (isAmoled) Color(0xFF141414) else baseScheme.surfaceVariant

    val primaryContainerColor = if (isEffectiveDark) {
        primaryColor.copy(alpha = 0.32f)
    } else {
        primaryColor.copy(alpha = 0.18f)
    }
    val onPrimaryContainerColor = if (isEffectiveDark) Color.White else Color(0xFF1A1A1A)

    val customScheme = baseScheme.copy(
        primary = primaryColor,
        primaryContainer = primaryContainerColor,
        onPrimary = Color.White,
        onPrimaryContainer = onPrimaryContainerColor,
        background = appBg,
        surface = surfaceColor,
        surfaceVariant = surfaceVariantColor,
        onBackground = if (isEffectiveDark) Color.White else Color(0xFF1C1B1F),
        onSurface = if (isEffectiveDark) Color.White else Color(0xFF1C1B1F),
        onSurfaceVariant = if (isEffectiveDark) Color(0xFFCCCCCC) else Color(0xFF49454F),
        outline = if (isAmoled) Color(0xFF2E2E2E) else baseScheme.outline,
        outlineVariant = if (isAmoled) Color(0xFF1E1E1E) else baseScheme.outlineVariant
    )

    MaterialTheme(
        colorScheme = customScheme,
        typography = Typography
    ) {
        CompositionLocalProvider(
            LocalAppPrimaryColor provides primaryColor,
            LocalColorblindMode provides colorblindMode
        ) {
            content()
        }
    }
}
