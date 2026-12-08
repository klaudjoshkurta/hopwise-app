package com.klaudjoshkurta.hopwise.domain.usecase

import com.klaudjoshkurta.hopwise.domain.model.DataError
import com.klaudjoshkurta.hopwise.domain.model.DataResult
import kotlin.math.min
import kotlin.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

/**
 * Decides how long to wait before the next automatic refresh.
 *
 * Success → the normal [interval]. Each consecutive failure doubles the wait, capped at [maxDelay];
 * a rate-limit response (HTTP 403/429) jumps straight to a longer wait.
 */
class RefreshBackoff(
    private val interval: Duration = 30.seconds,
    private val maxDelay: Duration = 5.minutes,
) {
    private var consecutiveFailures = 0

    fun nextDelay(result: DataResult<*>): Duration {
        if (result is DataResult.Success) {
            consecutiveFailures = 0
            return interval
        }
        val error = (result as DataResult.Failure).error
        consecutiveFailures += if (error == DataError.RateLimited) 2 else 1
        val multiplier = 1L shl min(consecutiveFailures, MAX_SHIFT)
        return minOf(interval * multiplier.toInt(), maxDelay)
    }

    private companion object {
        const val MAX_SHIFT = 10
    }
}
