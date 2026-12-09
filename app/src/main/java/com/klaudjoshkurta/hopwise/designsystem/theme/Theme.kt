package com.klaudjoshkurta.hopwise.designsystem.theme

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

/*
 * Colours taken from the Hopwise bus illustration: sky-blue body, sunny-yellow stripe, cream
 * windows and black ink outlines, plus a coral accent for favourites.
 *
 *  - primary   blue:   buttons, links, selected states (deepened from the bus so text on white
 *                      stays readable)
 *  - secondary yellow: highlights and the map's stop clusters
 *  - tertiary  coral:  favourites (hearts, stars)
 *
 * Light mode keeps the background and every surface white; the container tones are faint warm
 * greys so cards, tracks and chips still read as separate without leaving the white look.
 */

private val InkBlack = Color(0xFF1C1B19)

private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF2F6FCB),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDCEBFB),
    onPrimaryContainer = Color(0xFF0E3260),
    secondary = Color(0xFFFFC53D),
    onSecondary = InkBlack,
    secondaryContainer = Color(0xFFFFF1C7),
    onSecondaryContainer = Color(0xFF3D2B00),
    tertiary = Color(0xFFE8604C),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFE1DB),
    onTertiaryContainer = Color(0xFF5C1408),
    error = Color(0xFFD93A2B),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD5),
    onErrorContainer = Color(0xFF410002),
    background = Color.White,
    onBackground = InkBlack,
    surface = Color.White,
    onSurface = InkBlack,
    surfaceVariant = Color(0xFFF1EEE7),
    onSurfaceVariant = Color(0xFF5F5A50),
    surfaceTint = Color.White,
    surfaceBright = Color.White,
    surfaceDim = Color(0xFFE9E6DF),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFCFBF8),
    surfaceContainer = Color(0xFFF8F6F1),
    surfaceContainerHigh = Color(0xFFF2EFE8),
    surfaceContainerHighest = Color(0xFFECE8DF),
    outline = Color(0xFF7A7569),
    outlineVariant = Color(0xFFE4DFD3),
    inverseSurface = Color(0xFF31302D),
    inverseOnSurface = Color(0xFFF4F1EA),
    inversePrimary = Color(0xFF9CC4F5),
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF9CC4F5),
    onPrimary = Color(0xFF0B2E57),
    primaryContainer = Color(0xFF1E4D8C),
    onPrimaryContainer = Color(0xFFDCEBFB),
    secondary = Color(0xFFFFC53D),
    onSecondary = InkBlack,
    secondaryContainer = Color(0xFF5A4300),
    onSecondaryContainer = Color(0xFFFFE6A3),
    tertiary = Color(0xFFFF8A75),
    onTertiary = Color(0xFF5C1408),
    tertiaryContainer = Color(0xFF7F2A1B),
    onTertiaryContainer = Color(0xFFFFDAD3),
    error = Color(0xFFFFB4A9),
    onError = Color(0xFF690003),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD5),
    background = Color(0xFF15171A),
    onBackground = Color(0xFFE8E6E1),
    surface = Color(0xFF15171A),
    onSurface = Color(0xFFE8E6E1),
    surfaceVariant = Color(0xFF2A2D33),
    onSurfaceVariant = Color(0xFFC4BFB4),
    surfaceTint = Color(0xFF15171A),
    surfaceBright = Color(0xFF3A3D43),
    surfaceDim = Color(0xFF15171A),
    surfaceContainerLowest = Color(0xFF101214),
    surfaceContainerLow = Color(0xFF1C1E22),
    surfaceContainer = Color(0xFF202328),
    surfaceContainerHigh = Color(0xFF2A2D33),
    surfaceContainerHighest = Color(0xFF35383E),
    outline = Color(0xFF8E897F),
    outlineVariant = Color(0xFF45423C),
    inverseSurface = Color(0xFFE8E6E1),
    inverseOnSurface = Color(0xFF31302D),
    inversePrimary = Color(0xFF2F6FCB),
)

/**
 * The app theme. Screens never read Material directly for colours; they use the wrapper
 * components in `designsystem.component`, so this file is the one place to swap in another
 * design system later.
 */
@Composable
fun HopwiseTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    // Dynamic color (Android 12+) is off by default so the brand colours stay consistent.
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }
    MaterialTheme(colorScheme = colorScheme, typography = HopwiseTypography, content = content)
}
