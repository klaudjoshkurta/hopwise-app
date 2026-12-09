package com.klaudjoshkurta.hopwise.domain.usecase

import com.klaudjoshkurta.hopwise.domain.model.DataError
import com.klaudjoshkurta.hopwise.domain.model.DataResult
import org.junit.Assert.assertEquals
import org.junit.Test
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds

class RefreshBackoffTest {

    private val success = DataResult.Success(Unit)
    private val offline = DataResult.Failure(DataError.Network)
    private val rateLimited = DataResult.Failure(DataError.RateLimited)

    @Test
    fun `success waits the normal interval`() {
        val backoff = RefreshBackoff(interval = 30.seconds)
        assertEquals(30.seconds, backoff.nextDelay(success))
    }

    @Test
    fun `each failure in a row doubles the wait`() {
        val backoff = RefreshBackoff(interval = 30.seconds, maxDelay = 10.minutes)
        assertEquals(60.seconds, backoff.nextDelay(offline))
        assertEquals(120.seconds, backoff.nextDelay(offline))
        assertEquals(240.seconds, backoff.nextDelay(offline))
    }

    @Test
    fun `the wait is capped`() {
        val backoff = RefreshBackoff(interval = 30.seconds, maxDelay = 5.minutes)
        repeat(20) { backoff.nextDelay(offline) }
        assertEquals(5.minutes, backoff.nextDelay(offline))
    }

    @Test
    fun `rate limiting backs off faster`() {
        val backoff = RefreshBackoff(interval = 30.seconds, maxDelay = 10.minutes)
        assertEquals(120.seconds, backoff.nextDelay(rateLimited))
    }

    @Test
    fun `a success resets the failures`() {
        val backoff = RefreshBackoff(interval = 30.seconds, maxDelay = 10.minutes)
        backoff.nextDelay(offline)
        backoff.nextDelay(offline)
        assertEquals(30.seconds, backoff.nextDelay(success))
        assertEquals(60.seconds, backoff.nextDelay(offline))
    }
}
