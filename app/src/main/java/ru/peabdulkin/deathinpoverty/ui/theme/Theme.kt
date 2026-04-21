package ru.peabdulkin.deathinpoverty.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val DarkColorScheme = darkColorScheme(
    primary = DawnGold,
    secondary = Foam,
    tertiary = OceanBlue,
    background = DeepNight,
    surface = Color(0xFF10273E),
    surfaceContainerLow = Color(0xFF15314B),
    surfaceContainerLowest = Color(0xFF0A1A2A),
    onPrimary = DeepNight,
    onSecondary = DeepNight,
    onTertiary = Color.White,
    onBackground = Color.White,
    onSurface = Color.White,
    onSurfaceVariant = Color(0xFFB6C7D7),
)

private val LightColorScheme = lightColorScheme(
    primary = OceanBlue,
    secondary = DawnGold,
    tertiary = DeepNight,
    background = Mist,
    surface = Color.White,
    surfaceContainerLow = Color(0xFFEAF0F6),
    surfaceContainerLowest = Color(0xFFF7FAFD),
    onPrimary = Color.White,
    onSecondary = DeepNight,
    onTertiary = Color.White,
    onBackground = DeepNight,
    onSurface = DeepNight,
    onSurfaceVariant = Slate,
)

@Composable
fun DeathInPovertyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }

        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
