package com.klaudjoshkurta.hopwise.domain.repository

import com.klaudjoshkurta.hopwise.domain.model.UserProfile
import kotlinx.coroutines.flow.Flow

interface ProfileRepository {
    /** Room is the single source of truth: the UI only ever reads this. */
    fun observeProfile(): Flow<UserProfile?>
    /** Fetches the row from Supabase, caches it in Room, returns null when there is none. */
    suspend fun refreshProfile(userId: String): UserProfile?
    suspend fun saveProfile(userId: String, displayName: String, avatarSeed: String, avatarStyle: String): UserProfile
    suspend fun clearCache()
}