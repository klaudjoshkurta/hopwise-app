package com.klaudjoshkurta.hopwise.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import com.klaudjoshkurta.hopwise.data.local.dao.ArrivalDao
import com.klaudjoshkurta.hopwise.data.local.dao.FavoriteDao
import com.klaudjoshkurta.hopwise.data.local.dao.LineDao
import com.klaudjoshkurta.hopwise.data.local.dao.RouteDao
import com.klaudjoshkurta.hopwise.data.local.dao.StopDao
import com.klaudjoshkurta.hopwise.data.local.dao.SyncStateDao
import com.klaudjoshkurta.hopwise.data.local.entity.ArrivalEntity
import com.klaudjoshkurta.hopwise.data.local.entity.FavoriteStopEntity
import com.klaudjoshkurta.hopwise.data.local.entity.LineEntity
import com.klaudjoshkurta.hopwise.data.local.entity.RouteEntity
import com.klaudjoshkurta.hopwise.data.local.entity.RouteStopEntity
import com.klaudjoshkurta.hopwise.data.local.entity.StopEntity
import com.klaudjoshkurta.hopwise.data.local.entity.StopRouteEntity
import com.klaudjoshkurta.hopwise.data.local.entity.SyncStateEntity

/**
 * The app's single source of truth. The schema JSON is exported to `app/schemas/`, so future
 * versions can add migrations (`Migration(1, 2)` or `@AutoMigration`) and test them against it.
 */
@Database(
    entities = [
        StopEntity::class,
        LineEntity::class,
        RouteEntity::class,
        RouteStopEntity::class,
        StopRouteEntity::class,
        ArrivalEntity::class,
        FavoriteStopEntity::class,
        SyncStateEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class HopwiseDatabase : RoomDatabase() {
    abstract fun stopDao(): StopDao
    abstract fun lineDao(): LineDao
    abstract fun routeDao(): RouteDao
    abstract fun arrivalDao(): ArrivalDao
    abstract fun favoriteDao(): FavoriteDao
    abstract fun syncStateDao(): SyncStateDao

    companion object {
        const val NAME = "hopwise.db"
    }
}

/** Keys for [SyncStateEntity]. */
object SyncKeys {
    const val LINES = "lines"
    fun arrivals(stopCode: String) = "arrivals:$stopCode"
    fun stopRoutes(stopCode: String) = "stop_routes:$stopCode"
    fun lineRoutes(lineCode: String) = "line_routes:$lineCode"
    fun routeStops(routeCode: String) = "route_stops:$routeCode"
}
