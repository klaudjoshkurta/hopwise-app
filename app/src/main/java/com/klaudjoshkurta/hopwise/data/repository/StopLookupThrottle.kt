package com.klaudjoshkurta.hopwise.data.repository

import com.klaudjoshkurta.hopwise.domain.model.DataError
import com.klaudjoshkurta.hopwise.domain.model.GeoPoint
import com.klaudjoshkurta.hopwise.domain.model.MapBounds
import com.klaudjoshkurta.hopwise.domain.repository.TimeProvider
import kotlin.math.abs
import kotlin.math.floor
import kotlin.math.min

/**
 * One cell of a fixed grid over the world, about [StopLookupGrid.CELL_METERS] on each side. Map
 * lookups ask OASA for the stops closest to a cell's centre, so the same area always maps to the
 * same cells, however the map was panned to it.
 */
data class StopLookupCell(val row: Int, val col: Int) {
    val center: GeoPoint
        get() = GeoPoint(
            latitude = (row + 0.5) * StopLookupGrid.LAT_STEP,
            longitude = (col + 0.5) * StopLookupGrid.LNG_STEP,
        )
}

object StopLookupGrid {
    /** OASA's getClosestStops returns the nearest 20 stops: in central Athens about 300 m around. */
    const val CELL_METERS = 400.0
    private const val METERS_PER_DEGREE = 111_320.0

    /** Longitude degrees are narrower away from the equator; Athens' latitude (38°) is used. */
    const val LAT_STEP = CELL_METERS / METERS_PER_DEGREE
    const val LNG_STEP = CELL_METERS / (METERS_PER_DEGREE * 0.788) // cos(38°)

    /**
     * The cells that overlap [bounds], closest to its centre first, so a lookup that only takes the
     * first few covers what the user is looking at.
     */
    fun cellsFor(bounds: MapBounds): List<StopLookupCell> {
        val firstRow = floor(bounds.south / LAT_STEP).toInt()
        val lastRow = floor(bounds.north / LAT_STEP).toInt()
        val firstCol = floor(bounds.west / LNG_STEP).toInt()
        val lastCol = floor(bounds.east / LNG_STEP).toInt()
        val centerRow = (firstRow + lastRow) / 2.0
        val centerCol = (firstCol + lastCol) / 2.0
        val cells = ArrayList<StopLookupCell>()
        for (row in firstRow..lastRow) for (col in firstCol..lastCol) cells += StopLookupCell(row, col)
        return cells
            .sortedBy { abs(it.row - centerRow) + abs(it.col - centerCol) }
    }
}

/**
 * Keeps map pans from flooding OASA with getClosestStops calls:
 *
 * - a cell looked up successfully is not looked up again for [cellTtlMillis] (stops rarely move,
 *   and they stay cached in the database anyway);
 * - after a failure, all lookups pause for a time that doubles with each failure in a row, up to
 *   [maxBackoffMillis]. A rate-limit answer counts as two failures.
 *
 * Thread-safe: lookups for several cells run at once.
 */
class StopLookupThrottle(
    private val time: TimeProvider,
    private val cellTtlMillis: Long = 30 * 60_000L,
    private val baseBackoffMillis: Long = 5_000L,
    private val maxBackoffMillis: Long = 2 * 60_000L,
) {
    private val fetchedAt = LinkedHashMap<StopLookupCell, Long>()
    private var consecutiveFailures = 0
    private var pausedUntil = 0L

    /** Why lookups are paused, or null when they aren't. */
    var lastError: DataError? = null
        @Synchronized get
        private set

    @Synchronized
    fun isPaused(): Boolean = time.nowMillis() < pausedUntil

    /** Cells among [cells] that haven't been looked up recently. */
    @Synchronized
    fun cellsToFetch(cells: List<StopLookupCell>): List<StopLookupCell> {
        val now = time.nowMillis()
        fetchedAt.entries.removeAll { now - it.value >= cellTtlMillis }
        return cells.filter { it !in fetchedAt }
    }

    @Synchronized
    fun onSuccess(cell: StopLookupCell) {
        fetchedAt[cell] = time.nowMillis()
        if (fetchedAt.size > MAX_REMEMBERED_CELLS) fetchedAt.remove(fetchedAt.keys.first())
        consecutiveFailures = 0
        pausedUntil = 0
        lastError = null
    }

    @Synchronized
    fun onFailure(error: DataError) {
        consecutiveFailures += if (error == DataError.RateLimited) 2 else 1
        val backoff = baseBackoffMillis shl min(consecutiveFailures - 1, MAX_SHIFT)
        pausedUntil = time.nowMillis() + min(backoff, maxBackoffMillis)
        lastError = error
    }

    /** Ends the pause now, e.g. when the user taps retry. Failures so far still count. */
    @Synchronized
    fun resume() {
        pausedUntil = 0
    }

    private companion object {
        const val MAX_REMEMBERED_CELLS = 500
        const val MAX_SHIFT = 10
    }
}
