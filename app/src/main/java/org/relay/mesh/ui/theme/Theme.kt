package org.relay.mesh.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val DarkColorScheme = darkColorScheme(
    primary = AccentCyan,
    onPrimary = CardOnyxBlack,
    primaryContainer = RelayNavyBlue,
    onPrimaryContainer = RelayBlueAccent,
    secondary = RelayBlueAccent,
    onSecondary = CardOnyxBlack,
    background = DarkBackgroundEnd,
    onBackground = TextPrimaryDark,
    surface = CardDarkBlue,
    onSurface = TextPrimaryDark,
    surfaceVariant = DarkBackgroundStart,
    onSurfaceVariant = TextSecondaryDark,
    error = EmergencyRed,
    errorContainer = EmergencyRedContainer,
    onError = TextPrimaryDark,
    onErrorContainer = EmergencyRedText
)

private val LightColorScheme = lightColorScheme(
    primary = RelayNavyBlue,
    onPrimary = CardLight,
    primaryContainer = RelayBluePrimary,
    onPrimaryContainer = CardLight,
    secondary = RelayBluePrimary,
    onSecondary = CardLight,
    background = SurfaceLight,
    onBackground = TextPrimaryLight,
    surface = CardLight,
    onSurface = TextPrimaryLight,
    surfaceVariant = SurfaceLight,
    onSurfaceVariant = TextSecondaryLight,
    error = EmergencyRed,
    errorContainer = EmergencyRedContainer,
    onError = CardLight,
    onErrorContainer = EmergencyRedText
)

@Composable
fun RelayTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = RelayNavyDark.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        content = content
    )
}
