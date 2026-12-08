package com.klaudjoshkurta.hopwise.domain.model

/** An upcoming arrival of a vehicle at a stop. */
data class Arrival(
    val routeCode: String,
    val vehicleCode: String,
    val minutesUntilArrival: Int,
)
