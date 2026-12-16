package com.klaudjoshkurta.hopwise.data.mapper

import com.klaudjoshkurta.hopwise.data.local.ProfileEntity
import com.klaudjoshkurta.hopwise.data.remote.ProfileDto
import com.klaudjoshkurta.hopwise.domain.model.UserProfile

fun ProfileEntity.toDomain() = UserProfile(
    id = id,
    displayName = displayName,
    avatarSeed = avatarSeed,
    avatarStyle = avatarStyle,
)

/** Remote row -> cached row. The avatar URL is not stored; it's built when the UI needs it. */
fun ProfileDto.toEntity() = ProfileEntity(
    id = id,
    displayName = displayName,
    avatarSeed = avatarSeed,
    avatarStyle = avatarStyle,
)