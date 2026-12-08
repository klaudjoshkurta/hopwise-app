package com.klaudjoshkurta.hopwise.domain.usecase

import com.klaudjoshkurta.hopwise.domain.model.Arrival
import com.klaudjoshkurta.hopwise.domain.repository.ArrivalsRepository

/**
 * Gets the upcoming arrivals for a stop, soonest first.
 * Arrivals with negative minutes are dropped.
 */
class GetStopArrivalsUseCase(
    private val arrivalsRepository: ArrivalsRepository,
) {
    suspend operator fun invoke(stopCode: String): List<Arrival> =
        arrivalsRepository.getArrivals(stopCode)
            .filter { it.minutesUntilArrival >= 0 }
            .sortedBy { it.minutesUntilArrival }
}
