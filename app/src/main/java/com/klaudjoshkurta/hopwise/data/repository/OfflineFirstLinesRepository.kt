package com.klaudjoshkurta.hopwise.data.repository

import com.klaudjoshkurta.hopwise.data.local.SyncKeys
import com.klaudjoshkurta.hopwise.data.local.dao.LineDao
import com.klaudjoshkurta.hopwise.data.local.dao.RouteDao
import com.klaudjoshkurta.hopwise.data.local.dao.SyncStateDao
import com.klaudjoshkurta.hopwise.data.mapper.toDomain
import com.klaudjoshkurta.hopwise.domain.model.Cached
import com.klaudjoshkurta.hopwise.domain.model.DataResult
import com.klaudjoshkurta.hopwise.domain.model.Line
import com.klaudjoshkurta.hopwise.domain.model.LineWithRoutes
import com.klaudjoshkurta.hopwise.domain.repository.LinesRepository
import com.klaudjoshkurta.hopwise.domain.repository.TransitSyncRepository
import javax.inject.Inject
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

class OfflineFirstLinesRepository @Inject constructor(
    private val sync: TransitSyncRepository,
    private val lineDao: LineDao,
    private val routeDao: RouteDao,
    private val syncStateDao: SyncStateDao,
) : LinesRepository {

    override fun observeLines(): Flow<Cached<List<Line>>> =
        combine(lineDao.observeAll(), syncStateDao.observeLastSuccess(SyncKeys.LINES)) { lines, lastUpdated ->
            Cached(lines.map { it.toDomain() }, lastUpdated)
        }

    override suspend fun refreshLines(force: Boolean) = sync.sync(force)

    override fun searchLines(normalizedQuery: String, limit: Int): Flow<List<Line>> =
        lineDao.search(escapeLike(normalizedQuery), limit).map { list -> list.map { it.toDomain() } }

    override fun observeLineWithRoutes(lineCode: String): Flow<LineWithRoutes> =
        combine(
            lineDao.observe(lineCode),
            routeDao.observeForLine(lineCode),
            syncStateDao.observeLastSuccess(SyncKeys.LINES),
        ) { line, routes, lastUpdated ->
            LineWithRoutes(line?.toDomain(), routes.map { it.toDomain() }, lastUpdated)
        }

    override suspend fun refreshRoutes(lineCode: String, force: Boolean): DataResult<Unit> =
        sync.sync(force)
}
