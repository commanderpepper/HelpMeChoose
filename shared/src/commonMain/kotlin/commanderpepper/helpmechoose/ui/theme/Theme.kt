package commanderpepper.helpmechoose.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

// The surface container, outline variant and inverse roles aren't in the palette, so they're
// blended from its neutrals instead of falling back to Material's purple-tinted defaults.

internal val LightColors: ColorScheme = lightColorScheme(
    primary = Primary,
    onPrimary = OnPrimary,
    primaryContainer = PrimaryContainer,
    onPrimaryContainer = OnPrimaryContainer,
    inversePrimary = PrimaryDark,
    secondary = Secondary,
    onSecondary = OnSecondary,
    secondaryContainer = SecondaryContainer,
    onSecondaryContainer = OnSecondaryContainer,
    tertiary = Tertiary,
    onTertiary = OnTertiary,
    tertiaryContainer = TertiaryContainer,
    onTertiaryContainer = OnTertiaryContainer,
    error = Error,
    onError = OnError,
    errorContainer = ErrorContainer,
    onErrorContainer = OnErrorContainer,
    background = Background,
    onBackground = OnBackground,
    surface = Surface,
    onSurface = OnSurface,
    surfaceVariant = SurfaceVariant,
    onSurfaceVariant = OnSurfaceVariant,
    surfaceTint = Primary,
    inverseSurface = OnSurface,
    inverseOnSurface = lerp(Surface, SurfaceVariant, 0.3f),
    outline = Outline,
    outlineVariant = lerp(SurfaceVariant, Outline, 0.4f),
    scrim = Color.Black,
    surfaceBright = Surface,
    surfaceDim = lerp(Surface, SurfaceVariant, 0.9f),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = lerp(Surface, SurfaceVariant, 0.25f),
    surfaceContainer = lerp(Surface, SurfaceVariant, 0.45f),
    surfaceContainerHigh = lerp(Surface, SurfaceVariant, 0.65f),
    surfaceContainerHighest = lerp(Surface, SurfaceVariant, 0.85f)
)

internal val DarkColors: ColorScheme = darkColorScheme(
    primary = PrimaryDark,
    onPrimary = OnPrimaryDark,
    primaryContainer = PrimaryContainerDark,
    onPrimaryContainer = OnPrimaryContainerDark,
    inversePrimary = Primary,
    secondary = SecondaryDark,
    onSecondary = OnSecondaryDark,
    secondaryContainer = SecondaryContainerDark,
    onSecondaryContainer = OnSecondaryContainerDark,
    tertiary = TertiaryDark,
    onTertiary = OnTertiaryDark,
    tertiaryContainer = TertiaryContainerDark,
    onTertiaryContainer = OnTertiaryContainerDark,
    error = ErrorDark,
    onError = OnErrorDark,
    errorContainer = ErrorContainerDark,
    onErrorContainer = OnErrorContainerDark,
    background = BackgroundDark,
    onBackground = OnBackgroundDark,
    surface = SurfaceDark,
    onSurface = OnSurfaceDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = OnSurfaceVariantDark,
    surfaceTint = PrimaryDark,
    inverseSurface = OnSurfaceDark,
    inverseOnSurface = SurfaceDark,
    outline = OutlineDark,
    outlineVariant = SurfaceVariantDark,
    scrim = Color.Black,
    surfaceBright = lerp(SurfaceDark, SurfaceVariantDark, 0.35f),
    surfaceDim = SurfaceDark,
    surfaceContainerLowest = lerp(SurfaceDark, Color.Black, 0.25f),
    surfaceContainerLow = lerp(SurfaceDark, SurfaceVariantDark, 0.08f),
    surfaceContainer = lerp(SurfaceDark, SurfaceVariantDark, 0.14f),
    surfaceContainerHigh = lerp(SurfaceDark, SurfaceVariantDark, 0.22f),
    surfaceContainerHighest = lerp(SurfaceDark, SurfaceVariantDark, 0.30f)
)

/**
 * The device's own colour scheme, if it has one: Material You on Android 12 and later. Null where
 * there isn't one (older Android, desktop), and the app's palette is used instead.
 */
@Composable
internal expect fun deviceColorScheme(darkTheme: Boolean): ColorScheme?

/** The app's theme: follows the device's light or dark mode, and its colours where it has them. */
@Composable
fun HMCTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = deviceColorScheme(darkTheme) ?: if (darkTheme) DarkColors else LightColors,
        content = content
    )
}
