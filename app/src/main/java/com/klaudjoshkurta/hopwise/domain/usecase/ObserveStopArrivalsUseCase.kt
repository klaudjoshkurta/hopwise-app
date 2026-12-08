package com.klaudjoshkurta.hopwise.domain.usecase

import com.klaudjoshkurta.hopwise.domain.model.Arrival
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

class ObserveStopArrivalsUseCase(
    private val getStopArrivals: GetStopArrivalsUseCase,
) {
    operator fun invoke(
        stopCode: String,
        refreshInterval: Duration = 30.seconds
    ): Flow<List<Arrival>> = flow {
        while (true) {
            emit(getStopArrivals(stopCode))
            delay(refreshInterval)
        }
    }
}