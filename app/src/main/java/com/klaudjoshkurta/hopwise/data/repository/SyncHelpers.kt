package com.klaudjoshkurta.hopwise.data.repository

import com.klaudjoshkurta.hopwise.data.local.dao.SyncStateDao
import com.klaudjoshkurta.hopwise.data.local.entity.SyncStateEntity
import com.klaudjoshkurta.hopwise.domain.model.DataResult
import com.klaudjoshkurta.hopwise.domain.repository.TimeProvider

internal suspend fun SyncStateDao.markSuccess(key: String, time: TimeProvider) =
    upsert(SyncStateEntity(key, time.nowMillis()))

internal val UNIT_SUCCESS: DataResult<Unit> = DataResult.Success(Unit)
