package com.klaudjoshkurta.hopwise.domain.model

/**
 * The user's local profile. It's stored only on the phone; only [avatarId] is ever sent anywhere,
 * to DiceBear to draw the avatar (see utils/Avatars).
 *
 * @property avatarId the DiceBear seed of the avatar they picked, e.g. "k3x9q0m2ab" (older
 * installs may still have a named seed such as "felix").
 */
data class UserProfile(
    val name: String,
    val avatarId: String,
)
