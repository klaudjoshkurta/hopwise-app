package com.klaudjoshkurta.hopwise.data.repository

import com.klaudjoshkurta.hopwise.data.local.SyncKeys
import com.klaudjoshkurta.hopwise.data.local.dao.ArrivalDao
import com.klaudjoshkurta.hopwise.data.local.dao.SyncStateDao
import com.klaudjoshkurta.hopwise.data.mapper.toDomain
import com.klaudjoshkurta.hopwise.domain.model.Arrival
import com.klaudjoshkurta.hopwise.domain.model.Cached
import com.klaudjoshkurta.hopwise.domain.model.DataResult
import com.klaudjoshkurta.hopwise.domain.repository.ArrivalsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import javax.inject.Inject


class OfflineFirstArrivalsRepository @Inject constructor(
    private val arrivalDao: ArrivalDao,
    private val syncStateDao: SyncStateDao,
) : ArrivalsRepository {

    override fun observeArrivals(stopCode: String): Flow<Cached<List<Arrival>>> =
        combine(
            arrivalDao.observeForStop(stopCode),
            syncStateDao.observeLastSuccess(SyncKeys.arrivals(stopCode)),
        ) { arrivals, lastUpdated ->
            Cached(arrivals.map { it.toDomain() }, lastUpdated)
        }

    override suspend fun refreshArrivals(stopCode: String) = DataResult.Success(Unit)
}
