package com.klaudjoshkurta.hopwise.ui.profile

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import com.klaudjoshkurta.hopwise.R

/** One avatar the user can pick. [id] is what the profile stores. */
data class Avatar(val id: String, @param:DrawableRes val image: Int)

/**
 * The avatars to pick from: DiceBear's "Lorelei" style by Lisa Wischofsky (CC0 1.0), rendered once
 * from the DiceBear API and bundled, so picking one needs no network and sends nothing anywhere.
 */
val Avatars: List<Avatar> = listOf(
    Avatar("felix", R.drawable.avatar_lorelei_felix),
    Avatar("aneka", R.drawable.avatar_lorelei_aneka),
    Avatar("milo", R.drawable.avatar_lorelei_milo),
    Avatar("luna", R.drawable.avatar_lorelei_luna),
    Avatar("nova", R.drawable.avatar_lorelei_nova),
    Avatar("leo", R.drawable.avatar_lorelei_leo),
    Avatar("zoe", R.drawable.avatar_lorelei_zoe),
    Avatar("max", R.drawable.avatar_lorelei_max),
    Avatar("iris", R.drawable.avatar_lorelei_iris),
    Avatar("theo", R.drawable.avatar_lorelei_theo),
    Avatar("mila", R.drawable.avatar_lorelei_mila),
    Avatar("kai", R.drawable.avatar_lorelei_kai),
)

/** The avatar for [id], falling back to the first one for an unknown id. */
fun avatarFor(id: String?): Avatar = Avatars.firstOrNull { it.id == id } ?: Avatars.first()

/** A round avatar image. Decorative: the name next to it says who it is. */
@Composable
fun AvatarImage(avatarId: String?, modifier: Modifier = Modifier, size: Dp? = null) {
    Image(
        painter = painterResource(avatarFor(avatarId).image),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = modifier
            .then(if (size != null) Modifier.size(size) else Modifier)
            .clip(CircleShape),
    )
}
