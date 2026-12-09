package com.klaudjoshkurta.hopwise.ui.profile.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import coil3.compose.AsyncImage
import com.klaudjoshkurta.hopwise.utils.Avatars

/**
 * A round DiceBear avatar for the seed [avatarId], on a soft grey disc that also shows while the
 * image loads (or when there's no avatar yet, or no connection for one never seen before).
 * Decorative: the name next to it says who it is. Pass [size], or size it through [modifier].
 */
@Composable
fun ProfileAvatarImage(avatarId: String?, modifier: Modifier = Modifier, size: Dp? = null) {
    Box(
        modifier = modifier
            .then(if (size != null) Modifier.size(size) else Modifier)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        if (avatarId != null) {
            AsyncImage(
                model = Avatars.url(avatarId),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}
