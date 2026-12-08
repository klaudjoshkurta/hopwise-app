package com.klaudjoshkurta.hopwise.data.repository

import com.klaudjoshkurta.hopwise.data.local.SyncKeys
import com.klaudjoshkurta.hopwise.data.local.dao.ArrivalDao
import com.klaudjoshkurta.hopwise.data.local.dao.SyncStateDao
import com.klaudjoshkurta.hopwise.data.mapper.toDomain
import com.klaudjoshkurta.hopwise.data.mapper.toEntity
import com.klaudjoshkurta.hopwise.data.remote.OasaApi
import com.klaudjoshkurta.hopwise.data.remote.safeApiCall
import com.klaudjoshkurta.hopwise.di.Dispatcher
import com.klaudjoshkurta.hopwise.di.HopwiseDispatchers.IO
import com.klaudjoshkurta.hopwise.domain.model.Arrival
import com.klaudjoshkurta.hopwise.domain.model.Cached
import com.klaudjoshkurta.hopwise.domain.model.DataResult
import com.klaudjoshkurta.hopwise.domain.repository.ArrivalsRepository
import com.klaudjoshkurta.hopwise.domain.repository.TimeProvider
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.withContext
import javax.inject.Inject

/**
 * Offline-first arrivals: the UI observes Room; refreshing writes network results into Room,
 * and Room's Flow pushes them to the UI. A failed refresh leaves the cache untouched.
 */
class OfflineFirstArrivalsRepository @Inject constructor(
    private val api: OasaApi,
    private val arrivalDao: ArrivalDao,
    private val syncStateDao: SyncStateDao,
    private val time: TimeProvider,
    @Dispatcher(IO) private val ioDispatcher: CoroutineDispatcher,
) : ArrivalsRepository {

    override fun observeArrivals(stopCode: String): Flow<Cached<List<Arrival>>> =
        combine(
            arrivalDao.observeForStop(stopCode),
            syncStateDao.observeLastSuccess(SyncKeys.arrivals(stopCode)),
        ) { arrivals, lastUpdated ->
            Cached(arrivals.map { it.toDomain() }, lastUpdated)
        }

    override suspend fun refreshArrivals(stopCode: String): DataResult<Unit> = withContext(ioDispatcher) {
        refreshStopRoutesIfStale(stopCode) // best effort: arrivals still work without line numbers
        when (val result = safeApiCall { api.getStopArrivals(stopCode) }) {
            is DataResult.Failure -> result
            is DataResult.Success -> {
                val now = time.nowMillis()
                arrivalDao.replaceForStop(stopCode, result.data.mapNotNull { it.toEntity(stopCode, now) })
                syncStateDao.markSuccess(SyncKeys.arrivals(stopCode), time)
                UNIT_SUCCESS
            }
        }
    }

    private suspend fun refreshStopRoutesIfStale(stopCode: String) {
        val key = SyncKeys.stopRoutes(stopCode)
        if (syncStateDao.isFresh(key, STATIC_DATA_MAX_AGE, time)) return
        val result = safeApiCall { api.getRoutesForStop(stopCode) }
        if (result is DataResult.Success) {
            arrivalDao.replaceStopRoutes(stopCode, result.data.mapNotNull { it.toEntity(stopCode) })
            syncStateDao.markSuccess(key, time)
        }
    }
}
