package com.klaudjoshkurta.hopwise.domain.usecase

import com.klaudjoshkurta.hopwise.domain.model.*
import com.klaudjoshkurta.hopwise.domain.repository.ScheduledDeparturesRepository
import com.klaudjoshkurta.hopwise.domain.repository.TimeProvider
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import javax.inject.Inject

data class DepartureInputs(val live: Cached<List<Arrival>>, val timetable: Timetable?, val now: Long) {
    fun merge(liveFailed: Boolean): List<Departure> {
        val elapsed = ((now - (live.lastUpdatedMillis ?: now)).coerceAtLeast(0) / 60_000).toInt()
        val arrivals = if (liveFailed) emptyList() else live.data.mapNotNull {
            val minutes = it.minutesUntilArrival - elapsed
            if (minutes < 0) null else it.copy(minutesUntilArrival = minutes)
        }
        val first = arrivals.sortedBy { it.minutesUntilArrival }.map { Departure(it, DepartureSource.LIVE) }
        val schedule = timetable ?: return first
        val liveRoutes = arrivals.mapTo(mutableSetOf()) { it.routeCode }
        val unmatchedLines = arrivals.filter { it.routeCode !in schedule.serving }.mapNotNull { it.lineCode }.toSet()
        return first + schedule.departures.asSequence()
            .filter { it.routeCode in schedule.serving && !it.isLastStop && it.scheduledAtMillis >= now }
            .filter { it.routeCode !in liveRoutes && it.lineCode !in unmatchedLines }
            .sortedBy { it.scheduledAtMillis }
            .map {
                val minutes = ((it.scheduledAtMillis - now) / 60_000).toInt()
                Departure(Arrival(it.routeCode, "", minutes, it.lineCode, it.lineNumber, it.headsign),
                    DepartureSource.SCHEDULED, it.scheduledAtMillis)
            }.toList()
    }
}

class ObserveStopDeparturesUseCase @Inject constructor(
    private val live: GetStopArrivalsUseCase,
    private val schedules: ScheduledDeparturesRepository,
    private val time: TimeProvider,
) {
    operator fun invoke(code: String) = combine(
        live(code),
        flow<Timetable?> {
            emit(null)
            while (true) {
                val result = schedules.getScheduledDepartures(code)
                if (result is DataResult.Success) emit(result.data)
                delay(3 * 60_000L)
            }
        },
        flow {
            while (true) {
                emit(time.nowMillis())
                delay(10_000)
            }
        },
    ) { cached, timetable, now -> DepartureInputs(cached, timetable, now) }
}
