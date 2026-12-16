package com.klaudjoshkurta.hopwise.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Upsert
import com.klaudjoshkurta.hopwise.data.local.entity.*

@Dao
interface TransitDao {
    @Query("SELECT * FROM dataset_meta LIMIT 1")
    suspend fun meta(): DatasetMeta?

    @Upsert suspend fun save(meta: DatasetMeta)
    @Insert suspend fun insertShapes(rows: List<ShapeEntity>)

    @Query("DELETE FROM route_stops") suspend fun clearRouteStops()
    @Query("DELETE FROM routes") suspend fun clearRoutes()
    @Query("DELETE FROM stops") suspend fun clearStops()
    @Query("DELETE FROM lines") suspend fun clearLines()
    @Query("DELETE FROM shapes") suspend fun clearShapes()
    @Query("DELETE FROM scheduled_departures") suspend fun clearSchedule()

    @Query("DELETE FROM scheduled_departures WHERE stopCode = :code")
    suspend fun clearStop(code: String)

    @Upsert suspend fun cache(rows: List<ScheduledEntity>)

    @Query("SELECT * FROM scheduled_departures WHERE stopCode = :code ORDER BY scheduledAtMillis")
    suspend fun cached(code: String): List<ScheduledEntity>

    @Query("""
        SELECT DISTINCT r.code FROM route_stops rs
        JOIN routes r ON r.code = rs.routeCode JOIN lines l ON l.code = r.lineCode
        WHERE rs.stopCode = :code
    """)
    fun serving(code: String): kotlinx.coroutines.flow.Flow<List<String>>
}
