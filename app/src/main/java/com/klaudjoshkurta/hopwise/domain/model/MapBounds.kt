package com.klaudjoshkurta.hopwise.domain.model

/** The geographic rectangle currently visible on the map. */
data class MapBounds(
    val south: Double,
    val west: Double,
    val north: Double,
    val east: Double,
)

/**
 * The stops to pin for a map area. [stops] always holds what is cached inside the area. [error] is
 * set when looking up more stops from the network failed (or is paused after recent failures), so
 * the map can say the pins may be incomplete.
 */
data class StopsInBounds(
    val stops: List<Stop>,
    val error: DataError? = null,
)
