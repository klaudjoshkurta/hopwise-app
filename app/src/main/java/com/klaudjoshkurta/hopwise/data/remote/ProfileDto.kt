package com.klaudjoshkurta.hopwise.data.remote

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class ProfileDto(
    val id: String,
    @SerialName("display_name") val displayName: String,
    @SerialName("avatar_seed") val avatarSeed: String,
    @SerialName("avatar_style") val avatarStyle: String = "lorelei",
    @SerialName("created_at") val createdAt: String? = null,
)