package com.klaudjoshkurta.hopwise.data.repository

import com.klaudjoshkurta.hopwise.data.local.dao.SyncStateDao
import com.klaudjoshkurta.hopwise.data.local.entity.SyncStateEntity
import com.klaudjoshkurta.hopwise.domain.model.DataResult
import com.klaudjoshkurta.hopwise.domain.repository.TimeProvider
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days

/** Static data (lines, routes, stops) changes rarely: refresh it at most this often. */
internal val STATIC_DATA_MAX_AGE: Duration = 1.days

/** True if [key] was refreshed successfully less than [maxAge] ago. */
internal suspend fun SyncStateDao.isFresh(key: String, maxAge: Duration, time: TimeProvider): Boolean {
    val last = getLastSuccess(key) ?: return false
    val age = time.nowMillis() - last
    return age in 0 until maxAge.inWholeMilliseconds
}

internal suspend fun SyncStateDao.markSuccess(key: String, time: TimeProvider) =
    upsert(SyncStateEntity(key, time.nowMillis()))

internal val UNIT_SUCCESS: DataResult<Unit> = DataResult.Success(Unit)
