package com.klaudjoshkurta.hopwise.ui.common.components

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.klaudjoshkurta.hopwise.ui.marker.MarkerStickerIcon
import com.klaudjoshkurta.hopwise.ui.theme.HopwiseTheme
import com.klaudjoshkurta.hopwise.ui.theme.InkBlack
import com.klaudjoshkurta.hopwise.ui.theme.StickerGreen
import com.klaudjoshkurta.hopwise.ui.theme.StickerPink
import com.klaudjoshkurta.hopwise.ui.theme.StickerSkyBlue

/**
 * Shared design-system die-cut sticker icon used on map markers, place rows, chips, onboarding,
 * menu rows, and About headers.
 */
@Composable
fun HopwiseStickerIcon(
    icon: String,
    stickerColor: Color,
    iconSize: Dp,
    borderWidth: Dp,
    modifier: Modifier = Modifier,
    shadowBlur: Dp = 0.dp,
    strokeColor: Color = InkBlack,
) {
    MarkerStickerIcon(
        icon = icon,
        stickerColor = stickerColor,
        iconSize = iconSize,
        borderWidth = borderWidth,
        shadowBlur = shadowBlur,
        modifier = modifier,
        strokeColor = strokeColor,
    )
}

/** Die-cut sticker overload for any local Lucide vector drawable resource. */
@Composable
fun HopwiseStickerIcon(
    @DrawableRes iconRes: Int,
    stickerColor: Color,
    iconSize: Dp,
    borderWidth: Dp,
    modifier: Modifier = Modifier,
    shadowBlur: Dp = 0.dp,
    strokeColor: Color = InkBlack,
) {
    MarkerStickerIcon(
        iconRes = iconRes,
        stickerColor = stickerColor,
        iconSize = iconSize,
        borderWidth = borderWidth,
        shadowBlur = shadowBlur,
        modifier = modifier,
        strokeColor = strokeColor,
    )
}

@Preview(name = "Sticker Icons Light")
@Composable
private fun HopwiseStickerIconLightPreview() {
    HopwiseTheme(darkTheme = false) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(HopwiseTheme.spacing.md),
            modifier = Modifier.padding(HopwiseTheme.spacing.lg),
        ) {
            HopwiseStickerIcon("map-pin", StickerSkyBlue, 28.dp, 5.dp, shadowBlur = 2.dp)
            HopwiseStickerIcon("star", StickerGreen, 28.dp, 5.dp, shadowBlur = 2.dp)
            HopwiseStickerIcon("heart", StickerPink, 28.dp, 5.dp, shadowBlur = 2.dp)
        }
    }
}

@Preview(name = "Sticker Icons Dark")
@Composable
private fun HopwiseStickerIconDarkPreview() {
    HopwiseTheme(darkTheme = true) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(HopwiseTheme.spacing.md),
            modifier = Modifier.padding(HopwiseTheme.spacing.lg),
        ) {
            HopwiseStickerIcon("map-pin", StickerSkyBlue, 28.dp, 5.dp, shadowBlur = 2.dp)
            HopwiseStickerIcon("star", StickerGreen, 28.dp, 5.dp, shadowBlur = 2.dp)
            HopwiseStickerIcon("heart", StickerPink, 28.dp, 5.dp, shadowBlur = 2.dp)
        }
    }
}
