package com.klaudjoshkurta.hopwise.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * A stop's name and position. [searchKey] holds the normalized names (see SearchNormalizer)
 * so search is a plain SQL `LIKE` over one indexed column.
 */
@Entity(tableName = "stops")
data class StopEntity(
    @PrimaryKey val code: String,
    val nameGreek: String,
    val nameEnglish: String?,
    val latitude: Double?,
    val longitude: Double?,
    val searchKey: String,
    val nameSearch: String = "",
)

@Entity(tableName = "lines")
data class LineEntity(
    @PrimaryKey val code: String,
    val lineId: String,
    val nameGreek: String,
    val nameEnglish: String?,
    val searchKey: String,
    val kind: String,
    val color: String?,
    val hasTrips: Boolean,
)

/** One direction of a line. */
@Entity(tableName = "routes", indices = [Index("lineCode")])
data class RouteEntity(
    val patternId: String,
    @PrimaryKey val code: String,
    val lineCode: String,
    val nameGreek: String,
    val nameEnglish: String?,
)

/** Position of a stop along a route. */
@Entity(
    tableName = "route_stops",
    primaryKeys = ["routeCode", "stopOrder"],
    indices = [Index("stopCode")],
)
data class RouteStopEntity(
    val routeCode: String,
    val stopOrder: Int,
    val stopCode: String,
)

@Entity(tableName = "shapes")
data class ShapeEntity(@PrimaryKey val shapeId: String, val polyline: String)

@Entity(tableName = "dataset_meta")
data class DatasetMeta(
    val version: Int,
    val validFrom: String?,
    val validTo: String?,
    @PrimaryKey val singleton: Int = 1,
)

@Entity(
    tableName = "scheduled_departures",
    primaryKeys = ["stopCode", "routeCode", "scheduledAtMillis"],
    foreignKeys = [ForeignKey(
        entity = FavoriteStopEntity::class,
        parentColumns = ["stopCode"],
        childColumns = ["stopCode"],
        onDelete = ForeignKey.CASCADE,
    )],
)
data class ScheduledEntity(
    val stopCode: String,
    val routeCode: String,
    val lineCode: String,
    val lineNumber: String,
    val headsign: String,
    val scheduledAtMillis: Long,
    val isLastStop: Boolean,
)

@Entity(tableName = "arrivals", indices = [Index("stopCode")])
data class ArrivalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val stopCode: String,
    val routeCode: String,
    val vehicleCode: String,
    val minutes: Int,
    val fetchedAtMillis: Long,
    val reportedLine: String? = null,
)

@Entity(tableName = "favorite_stops")
data class FavoriteStopEntity(
    @PrimaryKey val stopCode: String,
    val addedAtMillis: Long,
)

/**
 * When a piece of cached data was last refreshed successfully, keyed by e.g. "arrivals:400075".
 * Keeping it separate from the data means "updated X ago" survives an empty result.
 */
@Entity(tableName = "sync_state")
data class SyncStateEntity(
    @PrimaryKey val key: String,
    @ColumnInfo(name = "last_success_millis") val lastSuccessMillis: Long,
)

/** Arrival joined with the route that serves the stop (null columns if not cached yet). */
data class ArrivalWithRoute(
    val routeCode: String,
    val vehicleCode: String,
    val minutes: Int,
    val lineCode: String?,
    val lineId: String?,
    val nameGreek: String?,
    val nameEnglish: String?,
)

/** A favorite stop joined with the cached stop details (null columns if not cached yet). */
data class FavoriteStopWithDetails(
    val stopCode: String,
    val nameGreek: String?,
    val nameEnglish: String?,
    val latitude: Double?,
    val longitude: Double?,
)
