package com.klaudjoshkurta.hopwise.domain.model

/**
 * The signed-in user's profile row. The avatar is a DiceBear seed plus a style;
 * the image URL is built from them by GetAvatarUrlUseCase.
 */
data class UserProfile(
    val id: String,
    val displayName: String,
    val avatarSeed: String,
    val avatarStyle: String,
)