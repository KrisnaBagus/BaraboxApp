package com.barabox.app.core.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

private val BaraboxLightColorScheme = lightColorScheme(
    primary = EmberRed,
    onPrimary = PureWhite,
    primaryContainer = EmberRedContainer,
    onPrimaryContainer = EmberRedDark,
    secondary = FireOrange,
    onSecondary = CharcoalBlack,
    secondaryContainer = FireOrangeContainer,
    onSecondaryContainer = FireOrangeDark,
    tertiary = SuccessGreen,
    onTertiary = PureWhite,
    tertiaryContainer = SuccessGreenContainer,
    onTertiaryContainer = SuccessGreen,
    background = WarmCream,
    onBackground = CharcoalBlack,
    surface = PureWhite,
    onSurface = CharcoalBlack,
    surfaceVariant = SoftGray,
    onSurfaceVariant = MutedText,
    outline = WarmDivider,
    outlineVariant = SoftGray,
    error = ErrorRed,
    onError = PureWhite,
    errorContainer = ErrorRedContainer,
    onErrorContainer = ErrorRed
)

@Composable
fun BaraboxTheme(
    content: @Composable () -> Unit
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                @Suppress("DEPRECATION")
                window.statusBarColor = WarmCream.toArgb()
                WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = true
            }
        }
    }

    MaterialTheme(
        colorScheme = BaraboxLightColorScheme,
        typography = BaraboxTypography,
        shapes = BaraboxShapes,
        content = content
    )
}
