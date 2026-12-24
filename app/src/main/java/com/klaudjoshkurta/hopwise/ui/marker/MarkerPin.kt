package com.klaudjoshkurta.hopwise.ui.marker

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.geometry.Offset
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.klaudjoshkurta.hopwise.R

// Existing drawables also keep the first row usable without a network connection.
private val localIcons = mapOf(
    "map-pin" to R.drawable.ic_location, "star" to R.drawable.ic_star,
    "heart" to R.drawable.ic_favorite_outline, "sun" to R.drawable.ic_sun,
    "moon" to R.drawable.ic_moon, "info" to R.drawable.ic_info,
)
internal val markerIcons = localIcons.keys.toList() + listOf(
    "coffee", "utensils", "pizza", "cake", "wine", "shopping-bag",
    "house", "building-2", "briefcase", "graduation-cap", "book-open", "landmark",
    "trees", "mountain", "waves", "flower-2", "tent", "camera",
    "bike", "car", "plane", "train-front", "sailboat", "square-parking",
    "hospital", "pill", "dumbbell", "music", "ticket", "paw-print",
)

@Composable
internal fun MarkerGlyph(icon: String, tint: Color, modifier: Modifier, onReady: ((Boolean) -> Unit)? = null) {
    val local = localIcons[icon]
    if (local != null || icon !in markerIcons) {
        Icon(painterResource(local ?: R.drawable.ic_location), null, modifier, tint)
        LaunchedEffect(icon) { onReady?.invoke(true) }
    } else {
        AsyncImage(
            model = "https://cdn.jsdelivr.net/npm/lucide-static@0.468.0/icons/$icon.svg",
            contentDescription = null,
            modifier = modifier,
            colorFilter = ColorFilter.tint(tint),
            placeholder = painterResource(R.drawable.ic_refresh),
            error = painterResource(if (onReady == null) R.drawable.ic_location else R.drawable.ic_cloud_off),
            onSuccess = { onReady?.invoke(true) },
            onError = { onReady?.invoke(false) },
        )
    }
}

@Composable
internal fun MarkerPin(name: String, icon: String, modifier: Modifier = Modifier) {
    val blue = Color(0xFF2469D3)
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Surface(color = Color.White, shape = RoundedCornerShape(12.dp), shadowElevation = 3.dp) {
            Text(name, Modifier.widthIn(max = 180.dp).padding(horizontal = 10.dp, vertical = 4.dp),
                color = Color(0xFF142039), style = MaterialTheme.typography.labelLarge,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Spacer(Modifier.height(5.dp))
        MarkerGlyph(icon, blue, Modifier.padding(4.dp).size(36.dp).stickerOutline())
    }
}

// Reuse the glyph's alpha mask so downloaded SVGs and local vectors get the same contour.
private fun Modifier.stickerOutline() = drawWithCache {
    val silhouette = obtainGraphicsLayer().apply { colorFilter = ColorFilter.tint(Color.White) }
    val radius = 2.5.dp.toPx()
    val offsets = List(24) { i ->
        val angle = 2 * PI * i / 24
        Offset(radius * cos(angle).toFloat(), radius * sin(angle).toFloat())
    }
    onDrawWithContent {
        silhouette.record { this@onDrawWithContent.drawContent() }
        offsets.forEach { offset ->
            translate(offset.x, offset.y) { drawLayer(silhouette) }
        }
        drawContent()
    }
}
