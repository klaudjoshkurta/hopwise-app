package com.klaudjoshkurta.hopwise.domain.model

/**
 * The user's local profile. It never leaves the phone.
 *
 * @property avatarId which bundled avatar they picked, e.g. "felix" (see the UI's avatar list).
 */
data class UserProfile(
    val name: String,
    val avatarId: String,
)
