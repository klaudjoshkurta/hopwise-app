package com.klaudjoshkurta.hopwise.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.klaudjoshkurta.hopwise.data.local.entity.ArrivalEntity
import com.klaudjoshkurta.hopwise.data.local.entity.ArrivalWithRoute
import com.klaudjoshkurta.hopwise.data.local.entity.FavoriteStopEntity
import com.klaudjoshkurta.hopwise.data.local.entity.FavoriteStopWithDetails
import com.klaudjoshkurta.hopwise.data.local.entity.LineEntity
import com.klaudjoshkurta.hopwise.data.local.entity.RouteEntity
import com.klaudjoshkurta.hopwise.data.local.entity.RouteStopEntity
import com.klaudjoshkurta.hopwise.data.local.entity.StopEntity
import com.klaudjoshkurta.hopwise.data.local.entity.StopRouteEntity
import com.klaudjoshkurta.hopwise.data.local.entity.SyncStateEntity
import kotlinx.coroutines.flow.Flow

/*
 * DAOs: Room generates the implementations at compile time (via KSP) and checks every SQL query
 * against the schema, so a typo in a column name is a build error rather than a runtime crash.
 * Methods returning Flow re-emit whenever the tables they read change, which is what makes
 * Room the single source of truth for the UI.
 */

@Dao
interface StopDao {
    @Query("SELECT * FROM stops WHERE code = :code")
    fun observe(code: String): Flow<StopEntity?>

    @Query("SELECT * FROM stops WHERE code = :code")
    suspend fun get(code: String): StopEntity?

    @Upsert
    suspend fun upsert(stops: List<StopEntity>)

    @Query("SELECT * FROM stops WHERE searchKey LIKE '%' || :normalizedQuery || '%' ORDER BY nameGreek LIMIT :limit")
    fun search(normalizedQuery: String, limit: Int): Flow<List<StopEntity>>

    @Query(
        """
        SELECT * FROM stops
        WHERE latitude BETWEEN :minLat AND :maxLat AND longitude BETWEEN :minLng AND :maxLng
        """,
    )
    suspend fun inBounds(minLat: Double, maxLat: Double, minLng: Double, maxLng: Double): List<StopEntity>
}

@Dao
interface LineDao {
    @Query("SELECT * FROM lines")
    fun observeAll(): Flow<List<LineEntity>>

    @Query("SELECT * FROM lines WHERE code = :code")
    fun observe(code: String): Flow<LineEntity?>

    @Query("SELECT * FROM lines WHERE searchKey LIKE '%' || :normalizedQuery || '%' LIMIT :limit")
    fun search(normalizedQuery: String, limit: Int): Flow<List<LineEntity>>

    @Upsert
    suspend fun upsert(lines: List<LineEntity>)
}

@Dao
interface RouteDao {
    @Query("SELECT * FROM routes WHERE lineCode = :lineCode ORDER BY code")
    fun observeForLine(lineCode: String): Flow<List<RouteEntity>>

    @Query("DELETE FROM routes WHERE lineCode = :lineCode")
    suspend fun deleteForLine(lineCode: String)

    @Upsert
    suspend fun upsert(routes: List<RouteEntity>)

    @Transaction
    suspend fun replaceForLine(lineCode: String, routes: List<RouteEntity>) {
        deleteForLine(lineCode)
        upsert(routes)
    }

    @Query(
        """
        SELECT s.* FROM route_stops rs
        INNER JOIN stops s ON s.code = rs.stopCode
        WHERE rs.routeCode = :routeCode
        ORDER BY rs.stopOrder
        """,
    )
    fun observeStopsForRoute(routeCode: String): Flow<List<StopEntity>>

    @Query("DELETE FROM route_stops WHERE routeCode = :routeCode")
    suspend fun deleteRouteStops(routeCode: String)

    @Insert
    suspend fun insertRouteStops(routeStops: List<RouteStopEntity>)

    @Transaction
    suspend fun replaceRouteStops(routeCode: String, routeStops: List<RouteStopEntity>) {
        deleteRouteStops(routeCode)
        insertRouteStops(routeStops)
    }
}

@Dao
interface ArrivalDao {
    @Query(
        """
        SELECT a.routeCode, a.vehicleCode, a.minutes,
               sr.lineCode, sr.lineId, sr.nameGreek, sr.nameEnglish
        FROM arrivals a
        LEFT JOIN stop_routes sr ON sr.stopCode = a.stopCode AND sr.routeCode = a.routeCode
        WHERE a.stopCode = :stopCode
        ORDER BY a.minutes
        """,
    )
    fun observeForStop(stopCode: String): Flow<List<ArrivalWithRoute>>

    @Query("DELETE FROM arrivals WHERE stopCode = :stopCode")
    suspend fun deleteForStop(stopCode: String)

    @Insert
    suspend fun insert(arrivals: List<ArrivalEntity>)

    /** Swaps a stop's arrivals in one transaction, so observers never see a half-written list. */
    @Transaction
    suspend fun replaceForStop(stopCode: String, arrivals: List<ArrivalEntity>) {
        deleteForStop(stopCode)
        insert(arrivals)
    }

    @Query("DELETE FROM stop_routes WHERE stopCode = :stopCode")
    suspend fun deleteStopRoutes(stopCode: String)

    @Upsert
    suspend fun upsertStopRoutes(routes: List<StopRouteEntity>)

    @Transaction
    suspend fun replaceStopRoutes(stopCode: String, routes: List<StopRouteEntity>) {
        deleteStopRoutes(stopCode)
        upsertStopRoutes(routes)
    }
}

@Dao
interface FavoriteDao {
    @Query(
        """
        SELECT f.stopCode, s.nameGreek, s.nameEnglish, s.latitude, s.longitude
        FROM favorite_stops f
        LEFT JOIN stops s ON s.code = f.stopCode
        ORDER BY f.addedAtMillis
        """,
    )
    fun observeAll(): Flow<List<FavoriteStopWithDetails>>

    @Query("SELECT EXISTS(SELECT 1 FROM favorite_stops WHERE stopCode = :stopCode)")
    fun observeIsFavorite(stopCode: String): Flow<Boolean>

    @Query("SELECT EXISTS(SELECT 1 FROM favorite_stops WHERE stopCode = :stopCode)")
    suspend fun isFavorite(stopCode: String): Boolean

    @Upsert
    suspend fun upsert(favorite: FavoriteStopEntity)

    @Query("DELETE FROM favorite_stops WHERE stopCode = :stopCode")
    suspend fun delete(stopCode: String)
}

@Dao
interface SyncStateDao {
    @Query("SELECT last_success_millis FROM sync_state WHERE `key` = :key")
    fun observeLastSuccess(key: String): Flow<Long?>

    @Query("SELECT last_success_millis FROM sync_state WHERE `key` = :key")
    suspend fun getLastSuccess(key: String): Long?

    @Upsert
    suspend fun upsert(state: SyncStateEntity)
}
