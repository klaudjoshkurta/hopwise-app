package com.klaudjoshkurta.hopwise.ui.profile

import androidx.annotation.DrawableRes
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
