package com.klaudjoshkurta.hopwise.ui.marker

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.toArgb
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.ui.theme.StickerCoral
import com.klaudjoshkurta.hopwise.ui.theme.StickerGreen
import com.klaudjoshkurta.hopwise.ui.theme.StickerMint
import com.klaudjoshkurta.hopwise.ui.theme.StickerPeriwinkle
import com.klaudjoshkurta.hopwise.ui.theme.StickerPink
import com.klaudjoshkurta.hopwise.ui.theme.StickerPurple
import com.klaudjoshkurta.hopwise.ui.theme.StickerSkyBlue
import com.klaudjoshkurta.hopwise.ui.theme.StickerWhite
import com.klaudjoshkurta.hopwise.ui.theme.StickerYellow

internal data class MarkerColorOption(
    val argb: Int,
    @param:StringRes val labelRes: Int,
)

internal val markerColors = listOf(
    MarkerColorOption(StickerWhite.toArgb(), R.string.marker_color_white),
    MarkerColorOption(StickerSkyBlue.toArgb(), R.string.marker_color_blue),
    MarkerColorOption(StickerGreen.toArgb(), R.string.marker_color_green),
    MarkerColorOption(StickerYellow.toArgb(), R.string.marker_color_yellow),
    MarkerColorOption(StickerCoral.toArgb(), R.string.marker_color_coral),
    MarkerColorOption(StickerPink.toArgb(), R.string.marker_color_pink),
    MarkerColorOption(StickerPurple.toArgb(), R.string.marker_color_purple),
    MarkerColorOption(StickerMint.toArgb(), R.string.marker_color_mint),
    MarkerColorOption(StickerPeriwinkle.toArgb(), R.string.marker_color_indigo),
)

// All local icons are Lucide outlined vectors so the first row works offline and matches the remote set.
internal val localMarkerIcons = mapOf(
    "map-pin" to R.drawable.ic_marker_map_pin,
    "star" to R.drawable.ic_marker_star,
    "heart" to R.drawable.ic_marker_heart,
    "sun" to R.drawable.ic_sun,
    "moon" to R.drawable.ic_moon,
    "info" to R.drawable.ic_info,
)

internal val markerIcons = localMarkerIcons.keys.toList() + listOf(
    "coffee", "utensils", "pizza", "cake", "wine", "shopping-bag",
    "house", "building-2", "briefcase", "graduation-cap", "book-open", "landmark",
    "trees", "mountain", "waves", "flower-2", "tent", "camera",
    "bike", "car", "plane", "train-front", "sailboat", "square-parking",
    "hospital", "pill", "dumbbell", "music", "ticket", "paw-print",
)

internal fun lucideIconUrl(icon: String): String =
    "https://cdn.jsdelivr.net/npm/lucide-static@0.468.0/icons/$icon.svg"
