package com.klaudjoshkurta.hopwise.data.mapper

import com.klaudjoshkurta.hopwise.data.remote.ArrivalDto
import com.klaudjoshkurta.hopwise.domain.model.Arrival

/** Returns null when the entry can't be turned into a valid [Arrival]. */
fun ArrivalDto.toDomain(): Arrival? {
    val minutesUntilArrival = minutes?.toIntOrNull() ?: return null
    return Arrival(
        routeCode = routeCode ?: return null,
        vehicleCode = vehicleCode ?: return null,
        minutesUntilArrival = minutesUntilArrival,
    )
}
