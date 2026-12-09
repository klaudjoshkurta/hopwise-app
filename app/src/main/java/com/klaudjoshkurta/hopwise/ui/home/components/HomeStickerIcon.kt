package com.klaudjoshkurta.hopwise.ui.home.components

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import androidx.annotation.DrawableRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin

/** A map icon with its size, so the map draws it at exactly that size. */
@Immutable
data class HomeStickerIcon(val painter: Painter, val size: DpSize)

/**
 * Turns image [res] into a sticker: a white border traced around its silhouette and a soft
 * shadow underneath. The image is drawn [iconSize] wide; the sticker adds a margin around it for
 * the border and shadow, so its centre stays the image's centre.
 */
@Composable
fun rememberHomeStickerIcon(
    @DrawableRes res: Int,
    iconSize: Dp,
    border: Dp,
    shadowBlur: Dp,
): HomeStickerIcon {
    val source: ImageBitmap = ImageBitmap.imageResource(res)
    val density = LocalDensity.current
    return remember(source, density, iconSize, border, shadowBlur) {
        val bitmap = with(density) {
            createSticker(
                source = source.asAndroidBitmap(),
                iconPx = iconSize.roundToPx(),
                borderPx = border.toPx(),
                shadowPx = shadowBlur.toPx(),
            )
        }
        val size = with(density) { DpSize(bitmap.width.toDp(), bitmap.height.toDp()) }
        HomeStickerIcon(BitmapPainter(bitmap.asImageBitmap()), size)
    }
}

private fun createSticker(source: Bitmap, iconPx: Int, borderPx: Float, shadowPx: Float): Bitmap {
    val icon = Bitmap.createScaledBitmap(source, iconPx, iconPx, true)
    val margin = ceil(borderPx + shadowPx * 2).toInt()
    val size = iconPx + margin * 2

    // The border: the silhouette in white, stamped in a ring around the original position.
    val outline = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    Canvas(outline).apply {
        val white = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = PorterDuffColorFilter(android.graphics.Color.WHITE, PorterDuff.Mode.SRC_IN)
        }
        repeat(OUTLINE_STEPS) { step ->
            val angle = 2 * PI * step / OUTLINE_STEPS
            drawBitmap(
                icon,
                margin + (cos(angle) * borderPx).toFloat(),
                margin + (sin(angle) * borderPx).toFloat(),
                white,
            )
        }
        drawBitmap(icon, margin.toFloat(), margin.toFloat(), white)
    }

    val sticker = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    Canvas(sticker).apply {
        // A blurred copy of the outline, nudged down, as the shadow.
        val shadowShape = outline.extractAlpha()
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(SHADOW_ALPHA, 0, 0, 0)
            maskFilter = BlurMaskFilter(shadowPx.coerceAtLeast(0.5f), BlurMaskFilter.Blur.NORMAL)
        }
        drawBitmap(shadowShape, 0f, shadowPx * SHADOW_DROP, shadowPaint)
        shadowShape.recycle()
        drawBitmap(outline, 0f, 0f, null)
        drawBitmap(icon, margin.toFloat(), margin.toFloat(), Paint(Paint.FILTER_BITMAP_FLAG))
    }
    outline.recycle()
    if (icon !== source) icon.recycle()
    return sticker
}

/** More steps give a smoother border; 32 is plenty for a few dp. */
private const val OUTLINE_STEPS = 32
private const val SHADOW_ALPHA = 70
/** How far down the shadow sits, as a share of its blur. */
private const val SHADOW_DROP = 0.6f
