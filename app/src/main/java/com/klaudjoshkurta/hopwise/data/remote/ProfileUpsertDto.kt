package com.klaudjoshkurta.hopwise.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** What we send. No created_at: the database fills it in. */
@Serializable
data class ProfileUpsertDto(
    val id: String,
    @SerialName("display_name") val displayName: String,
    @SerialName("avatar_seed") val avatarSeed: String,
    @SerialName("avatar_style") val avatarStyle: String,
)