package com.klaudjoshkurta.hopwise.data.repository

import com.klaudjoshkurta.hopwise.data.local.SyncKeys
import com.klaudjoshkurta.hopwise.data.local.dao.LineDao
import com.klaudjoshkurta.hopwise.data.local.dao.RouteDao
import com.klaudjoshkurta.hopwise.data.local.dao.SyncStateDao
import com.klaudjoshkurta.hopwise.data.mapper.toDomain
import com.klaudjoshkurta.hopwise.data.mapper.toEntity
import com.klaudjoshkurta.hopwise.data.remote.OasaApi
import com.klaudjoshkurta.hopwise.data.remote.safeApiCall
import com.klaudjoshkurta.hopwise.di.Dispatcher
import com.klaudjoshkurta.hopwise.di.HopwiseDispatchers.IO
import com.klaudjoshkurta.hopwise.domain.model.Cached
import com.klaudjoshkurta.hopwise.domain.model.DataResult
import com.klaudjoshkurta.hopwise.domain.model.Line
import com.klaudjoshkurta.hopwise.domain.model.LineWithRoutes
import com.klaudjoshkurta.hopwise.domain.repository.LinesRepository
import com.klaudjoshkurta.hopwise.domain.repository.TimeProvider
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject

class OfflineFirstLinesRepository @Inject constructor(
    private val api: OasaApi,
    private val lineDao: LineDao,
    private val routeDao: RouteDao,
    private val syncStateDao: SyncStateDao,
    private val time: TimeProvider,
    @Dispatcher(IO) private val ioDispatcher: CoroutineDispatcher,
) : LinesRepository {

    override fun observeLines(): Flow<Cached<List<Line>>> =
        combine(lineDao.observeAll(), syncStateDao.observeLastSuccess(SyncKeys.LINES)) { lines, lastUpdated ->
            Cached(lines.map { it.toDomain() }, lastUpdated)
        }

    override suspend fun refreshLines(force: Boolean): DataResult<Unit> = withContext(ioDispatcher) {
        if (!force && syncStateDao.isFresh(SyncKeys.LINES, STATIC_DATA_MAX_AGE, time)) return@withContext UNIT_SUCCESS
        when (val result = safeApiCall { api.getLines() }) {
            is DataResult.Failure -> result
            is DataResult.Success -> {
                lineDao.upsert(result.data.mapNotNull { it.toEntity() })
                syncStateDao.markSuccess(SyncKeys.LINES, time)
                UNIT_SUCCESS
            }
        }
    }

    override fun searchLines(normalizedQuery: String, limit: Int): Flow<List<Line>> =
        lineDao.search(normalizedQuery, limit).map { list -> list.map { it.toDomain() } }

    override fun observeLineWithRoutes(lineCode: String): Flow<LineWithRoutes> =
        combine(
            lineDao.observe(lineCode),
            routeDao.observeForLine(lineCode),
            syncStateDao.observeLastSuccess(SyncKeys.lineRoutes(lineCode)),
        ) { line, routes, lastUpdated ->
            LineWithRoutes(line?.toDomain(), routes.map { it.toDomain() }, lastUpdated)
        }

    override suspend fun refreshRoutes(lineCode: String, force: Boolean): DataResult<Unit> =
        withContext(ioDispatcher) {
            val key = SyncKeys.lineRoutes(lineCode)
            if (!force && syncStateDao.isFresh(key, STATIC_DATA_MAX_AGE, time)) return@withContext UNIT_SUCCESS
            when (val result = safeApiCall { api.getRoutes(lineCode) }) {
                is DataResult.Failure -> result
                is DataResult.Success -> {
                    routeDao.replaceForLine(lineCode, result.data.mapNotNull { it.toEntity(lineCode) })
                    syncStateDao.markSuccess(key, time)
                    UNIT_SUCCESS
                }
            }
        }
}
