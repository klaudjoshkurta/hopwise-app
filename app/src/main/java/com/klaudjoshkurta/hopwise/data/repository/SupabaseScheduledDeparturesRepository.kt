package com.klaudjoshkurta.hopwise.data.repository

import androidx.room.withTransaction
import com.klaudjoshkurta.hopwise.data.local.HopwiseDatabase
import com.klaudjoshkurta.hopwise.data.local.entity.ScheduledEntity
import com.klaudjoshkurta.hopwise.data.remote.safeApiCall
import com.klaudjoshkurta.hopwise.data.remote.supabase.SupabaseTransitApi
import com.klaudjoshkurta.hopwise.data.remote.supabase.dto.NextDeparturesRequest
import com.klaudjoshkurta.hopwise.domain.model.*
import com.klaudjoshkurta.hopwise.domain.repository.ScheduledDeparturesRepository
import java.time.Instant
import javax.inject.Inject

interface ScheduleStore {
    suspend fun isFavorite(code: String): Boolean
    suspend fun replace(code: String, rows: List<ScheduledEntity>)
    suspend fun cached(code: String): List<ScheduledEntity>
    suspend fun serving(code: String): List<String>
    suspend fun validFrom(): String?
}

class RoomScheduleStore @Inject constructor(private val db: HopwiseDatabase) : ScheduleStore {
    private val dao = db.transitDao()
    override suspend fun isFavorite(code: String) = db.favoriteDao().isFavorite(code)
    override suspend fun replace(code: String, rows: List<ScheduledEntity>) = db.withTransaction {
        // The user may have removed the favorite during the request.
        if (isFavorite(code)) {
            dao.clearStop(code)
            dao.cache(rows)
        }
    }
    override suspend fun cached(code: String) = dao.cached(code)
    override suspend fun serving(code: String) = dao.serving(code)
    override suspend fun validFrom() = dao.meta()?.validFrom
}

class SupabaseScheduledDeparturesRepository @Inject constructor(
    private val api: SupabaseTransitApi,
    private val store: ScheduleStore,
) : ScheduledDeparturesRepository {
    override suspend fun getScheduledDepartures(stopCode: String, limit: Int): DataResult<Timetable> {
        val response = safeApiCall {
            api.nextDepartures(NextDeparturesRequest(stopCode.toInt(), limit)).map {
                ScheduledEntity(stopCode, it.routeCode.toString(), it.lineCode.toString(), it.lineNumber,
                    it.headsign.orEmpty(), Instant.parse(it.scheduledAt).toEpochMilli(), it.isLastStop)
            }
        }
        val local = safeApiCall {
            val favorite = store.isFavorite(stopCode)
            val rows = when (response) {
                is DataResult.Success -> response.data.also { if (favorite) store.replace(stopCode, it) }
                is DataResult.Failure -> if (favorite) store.cached(stopCode) else emptyList()
            }
            Timetable(rows.take(limit).map {
                ScheduledDeparture(it.routeCode, it.lineCode, it.lineNumber, it.headsign,
                    it.scheduledAtMillis, it.isLastStop)
            }, store.serving(stopCode).toSet(), store.validFrom())
        }
        if (response is DataResult.Failure && local is DataResult.Success && local.data.departures.isEmpty()) {
            return response
        }
        return local
    }
}
