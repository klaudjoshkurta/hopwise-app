package com.klaudjoshkurta.hopwise.ui.marker

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Paint
import android.util.LruCache
import androidx.annotation.DrawableRes
import androidx.appcompat.content.res.AppCompatResources
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.core.graphics.createBitmap
import coil3.SingletonImageLoader
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.ui.theme.InkBlack
import kotlin.math.ceil
import kotlin.math.roundToInt
import kotlin.math.sqrt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
internal fun MarkerGlyph(icon: String, tint: Color, modifier: Modifier, onReady: ((Boolean) -> Unit)? = null) {
    val local = localMarkerIcons[icon]
    if (local != null || icon !in markerIcons) {
        Icon(painterResource(local ?: R.drawable.ic_marker_map_pin), null, modifier, tint)
        LaunchedEffect(icon) { onReady?.invoke(true) }
    } else {
        AsyncImage(
            model = lucideIconUrl(icon),
            contentDescription = null,
            modifier = modifier,
            colorFilter = ColorFilter.tint(tint),
            placeholder = painterResource(R.drawable.ic_refresh),
            error = painterResource(if (onReady == null) R.drawable.ic_marker_map_pin else R.drawable.ic_cloud_off),
            onSuccess = { onReady?.invoke(true) },
            onError = { onReady?.invoke(false) },
        )
    }
}

/**
 * Renders [icon] as a die-cut sticker: a solid [stickerColor] backing hugging the icon's outer
 * silhouette and filling enclosed interiors, with the dark outlined icon drawn cleanly on top.
 */
@Composable
internal fun MarkerStickerIcon(
    icon: String,
    stickerColor: Color,
    iconSize: Dp,
    borderWidth: Dp,
    shadowBlur: Dp = 0.dp,
    modifier: Modifier = Modifier,
    strokeColor: Color = InkBlack,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val iconPx = with(density) { iconSize.roundToPx().coerceAtLeast(1) }
    val borderPx = with(density) { borderWidth.toPx().coerceAtLeast(1f) }
    val shadowPx = with(density) { shadowBlur.toPx().coerceAtLeast(0f) }
    val marginPx = stickerMarginPx(borderPx, shadowPx)
    val canvasDp = with(density) { (iconPx + marginPx * 2).toDp() }

    val localRes = localMarkerIcons[icon] ?: if (icon !in markerIcons) R.drawable.ic_marker_map_pin else null
    val cacheKey = StickerCacheKey(
        icon = if (localRes != null && icon !in localMarkerIcons) "map-pin" else icon,
        iconPx = iconPx,
        borderPx = borderPx.roundToInt(),
        shadowPx = shadowPx.roundToInt(),
    )

    val layers: StickerLayers? = if (localRes != null) {
        remember(cacheKey, localRes) {
            stickerCache.get(cacheKey) ?: renderLocalIconBitmap(context, localRes, iconPx)
                ?.let { buildStickerLayers(it, borderPx, shadowPx) }
                ?.also { stickerCache.put(cacheKey, it) }
        }
    } else {
        val loaded by produceState(initialValue = stickerCache.get(cacheKey), key1 = cacheKey) {
            if (value != null) return@produceState
            val source = loadRemoteIconBitmap(context, icon, iconPx)
                ?: renderLocalIconBitmap(context, R.drawable.ic_marker_map_pin, iconPx)
                ?: return@produceState
            val built = withContext(Dispatchers.Default) {
                buildStickerLayers(source, borderPx, shadowPx)
            }
            stickerCache.put(cacheKey, built)
            value = built
        }
        loaded
    }

    StickerCanvas(
        layers = layers,
        canvasDp = canvasDp,
        stickerColor = stickerColor,
        strokeColor = strokeColor,
        modifier = modifier,
    )
}

/**
 * Renders a local drawable [iconRes] as a die-cut sticker using the same outline-dilation renderer
 * as map markers.
 */
@Composable
internal fun MarkerStickerIcon(
    @DrawableRes iconRes: Int,
    stickerColor: Color,
    iconSize: Dp,
    borderWidth: Dp,
    shadowBlur: Dp = 0.dp,
    modifier: Modifier = Modifier,
    strokeColor: Color = InkBlack,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val iconPx = with(density) { iconSize.roundToPx().coerceAtLeast(1) }
    val borderPx = with(density) { borderWidth.toPx().coerceAtLeast(1f) }
    val shadowPx = with(density) { shadowBlur.toPx().coerceAtLeast(0f) }
    val marginPx = stickerMarginPx(borderPx, shadowPx)
    val canvasDp = with(density) { (iconPx + marginPx * 2).toDp() }

    val cacheKey = StickerCacheKey(
        icon = "res:$iconRes",
        iconPx = iconPx,
        borderPx = borderPx.roundToInt(),
        shadowPx = shadowPx.roundToInt(),
    )

    val layers: StickerLayers? = remember(cacheKey, iconRes) {
        stickerCache.get(cacheKey) ?: renderLocalIconBitmap(context, iconRes, iconPx)
            ?.let { buildStickerLayers(it, borderPx, shadowPx) }
            ?.also { stickerCache.put(cacheKey, it) }
    }

    StickerCanvas(
        layers = layers,
        canvasDp = canvasDp,
        stickerColor = stickerColor,
        strokeColor = strokeColor,
        modifier = modifier,
    )
}

@Composable
private fun StickerCanvas(
    layers: StickerLayers?,
    canvasDp: Dp,
    stickerColor: Color,
    strokeColor: Color,
    modifier: Modifier = Modifier,
) {
    Canvas(modifier.size(canvasDp)) {
        val ready = layers ?: return@Canvas
        ready.shadow?.let { drawImage(it) }
        drawImage(ready.mask, colorFilter = ColorFilter.tint(stickerColor))
        drawImage(
            image = ready.icon,
            dstOffset = IntOffset(ready.offsetPx, ready.offsetPx),
            colorFilter = ColorFilter.tint(strokeColor),
        )
    }
}

private data class StickerCacheKey(
    val icon: String,
    val iconPx: Int,
    val borderPx: Int,
    val shadowPx: Int,
)

@Immutable
private data class StickerLayers(
    val mask: ImageBitmap,
    val icon: ImageBitmap,
    val shadow: ImageBitmap?,
    val offsetPx: Int,
)

private val stickerCache = LruCache<StickerCacheKey, StickerLayers>(64)

private fun stickerMarginPx(borderPx: Float, shadowPx: Float): Int =
    ceil(borderPx + shadowPx * 2f + 2f).toInt()

private fun renderLocalIconBitmap(context: Context, @DrawableRes resId: Int, iconPx: Int): Bitmap? {
    val drawable = AppCompatResources.getDrawable(context, resId)?.mutate() ?: return null
    drawable.setTintList(null)
    drawable.setTint(android.graphics.Color.WHITE)
    drawable.setBounds(0, 0, iconPx, iconPx)
    val bitmap = createBitmap(iconPx, iconPx)
    drawable.draw(Canvas(bitmap))
    return bitmap
}

private suspend fun loadRemoteIconBitmap(context: Context, icon: String, iconPx: Int): Bitmap? {
    val request = ImageRequest.Builder(context)
        .data(lucideIconUrl(icon))
        .size(iconPx, iconPx)
        .allowHardware(false)
        .build()
    val result = SingletonImageLoader.get(context).execute(request) as? SuccessResult ?: return null
    return result.image.toBitmap(iconPx, iconPx, Bitmap.Config.ARGB_8888)
}

/**
 * Builds the sticker silhouette from [iconBitmap]'s alpha channel using an exact 2D Euclidean
 * distance transform (for a smooth rounded outer contour) followed by an exterior flood-fill (so
 * enclosed icon interiors fill solidly with the sticker color).
 */
private fun buildStickerLayers(
    iconBitmap: Bitmap,
    borderPx: Float,
    shadowPx: Float,
): StickerLayers {
    val iconPx = iconBitmap.width
    val margin = stickerMarginPx(borderPx, shadowPx)
    val size = iconPx + margin * 2
    val total = size * size
    val inf = maxOf(1_000_000f, total * 4f)

    val srcPixels = IntArray(iconPx * iconPx)
    iconBitmap.getPixels(srcPixels, 0, iconPx, 0, 0, iconPx, iconPx)

    val grid = FloatArray(total) { inf }
    for (y in 0 until iconPx) {
        val srcRow = y * iconPx
        val dstRow = (y + margin) * size + margin
        for (x in 0 until iconPx) {
            if ((srcPixels[srcRow + x] ushr 24) >= STROKE_ALPHA_THRESHOLD) {
                grid[dstRow + x] = 0f
            }
        }
    }

    val distSq = computeEdt2d(grid, size, size)
    val borderSq = borderPx * borderPx

    // Flood-fill outside the dilated shape from all four edges; unvisited pixels are enclosed holes.
    val exterior = BooleanArray(total)
    val queue = IntArray(total)
    var head = 0
    var tail = 0
    fun enqueueIfExterior(idx: Int) {
        if (!exterior[idx] && distSq[idx] > borderSq) {
            exterior[idx] = true
            queue[tail++] = idx
        }
    }
    for (x in 0 until size) {
        enqueueIfExterior(x)
        enqueueIfExterior((size - 1) * size + x)
    }
    for (y in 1 until size - 1) {
        enqueueIfExterior(y * size)
        enqueueIfExterior(y * size + size - 1)
    }
    while (head < tail) {
        val idx = queue[head++]
        val x = idx % size
        val y = idx / size
        if (x > 0) enqueueIfExterior(idx - 1)
        if (x + 1 < size) enqueueIfExterior(idx + 1)
        if (y > 0) enqueueIfExterior(idx - size)
        if (y + 1 < size) enqueueIfExterior(idx + size)
    }

    val maskPixels = IntArray(total)
    val outerLimit = borderPx + 1f
    val outerLimitSq = outerLimit * outerLimit
    for (i in 0 until total) {
        if (!exterior[i]) {
            maskPixels[i] = android.graphics.Color.WHITE
        } else if (distSq[i] < outerLimitSq) {
            val alpha = ((outerLimit - sqrt(distSq[i])).coerceIn(0f, 1f) * 255f).roundToInt()
            if (alpha > 0) {
                maskPixels[i] = (alpha shl 24) or 0x00FFFFFF
            }
        }
    }

    val maskBitmap = Bitmap.createBitmap(maskPixels, size, size, Bitmap.Config.ARGB_8888)
    val shadowBitmap = if (shadowPx > 0f) {
        val alpha = maskBitmap.extractAlpha()
        val shadow = createBitmap(size, size)
        Canvas(shadow).apply {
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.argb(SHADOW_ALPHA, 0, 0, 0)
                maskFilter = BlurMaskFilter(shadowPx.coerceAtLeast(0.5f), BlurMaskFilter.Blur.NORMAL)
            }
            drawBitmap(alpha, 0f, shadowPx * SHADOW_DROP, paint)
        }
        alpha.recycle()
        shadow
    } else {
        null
    }

    return StickerLayers(
        mask = maskBitmap.asImageBitmap(),
        icon = iconBitmap.asImageBitmap(),
        shadow = shadowBitmap?.asImageBitmap(),
        offsetPx = margin,
    )
}

/** Felzenszwalb & Huttenlocher exact 2D squared Euclidean distance transform in O(w * h). */
private fun computeEdt2d(grid: FloatArray, width: Int, height: Int): FloatArray {
    val maxDim = maxOf(width, height)
    val f = FloatArray(maxDim)
    val d = FloatArray(maxDim)
    val v = IntArray(maxDim)
    val z = FloatArray(maxDim + 1)

    val temp = FloatArray(width * height)
    for (y in 0 until height) {
        val row = y * width
        for (x in 0 until width) f[x] = grid[row + x]
        edt1d(f, d, v, z, width)
        for (x in 0 until width) temp[row + x] = d[x]
    }

    val result = FloatArray(width * height)
    for (x in 0 until width) {
        for (y in 0 until height) f[y] = temp[y * width + x]
        edt1d(f, d, v, z, height)
        for (y in 0 until height) result[y * width + x] = d[y]
    }
    return result
}

private fun edt1d(
    f: FloatArray,
    d: FloatArray,
    v: IntArray,
    z: FloatArray,
    n: Int,
) {
    var k = 0
    v[0] = 0
    z[0] = Float.NEGATIVE_INFINITY
    z[1] = Float.POSITIVE_INFINITY
    for (q in 1 until n) {
        var s: Float
        while (true) {
            val r = v[k]
            s = ((f[q] + q * q) - (f[r] + r * r)) / (2f * (q - r))
            if (s <= z[k]) {
                k--
            } else {
                break
            }
        }
        k++
        v[k] = q
        z[k] = s
        z[k + 1] = Float.POSITIVE_INFINITY
    }
    k = 0
    for (q in 0 until n) {
        while (z[k + 1] < q) k++
        val dx = q - v[k]
        d[q] = dx * dx + f[v[k]]
    }
}

private const val STROKE_ALPHA_THRESHOLD = 96
private const val SHADOW_ALPHA = 50
private const val SHADOW_DROP = 0.55f
