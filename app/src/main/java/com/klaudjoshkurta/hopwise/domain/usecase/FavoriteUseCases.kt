package com.klaudjoshkurta.hopwise.domain.usecase

import com.klaudjoshkurta.hopwise.domain.model.DataError
import com.klaudjoshkurta.hopwise.domain.model.DataResult
import com.klaudjoshkurta.hopwise.domain.model.FavoriteStop
import com.klaudjoshkurta.hopwise.domain.model.TelemetryEvent
import com.klaudjoshkurta.hopwise.domain.repository.ArrivalsRepository
import com.klaudjoshkurta.hopwise.domain.repository.FavoritesRepository
import com.klaudjoshkurta.hopwise.domain.repository.Telemetry
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import javax.inject.Inject

/** Observes favorite stops, each with its next few cached arrivals. */
class ObserveFavoriteStopsUseCase @Inject constructor(
    private val favoritesRepository: FavoritesRepository,
    private val arrivalsRepository: ArrivalsRepository,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(arrivalsPerStop: Int = DEFAULT_ARRIVALS_PER_STOP): Flow<List<FavoriteStop>> =
        favoritesRepository.observeFavoriteStops().flatMapLatest { stops ->
            if (stops.isEmpty()) {
                flowOf(emptyList())
            } else {
                combine(
                    stops.map { stop ->
                        arrivalsRepository.observeArrivals(stop.code)
                    },
                ) { cachedArrivals ->
                    stops.zip(cachedArrivals) { stop, cached ->
                        FavoriteStop(
                            stop = stop,
                            nextArrivals = cached.data.sortedForDisplay().take(arrivalsPerStop),
                            lastUpdatedMillis = cached.lastUpdatedMillis,
                        )
                    }
                }
            }
        }

    companion object {
        const val DEFAULT_ARRIVALS_PER_STOP = 3
    }
}

class ObserveIsFavoriteUseCase @Inject constructor(
    private val favoritesRepository: FavoritesRepository,
) {
    operator fun invoke(stopCode: String): Flow<Boolean> = favoritesRepository.observeIsFavorite(stopCode)
}

/**
 * Stars or un-stars a stop. Returns true if the stop is now a favorite. Starring logs a bare
 * "favorite_added" event (which stop is never sent), and only if usage statistics are allowed.
 */
class ToggleFavoriteStopUseCase @Inject constructor(
    private val favoritesRepository: FavoritesRepository,
    private val telemetry: Telemetry,
) {
    suspend operator fun invoke(stopCode: String): Boolean =
        favoritesRepository.toggleFavorite(stopCode).also { added ->
            if (added) telemetry.logEvent(TelemetryEvent.FavoriteAdded)
        }
}

/**
 * Refreshes arrivals for every favorite stop, one after another to stay gentle with the API.
 * Stops at the first rate-limit response. Returns the first failure, if any.
 */
class RefreshFavoriteArrivalsUseCase @Inject constructor(
    private val favoritesRepository: FavoritesRepository,
    private val refreshArrivals: RefreshArrivalsUseCase,
) {
    suspend operator fun invoke(): DataResult<Unit> {
        val stops = favoritesRepository.observeFavoriteStops().first()
        var firstFailure: DataResult.Failure? = null
        for (stop in stops) {
            val result = refreshArrivals(stop.code)
            if (result is DataResult.Failure) {
                if (firstFailure == null) firstFailure = result
                if (result.error == DataError.RateLimited) break
            }
        }
        return firstFailure ?: DataResult.Success(Unit)
    }
}
