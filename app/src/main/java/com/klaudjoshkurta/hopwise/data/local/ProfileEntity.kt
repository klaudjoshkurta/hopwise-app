package com.klaudjoshkurta.hopwise.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "profile")
data class ProfileEntity(
    @PrimaryKey val id: String,
    val displayName: String,
    val avatarSeed: String,
    val avatarStyle: String,
)
