package com.klaudjoshkurta.hopwise.domain.model

data class ScheduledDeparture(
    val routeCode: String,
    val lineCode: String,
    val lineNumber: String,
    val headsign: String,
    val scheduledAtMillis: Long,
    val isLastStop: Boolean,
)

enum class DepartureSource { LIVE, SCHEDULED }

data class Departure(
    val arrival: Arrival,
    val source: DepartureSource,
    val scheduledAtMillis: Long? = null,
)

data class Timetable(
    val departures: List<ScheduledDeparture>,
    val serving: Set<String>,
    val validFrom: String?,
)
