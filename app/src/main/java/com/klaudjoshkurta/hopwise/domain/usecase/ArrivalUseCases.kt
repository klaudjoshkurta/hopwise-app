package com.klaudjoshkurta.hopwise.domain.usecase

import com.klaudjoshkurta.hopwise.domain.model.Arrival
import com.klaudjoshkurta.hopwise.domain.model.Cached
import com.klaudjoshkurta.hopwise.domain.model.DataResult
import com.klaudjoshkurta.hopwise.domain.model.Stop
import com.klaudjoshkurta.hopwise.domain.repository.ArrivalsRepository
import com.klaudjoshkurta.hopwise.domain.repository.StopsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/**
 * Observes the cached arrivals for a stop, soonest first.
 * Arrivals with negative minutes are dropped.
 */
class GetStopArrivalsUseCase @Inject constructor(
    private val arrivalsRepository: ArrivalsRepository,
) {
    operator fun invoke(stopCode: String): Flow<Cached<List<Arrival>>> =
        arrivalsRepository.observeArrivals(stopCode).map { cached ->
            cached.copy(data = cached.data.sortedForDisplay())
        }
}

internal fun List<Arrival>.sortedForDisplay(): List<Arrival> =
    filter { it.minutesUntilArrival >= 0 }.sortedBy { it.minutesUntilArrival }

/**
 * Refreshes a stop's live arrivals. Also fetches the stop's name the first time it's opened;
 * a failure there doesn't hide fresh arrivals, so only the arrivals result is reported.
 */
class RefreshArrivalsUseCase @Inject constructor(
    private val arrivalsRepository: ArrivalsRepository,
    private val stopsRepository: StopsRepository,
) {
    suspend operator fun invoke(stopCode: String): DataResult<Unit> {
        stopsRepository.refreshStopIfMissing(stopCode)
        return arrivalsRepository.refreshArrivals(stopCode)
    }
}

/** Observes a single stop's details (name, position) from the cache. */
class ObserveStopUseCase @Inject constructor(
    private val stopsRepository: StopsRepository,
) {
    operator fun invoke(stopCode: String): Flow<Stop?> = stopsRepository.observeStop(stopCode)
}
