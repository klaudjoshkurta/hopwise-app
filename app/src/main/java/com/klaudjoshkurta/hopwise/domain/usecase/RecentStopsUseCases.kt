package com.klaudjoshkurta.hopwise.domain.usecase

import com.klaudjoshkurta.hopwise.domain.model.Stop
import com.klaudjoshkurta.hopwise.domain.repository.RecentStopsRepository
import com.klaudjoshkurta.hopwise.domain.repository.StopsRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import javax.inject.Inject

/** How many recent stops search remembers. */
const val RECENT_STOPS_LIMIT = 8

/** Recently opened stops, newest first. Stops missing from the cache are skipped. */
class ObserveRecentStopsUseCase @Inject constructor(
    private val recentStopsRepository: RecentStopsRepository,
    private val stopsRepository: StopsRepository,
) {
    @OptIn(ExperimentalCoroutinesApi::class)
    operator fun invoke(): Flow<List<Stop>> =
        recentStopsRepository.recentStopCodes.flatMapLatest { codes ->
            if (codes.isEmpty()) {
                flowOf(emptyList())
            } else {
                combine(codes.map(stopsRepository::observeStop)) { stops -> stops.filterNotNull() }
            }
        }
}

class AddRecentStopUseCase @Inject constructor(
    private val recentStopsRepository: RecentStopsRepository,
) {
    suspend operator fun invoke(stopCode: String) =
        recentStopsRepository.addRecentStop(stopCode, RECENT_STOPS_LIMIT)
}

class ClearRecentStopsUseCase @Inject constructor(
    private val recentStopsRepository: RecentStopsRepository,
) {
    suspend operator fun invoke() = recentStopsRepository.clearRecentStops()
}
