package com.klaudjoshkurta.hopwise.ui.profile.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import com.klaudjoshkurta.hopwise.ui.profile.avatarFor

/**
 * A round avatar image for [avatarId] (the first avatar for an unknown or missing id). Decorative:
 * the name next to it says who it is. Pass [size], or size it through [modifier].
 */
@Composable
fun ProfileAvatarImage(avatarId: String?, modifier: Modifier = Modifier, size: Dp? = null) {
    Image(
        painter = painterResource(avatarFor(avatarId).image),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier
            .then(if (size != null) Modifier.size(size) else Modifier)
            .clip(CircleShape),
    )
}
