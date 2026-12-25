package com.klaudjoshkurta.hopwise.ui.theme

import androidx.compose.ui.graphics.Color

/*
 * Every color the app uses, in one place. [Theme.kt] maps these onto Material's light and dark
 * color schemes; screens read them through `MaterialTheme.colorScheme`, never directly.
 *
 * The palette pairs sky blue, warm sunny yellow, dark ink outlines, and a coral accent.
 *
 *  - primary   blue:   buttons, links, selected states, and scribble-checklist ink
 *  - secondary yellow: warm highlights and hero cards
 *  - tertiary  coral:  warm accents
 *
 * Light mode keeps the background and every surface white; the container tones are faint warm
 * greys so cards, tracks and chips still read as separate without leaving the white look.
 */

/** Dark ink used for sticker outlines and text on light/yellow surfaces. */
val InkBlack = Color(0xFF1C1B19)

/** Blue fill used for the live user location dot over the map. */
val UserLocationDotBlue = Color(0xFF1674ED)

/** Pastel sticker backing palette for map markers and starter chips. */
val StickerWhite = Color(0xFFFFFFFF)
val StickerSkyBlue = Color(0xFF75CCF4)
val StickerGreen = Color(0xFF8BE28B)
val StickerYellow = Color(0xFFFFDF73)
val StickerCoral = Color(0xFFFFA585)
val StickerPink = Color(0xFFFF8DB8)
val StickerPurple = Color(0xFFC4A5E5)
val StickerMint = Color(0xFF7AE0D0)
val StickerPeriwinkle = Color(0xFFA2B6F7)

// Light scheme
val LightPrimary = Color(0xFF2F6FCB)
val LightOnPrimary = Color.White
val LightPrimaryContainer = Color(0xFFDCEBFB)
val LightOnPrimaryContainer = Color(0xFF0E3260)
val LightSecondary = Color(0xFFFFC53D)
val LightOnSecondary = InkBlack
val LightSecondaryContainer = Color(0xFFFFF1C7)
val LightOnSecondaryContainer = Color(0xFF3D2B00)
val LightTertiary = Color(0xFFE8604C)
val LightOnTertiary = Color.White
val LightTertiaryContainer = Color(0xFFFFE1DB)
val LightOnTertiaryContainer = Color(0xFF5C1408)
val LightError = Color(0xFFD93A2B)
val LightOnError = Color.White
val LightErrorContainer = Color(0xFFFFDAD5)
val LightOnErrorContainer = Color(0xFF410002)
val LightBackground = Color.White
val LightOnBackground = InkBlack
val LightSurface = Color.White
val LightOnSurface = InkBlack
val LightSurfaceVariant = Color(0xFFF1EEE7)
val LightOnSurfaceVariant = Color(0xFF5F5A50)
val LightSurfaceTint = Color.White
val LightSurfaceBright = Color.White
val LightSurfaceDim = Color(0xFFE9E6DF)
val LightSurfaceContainerLowest = Color.White
val LightSurfaceContainerLow = Color(0xFFFCFBF8)
val LightSurfaceContainer = Color(0xFFF8F6F1)
val LightSurfaceContainerHigh = Color(0xFFF2EFE8)
val LightSurfaceContainerHighest = Color(0xFFECE8DF)
val LightOutline = Color(0xFF7A7569)
val LightOutlineVariant = Color(0xFFE4DFD3)
val LightInverseSurface = Color(0xFF31302D)
val LightInverseOnSurface = Color(0xFFF4F1EA)
val LightInversePrimary = Color(0xFF9CC4F5)

// Dark scheme
val DarkPrimary = Color(0xFF9CC4F5)
val DarkOnPrimary = Color(0xFF0B2E57)
val DarkPrimaryContainer = Color(0xFF1E4D8C)
val DarkOnPrimaryContainer = Color(0xFFDCEBFB)
val DarkSecondary = Color(0xFFFFC53D)
val DarkOnSecondary = InkBlack
val DarkSecondaryContainer = Color(0xFF5A4300)
val DarkOnSecondaryContainer = Color(0xFFFFE6A3)
val DarkTertiary = Color(0xFFFF8A75)
val DarkOnTertiary = Color(0xFF5C1408)
val DarkTertiaryContainer = Color(0xFF7F2A1B)
val DarkOnTertiaryContainer = Color(0xFFFFDAD3)
val DarkError = Color(0xFFFFB4A9)
val DarkOnError = Color(0xFF690003)
val DarkErrorContainer = Color(0xFF93000A)
val DarkOnErrorContainer = Color(0xFFFFDAD5)
val DarkBackground = Color(0xFF15171A)
val DarkOnBackground = Color(0xFFE8E6E1)
val DarkSurface = Color(0xFF15171A)
val DarkOnSurface = Color(0xFFE8E6E1)
val DarkSurfaceVariant = Color(0xFF2A2D33)
val DarkOnSurfaceVariant = Color(0xFFC4BFB4)
val DarkSurfaceTint = Color(0xFF15171A)
val DarkSurfaceBright = Color(0xFF3A3D43)
val DarkSurfaceDim = Color(0xFF15171A)
val DarkSurfaceContainerLowest = Color(0xFF101214)
val DarkSurfaceContainerLow = Color(0xFF1C1E22)
val DarkSurfaceContainer = Color(0xFF202328)
val DarkSurfaceContainerHigh = Color(0xFF2A2D33)
val DarkSurfaceContainerHighest = Color(0xFF35383E)
val DarkOutline = Color(0xFF8E897F)
val DarkOutlineVariant = Color(0xFF45423C)
val DarkInverseSurface = Color(0xFFE8E6E1)
val DarkInverseOnSurface = Color(0xFF31302D)
val DarkInversePrimary = Color(0xFF2F6FCB)
