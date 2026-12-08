package com.klaudjoshkurta.hopwise.domain.usecase

import com.klaudjoshkurta.hopwise.domain.model.Cached
import com.klaudjoshkurta.hopwise.domain.model.DataResult
import com.klaudjoshkurta.hopwise.domain.model.Line
import com.klaudjoshkurta.hopwise.domain.model.LineIdComparator
import com.klaudjoshkurta.hopwise.domain.model.LineWithRoutes
import com.klaudjoshkurta.hopwise.domain.model.Stop
import com.klaudjoshkurta.hopwise.domain.repository.LinesRepository
import com.klaudjoshkurta.hopwise.domain.repository.StopsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

/** Observes all cached lines, sorted by line number. */
class GetLinesUseCase @Inject constructor(
    private val linesRepository: LinesRepository,
) {
    operator fun invoke(): Flow<Cached<List<Line>>> =
        linesRepository.observeLines().map { cached ->
            cached.copy(data = cached.data.sortedWith(compareBy(LineIdComparator) { it.id }))
        }
}

/** Fetches the line list at most once a day (lines rarely change), unless [force] is set. */
class RefreshLinesUseCase @Inject constructor(
    private val linesRepository: LinesRepository,
) {
    suspend operator fun invoke(force: Boolean = false): DataResult<Unit> = linesRepository.refreshLines(force)
}

/** Observes a line and its directions (routes). */
class GetLineRoutesUseCase @Inject constructor(
    private val linesRepository: LinesRepository,
) {
    operator fun invoke(lineCode: String): Flow<LineWithRoutes> = linesRepository.observeLineWithRoutes(lineCode)
}

class RefreshLineRoutesUseCase @Inject constructor(
    private val linesRepository: LinesRepository,
) {
    suspend operator fun invoke(lineCode: String, force: Boolean = false): DataResult<Unit> =
        linesRepository.refreshRoutes(lineCode, force)
}

/** Observes the ordered stops of one direction of a line. */
class GetRouteStopsUseCase @Inject constructor(
    private val stopsRepository: StopsRepository,
) {
    operator fun invoke(routeCode: String): Flow<Cached<List<Stop>>> = stopsRepository.observeRouteStops(routeCode)
}

class RefreshRouteStopsUseCase @Inject constructor(
    private val stopsRepository: StopsRepository,
) {
    suspend operator fun invoke(routeCode: String, force: Boolean = false): DataResult<Unit> =
        stopsRepository.refreshRouteStops(routeCode, force)
}
