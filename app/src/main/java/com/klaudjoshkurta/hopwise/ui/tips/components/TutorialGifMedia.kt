package com.klaudjoshkurta.hopwise.ui.tips.components

import android.graphics.BitmapFactory
import android.os.Build
import androidx.annotation.DrawableRes
import androidx.annotation.RawRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil3.ImageLoader
import coil3.compose.AsyncImage
import coil3.gif.AnimatedImageDecoder
import coil3.gif.GifDecoder
import coil3.request.ImageRequest
import com.klaudjoshkurta.hopwise.R
import com.klaudjoshkurta.hopwise.ui.theme.HopwiseTheme
import com.klaudjoshkurta.hopwise.ui.tips.TipAccent

/**
 * Remembers a Coil [ImageLoader] configured with animated GIF decoding on every supported API
 * level ([AnimatedImageDecoder] on API 28+, [GifDecoder] on API 26–27).
 */
@Composable
fun rememberTutorialGifImageLoader(): ImageLoader {
    val context = LocalContext.current
    return remember(context) {
        ImageLoader.Builder(context)
            .components {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    add(AnimatedImageDecoder.Factory())
                } else {
                    add(GifDecoder.Factory())
                }
            }
            .build()
    }
}

/**
 * Displays a looping tutorial GIF from `res/raw` inside a bordered 9:8 rounded frame matching
 * the recorded app viewports.
 * In Compose Previews, renders the first frame synchronously so layouts can be inspected visually.
 */
@Composable
fun TutorialGifMedia(
    @RawRes gifRes: Int,
    contentDescription: String,
    accent: TipAccent,
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.extraLarge,
    imageLoader: ImageLoader = rememberTutorialGifImageLoader(),
) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val isPreview = LocalInspectionMode.current
    val containerColor = accent.containerColor()

    Surface(
        shape = shape,
        color = containerColor,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(9f / 8f),
    ) {
        if (isPreview) {
            val firstFrame = remember(gifRes, resources) {
                runCatching {
                    resources.openRawResource(gifRes).use { stream ->
                        BitmapFactory.decodeStream(stream)?.asImageBitmap()
                    }
                }.getOrNull()
            }
            if (firstFrame != null) {
                Image(
                    bitmap = firstFrame,
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(R.drawable.ic_lightbulb),
                        contentDescription = contentDescription,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(40.dp),
                    )
                }
            }
        } else {
            val request = remember(context, gifRes) {
                ImageRequest.Builder(context)
                    .data(gifRes)
                    .build()
            }
            AsyncImage(
                model = request,
                imageLoader = imageLoader,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

/** Compact tinted category pill (e.g., "01 · Map") used on tutorial slides and Tips & Tricks cards. */
@Composable
fun TutorialBadgePill(
    text: String,
    @DrawableRes icon: Int,
    accent: TipAccent,
    modifier: Modifier = Modifier,
) {
    val container = accent.containerColor()
    val content = accent.contentColor()
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .background(container, CircleShape)
            .padding(horizontal = 10.dp, vertical = 5.dp),
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = content,
            modifier = Modifier.size(14.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = content,
        )
    }
}

/** Highlighted pro-tip callout strip shared between onboarding and Tips & Tricks. */
@Composable
fun TutorialProTipCallout(
    text: String,
    accent: TipAccent,
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
) {
    val spacing = HopwiseTheme.spacing
    val badgeContainer = accent.containerColor()
    val badgeContent = accent.contentColor()
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier
            .fillMaxWidth()
            .background(containerColor, MaterialTheme.shapes.medium)
            .padding(horizontal = spacing.md, vertical = 10.dp),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(28.dp)
                .background(badgeContainer, CircleShape),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_lightbulb),
                contentDescription = null,
                tint = badgeContent,
                modifier = Modifier.size(16.dp),
            )
        }
        Spacer(Modifier.width(10.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
fun TipAccent.containerColor(): Color {
    val colors = MaterialTheme.colorScheme
    return when (this) {
        TipAccent.Blue -> colors.primaryContainer
        TipAccent.Yellow -> colors.secondaryContainer
        TipAccent.Coral -> colors.tertiaryContainer
    }
}

@Composable
fun TipAccent.contentColor(): Color {
    val colors = MaterialTheme.colorScheme
    return when (this) {
        TipAccent.Blue -> colors.onPrimaryContainer
        TipAccent.Yellow -> colors.onSecondaryContainer
        TipAccent.Coral -> colors.onTertiaryContainer
    }
}
