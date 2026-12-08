package com.klaudjoshkurta.hopwise.domain.model

/**
 * Data read from the local cache, together with when it was last refreshed from the network.
 *
 * @property lastUpdatedMillis epoch millis of the last successful refresh, or null if never refreshed.
 */
data class Cached<out T>(
    val data: T,
    val lastUpdatedMillis: Long?,
)
