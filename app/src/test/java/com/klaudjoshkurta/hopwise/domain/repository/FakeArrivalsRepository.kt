package com.klaudjoshkurta.hopwise.domain.repository

import com.klaudjoshkurta.hopwise.domain.model.Arrival

class FakeArrivalsRepository : ArrivalsRepository {

    override suspend fun getArrivals(stopCode: String): List<Arrival> = listOf(
        Arrival(routeCode = "040", vehicleCode = "V1", minutesUntilArrival = 12),
        Arrival(routeCode = "550", vehicleCode = "V2", minutesUntilArrival = -2),
        Arrival(routeCode = "A2", vehicleCode = "V3", minutesUntilArrival = 3),
        Arrival(routeCode = "X95", vehicleCode = "V4", minutesUntilArrival = 7),
    )
}
